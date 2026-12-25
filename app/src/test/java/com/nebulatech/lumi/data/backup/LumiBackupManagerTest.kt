package com.nebulatech.lumi.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LumiBackupManagerTest {

    private val samplePayload = LumiBackupPayload(
        user = BackupUser(
            id = "u-1",
            name = "Maya",
            email = null,
            isPremium = false,
            memberSince = "2026-01-01T00:00:00Z",
            createdAt = "2026-01-01T00:00:00Z",
            updatedAt = "2026-01-01T00:00:00Z",
        ),
        cycles = listOf(
            BackupCycle(
                id = "c-1",
                userId = "u-1",
                cycleNumber = 1,
                startDate = "2026-12-01",
                periodLength = 5,
                isCurrent = true,
                createdAt = "now",
                updatedAt = "now",
            ),
        ),
        customSymptoms = listOf(
            BackupCustomSymptom(
                id = "cs-1",
                userId = "u-1",
                name = "Cravings",
                createdAt = "now",
            ),
        ),
    )

    @Test
    fun `encrypt and decrypt round-trip preserves full payload`() {
        val encrypted = LumiBackupManager.encryptBackup(samplePayload, "securePass!1")
        val decrypted = LumiBackupManager.decryptBackup(encrypted, "securePass!1")

        assertEquals(samplePayload.user, decrypted.user)
        assertEquals(samplePayload.cycles, decrypted.cycles)
        assertEquals(samplePayload.customSymptoms, decrypted.customSymptoms)
    }

    @Test
    fun `decrypt fails with wrong passphrase`() {
        val encrypted = LumiBackupManager.encryptBackup(samplePayload, "securePass!1")
        assertThrows(IllegalArgumentException::class.java) {
            LumiBackupManager.decryptBackup(encrypted, "wrongPass!9")
        }
    }

    @Test
    fun `decrypt fails on tampered ciphertext`() {
        val encrypted = LumiBackupManager.encryptBackup(samplePayload, "securePass!1")
        val tampered = encrypted.copyOf()
        tampered[tampered.lastIndex] = (tampered.last().toInt() xor 0xFF).toByte()
        assertThrows(IllegalArgumentException::class.java) {
            LumiBackupManager.decryptBackup(tampered, "securePass!1")
        }
    }

    @Test
    fun `encrypt rejects passphrase shorter than 6 characters`() {
        assertThrows(IllegalArgumentException::class.java) {
            LumiBackupManager.encryptBackup(samplePayload, "12345")
        }
    }
}
