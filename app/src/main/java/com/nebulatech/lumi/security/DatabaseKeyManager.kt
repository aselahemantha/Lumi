package com.nebulatech.lumi.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Manages the generation and secure retrieval of the 256-bit database passphrase
 * encrypted with a hardware-backed Android Keystore AES-256-GCM key.
 *
 * Includes a one-time read migration from the legacy `EncryptedSharedPreferences`
 * store (`lumi_secure_db_prefs`) so existing installs keep their database key with
 * zero data loss.
 */
class DatabaseKeyManager(private val context: Context) {

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    /**
     * Retrieves the existing passphrase as a UTF-8 byte array, migrates any legacy
     * `EncryptedSharedPreferences` passphrase once into Android Keystore storage,
     * or generates a new cryptographically secure 256-bit (64-character hex) passphrase
     * on first launch.
     */
    fun getOrCreatePassphrase(): ByteArray {
        // 1. Fast path: read from new Android Keystore AES-256-GCM storage
        val encoded = prefs.getString(KEY_PASSPHRASE_BLOB, null)
        if (!encoded.isNullOrEmpty()) {
            try {
                val blob = Base64.decode(encoded, Base64.NO_WRAP)
                val key = getOrCreateSecretKey()
                return decrypt(blob, key)
            } catch (_: Exception) {
                // Keystore entry was invalidated or blob corrupted; fall through to regenerate
                deleteSecretKey()
                prefs.edit().remove(KEY_PASSPHRASE_BLOB).commit()
            }
        }

        // 2. One-time migration: preserve legacy EncryptedSharedPreferences passphrase if present
        val legacyPassphrase = readLegacyEncryptedPrefsPassphrase()
        if (!legacyPassphrase.isNullOrEmpty()) {
            val legacyBytes = legacyPassphrase.toByteArray(Charsets.UTF_8)
            if (persistPassphrase(legacyBytes)) {
                context.deleteSharedPreferences(LEGACY_PREFS_NAME)
            }
            return legacyBytes
        }

        // 3. Fresh install: generate 32 cryptographically secure random bytes (256 bits)
        val randomBytes = ByteArray(32)
        SecureRandom().nextBytes(randomBytes)
        val newPassphraseBytes = randomBytes.joinToString("") { "%02x".format(it) }.toByteArray(Charsets.UTF_8)
        persistPassphrase(newPassphraseBytes)
        return newPassphraseBytes
    }

    /**
     * Retrieves the passphrase as a hex string for SQLCipher PRAGMA/ATTACH queries.
     */
    fun getPassphraseString(): String = String(getOrCreatePassphrase(), Charsets.UTF_8)

    private fun persistPassphrase(passphraseBytes: ByteArray): Boolean {
        val encryptedBlob = encrypt(passphraseBytes, getOrCreateSecretKey())
        val base64Blob = Base64.encodeToString(encryptedBlob, Base64.NO_WRAP)
        return prefs.edit()
            .clear()
            .putString(KEY_PASSPHRASE_BLOB, base64Blob)
            .commit()
    }

    @Suppress("DEPRECATION")
    private fun readLegacyEncryptedPrefsPassphrase(): String? {
        val rawLegacyPrefs = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
        if (!rawLegacyPrefs.contains(LEGACY_KEYSET_NAME) && rawLegacyPrefs.all.isEmpty()) {
            return null
        }
        return runCatching {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            val legacyPrefs = EncryptedSharedPreferences.create(
                context,
                LEGACY_PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
            legacyPrefs.getString(LEGACY_KEY_PASSPHRASE, null)
        }.getOrNull()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun deleteSecretKey() {
        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS)
            }
        }
    }

    companion object {
        const val PREFS_NAME = "lumi_keystore_db_prefs"
        private const val KEY_PASSPHRASE_BLOB = "lumi_db_passphrase_gcm"
        private const val LEGACY_PREFS_NAME = "lumi_secure_db_prefs"
        private const val LEGACY_KEY_PASSPHRASE = "lumi_db_passphrase"
        private const val LEGACY_KEYSET_NAME = "__androidx_security_crypto_encrypted_prefs_key_keyset__"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "lumi_db_master_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH_BYTES = 12
        private const val GCM_TAG_LENGTH_BITS = 128

        internal fun encrypt(plaintext: ByteArray, key: SecretKey): ByteArray {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plaintext)
            return ByteArray(iv.size + ciphertext.size).apply {
                System.arraycopy(iv, 0, this, 0, iv.size)
                System.arraycopy(ciphertext, 0, this, iv.size, ciphertext.size)
            }
        }

        internal fun decrypt(ivAndCiphertext: ByteArray, key: SecretKey): ByteArray {
            require(ivAndCiphertext.size > GCM_IV_LENGTH_BYTES) {
                "Encrypted payload is too short"
            }
            val iv = ivAndCiphertext.copyOfRange(0, GCM_IV_LENGTH_BYTES)
            val ciphertext = ivAndCiphertext.copyOfRange(GCM_IV_LENGTH_BYTES, ivAndCiphertext.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            return cipher.doFinal(ciphertext)
        }
    }
}
