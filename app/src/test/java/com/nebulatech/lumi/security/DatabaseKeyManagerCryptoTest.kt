package com.nebulatech.lumi.security

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import javax.crypto.AEADBadTagException
import javax.crypto.KeyGenerator

class DatabaseKeyManagerCryptoTest {

    @Test
    fun `encrypt and decrypt round-trip preserves passphrase and uses unique IVs`() {
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val plaintext = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
            .toByteArray(Charsets.UTF_8)

        val encrypted1 = DatabaseKeyManager.encrypt(plaintext, key)
        val encrypted2 = DatabaseKeyManager.encrypt(plaintext, key)

        assertFalse(encrypted1.contentEquals(encrypted2))
        assertArrayEquals(plaintext, DatabaseKeyManager.decrypt(encrypted1, key))
        assertArrayEquals(plaintext, DatabaseKeyManager.decrypt(encrypted2, key))
    }

    @Test(expected = AEADBadTagException::class)
    fun `decrypt fails when ciphertext is tampered`() {
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val encrypted = DatabaseKeyManager.encrypt("secret-passphrase".toByteArray(Charsets.UTF_8), key)
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 0x01).toByte()
        DatabaseKeyManager.decrypt(encrypted, key)
    }
}
