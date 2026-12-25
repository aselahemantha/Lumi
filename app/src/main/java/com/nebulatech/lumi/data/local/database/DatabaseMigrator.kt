package com.nebulatech.lumi.data.local.database

import android.content.Context
import android.util.Log
import net.zetetic.database.DatabaseErrorHandler
import net.zetetic.database.sqlcipher.SQLiteDatabase
import java.io.File
import java.io.FileInputStream

/**
 * Handles migration of existing unencrypted SQLite databases to SQLCipher encrypted format.
 */
object DatabaseMigrator {

    private const val TAG = "DatabaseMigrator"
    private val HEX_REGEX = Regex("^[0-9a-fA-F]+$")
    private val SQLITE_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

    private val nativeLibraryLoaded: Boolean by lazy {
        try {
            System.loadLibrary("sqlcipher")
            true
        } catch (e: UnsatisfiedLinkError) {
            Log.e(TAG, "Failed to load sqlcipher native library", e)
            false
        }
    }

    /**
     * Checks if the given database exists and is unencrypted.
     * An unencrypted SQLite database always begins with the 16-byte magic header "SQLite format 3\0".
     */
    fun isPlaintextDatabase(dbFile: File): Boolean {
        if (!dbFile.exists() || dbFile.length() < 16) return false
        val header = ByteArray(16)
        try {
            FileInputStream(dbFile).use { it.read(header) }
            return header.contentEquals(SQLITE_HEADER)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to inspect database header", e)
            return false
        }
    }

    /**
     * Migrates an existing unencrypted database file to SQLCipher format if needed.
     */
    fun migrateIfNeeded(context: Context, databaseName: String, passphraseHex: String) {
        val dbFile = context.getDatabasePath(databaseName)
        if (!isPlaintextDatabase(dbFile)) {
            Log.d(TAG, "Database is already encrypted or does not exist yet. No migration needed.")
            return
        }

        require(passphraseHex.matches(HEX_REGEX)) {
            "Database passphrase must be a valid hexadecimal string"
        }

        // Ensure SQLCipher native library is loaded before opening the database
        nativeLibraryLoaded

        Log.i(TAG, "Unencrypted SQLite database detected at ${dbFile.absolutePath}. Starting encryption migration...")

        val parentDir = dbFile.parentFile ?: return
        val tempEncryptedFile = File(parentDir, "${databaseName}_migrated")
        val backupFile = File(parentDir, "${databaseName}_backup")
        if (tempEncryptedFile.exists()) {
            tempEncryptedFile.delete()
        }
        if (backupFile.exists()) {
            backupFile.delete()
        }

        var unencryptedDb: SQLiteDatabase? = null
        try {
            // Open the plaintext database (no password) in SQLCipher
            unencryptedDb = SQLiteDatabase.openOrCreateDatabase(dbFile.absolutePath, null)

            // Checkpoint WAL so all committed transactions are flushed into the main DB file
            unencryptedDb.rawQuery("PRAGMA wal_checkpoint(FULL);", null).use { }

            // Capture Room's schema version before export (sqlcipher_export does not copy user_version)
            var userVersion = 0
            unencryptedDb.rawQuery("PRAGMA user_version;", null).use { cursor ->
                if (cursor.moveToFirst()) {
                    userVersion = cursor.getInt(0)
                }
            }

            // Attach the new database with encryption key and export data
            val attachSql = "ATTACH DATABASE '${tempEncryptedFile.absolutePath}' AS encrypted KEY '$passphraseHex';"
            unencryptedDb.rawExecSQL(attachSql)
            unencryptedDb.rawExecSQL("SELECT sqlcipher_export('encrypted');")
            if (userVersion > 0) {
                unencryptedDb.rawExecSQL("PRAGMA encrypted.user_version = $userVersion;")
            }
            unencryptedDb.rawExecSQL("DETACH DATABASE encrypted;")
            unencryptedDb.close()
            unencryptedDb = null

            // Crash-safe swap: move original to backup, move encrypted into place, then clean up
            if (!dbFile.renameTo(backupFile)) {
                throw IllegalStateException("Failed to back up original unencrypted database file during migration")
            }
            if (!tempEncryptedFile.renameTo(dbFile)) {
                val restored = backupFile.renameTo(dbFile)
                throw IllegalStateException(
                    "Failed to rename migrated database to $databaseName (original restored=$restored)",
                )
            }

            backupFile.delete()
            File(parentDir, "$databaseName-wal").delete()
            File(parentDir, "$databaseName-shm").delete()
            File(parentDir, "$databaseName-journal").delete()

            Log.i(TAG, "Database encryption migration completed successfully (user_version=$userVersion).")
        } catch (e: Exception) {
            Log.e(TAG, "Error during database encryption migration", e)
            if (tempEncryptedFile.exists()) {
                tempEncryptedFile.delete()
            }
            throw e
        } finally {
            unencryptedDb?.close()
        }
    }

    /**
     * Verifies that an existing encrypted database can be opened with [passphrase].
     * If decryption fails (for example after an invalidated keystore entry or legacy key format
     * mismatch), deletes the unreadable database files so Room can initialize a fresh database
     * instead of crash-looping on startup.
     */
    fun verifyEncryptedDatabaseOrReset(context: Context, databaseName: String, passphrase: ByteArray) {
        val dbFile = context.getDatabasePath(databaseName)
        if (!dbFile.exists() || isPlaintextDatabase(dbFile)) {
            return
        }

        nativeLibraryLoaded

        var testDb: SQLiteDatabase? = null
        try {
            testDb = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                passphrase.copyOf(),
                null,
                SQLiteDatabase.OPEN_READONLY,
                DatabaseErrorHandler { },
                null,
            )
            testDb.rawQuery("SELECT count(*) FROM sqlite_master;", null).use { }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to decrypt existing database $databaseName; resetting to avoid crash loop", e)
            runCatching { testDb?.close() }
            testDb = null
            val parentDir = dbFile.parentFile
            dbFile.delete()
            if (parentDir != null) {
                File(parentDir, "$databaseName-wal").delete()
                File(parentDir, "$databaseName-shm").delete()
                File(parentDir, "$databaseName-journal").delete()
            }
        } finally {
            runCatching { testDb?.close() }
        }
    }
}
