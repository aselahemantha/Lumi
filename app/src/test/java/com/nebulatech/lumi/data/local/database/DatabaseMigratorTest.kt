package com.nebulatech.lumi.data.local.database

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DatabaseMigratorTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `isPlaintextDatabase detects SQLite magic header accurately`() {
        val nonexistent = File(tempFolder.root, "missing.db")
        assertFalse(DatabaseMigrator.isPlaintextDatabase(nonexistent))

        val tooShort = tempFolder.newFile("short.db").apply {
            writeBytes("SQLite".toByteArray(Charsets.US_ASCII))
        }
        assertFalse(DatabaseMigrator.isPlaintextDatabase(tooShort))

        val encrypted = tempFolder.newFile("encrypted.db").apply {
            writeBytes(ByteArray(64) { it.toByte() })
        }
        assertFalse(DatabaseMigrator.isPlaintextDatabase(encrypted))

        val plaintext = tempFolder.newFile("plaintext.db").apply {
            writeBytes("SQLite format 3\u0000".toByteArray(Charsets.US_ASCII) + ByteArray(64))
        }
        assertTrue(DatabaseMigrator.isPlaintextDatabase(plaintext))
    }
}
