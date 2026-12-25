package com.nebulatech.lumi.data.export

import com.nebulatech.lumi.data.model.BbtReading
import com.nebulatech.lumi.data.model.Cycle
import com.nebulatech.lumi.data.model.CyclePhase
import com.nebulatech.lumi.data.model.DailyLog
import com.nebulatech.lumi.data.model.DailySymptom
import com.nebulatech.lumi.data.model.FlowIntensityType
import com.nebulatech.lumi.data.model.LhIntensityType
import com.nebulatech.lumi.data.model.LhTest
import com.nebulatech.lumi.data.model.MoodType
import com.nebulatech.lumi.data.model.PrimaryGoal
import com.nebulatech.lumi.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HealthExportFormatterTest {

    @Test
    fun `buildCsvSummary exports real cycles logs symptoms BBT and LH tests`() {
        val profile = UserProfile(
            id = "p-1",
            userId = "u-1",
            cycleLength = 29,
            periodDuration = 4,
            primaryGoal = PrimaryGoal.OPTIMIZE_FERTILITY,
            trackingStartedDate = "2026-10-01T00:00:00Z",
            updatedAt = "2026-12-01T00:00:00Z",
        )
        val cycles = listOf(
            Cycle(
                id = "c-1",
                userId = "u-1",
                cycleNumber = 1,
                startDate = "2026-11-01",
                endDate = "2026-11-29",
                cycleLength = 29,
                periodLength = 4,
                isCurrent = false,
                isRegular = true,
                createdAt = "now",
                updatedAt = "now",
            ),
        )
        val logs = listOf(
            DailyLog(
                id = "l-1",
                userId = "u-1",
                logDate = "2026-11-01",
                cycleDay = 1,
                cyclePhase = CyclePhase.MENSTRUATION,
                flowIntensity = FlowIntensityType.HEAVY,
                mood = MoodType.TIRED,
                symptoms = listOf(
                    DailySymptom(
                        id = "s-1",
                        dailyLogId = "l-1",
                        userId = "u-1",
                        logDate = "2026-11-01",
                        symptomKey = "CRAMPS",
                        symptomDisplayName = "Cramps",
                        createdAt = "now",
                    ),
                ),
                notes = "Day 1, rested",
                createdAt = "now",
                updatedAt = "now",
            ),
        )
        val bbtReadings = listOf(
            BbtReading(
                id = "b-1",
                userId = "u-1",
                readingDate = "2026-11-01",
                temperature = 36.5,
                temperatureUnit = "C",
                cycleDay = 1,
                createdAt = "now",
                updatedAt = "now",
            ),
        )
        val lhTests = listOf(
            LhTest(
                id = "lh-1",
                userId = "u-1",
                testDate = "2026-11-15",
                cycleDay = 15,
                intensity = LhIntensityType.PEAK,
                testBrand = "Clearblue",
                createdAt = "now",
                updatedAt = "now",
            ),
        )

        val csv = HealthExportFormatter.buildCsvSummary(
            userName = "Maya",
            profile = profile,
            avgCycleLength = 29,
            avgPeriodLength = 4,
            cycles = cycles,
            logs = logs,
            bbtReadings = bbtReadings,
            lhTests = lhTests,
            generatedDate = LocalDate.of(2026, 12, 25),
        )

        assertTrue(csv.contains("Generated,2026-12-25"))
        assertTrue(csv.contains("User,Maya"))
        assertTrue(csv.contains("Average Cycle Length (days),29"))
        assertTrue(csv.contains("Primary Goal,OPTIMIZE_FERTILITY"))
        assertTrue(csv.contains("1,2026-11-01,2026-11-29,29,4,Regular"))
        assertTrue(csv.contains("2026-11-01,1,MENSTRUATION,HEAVY,TIRED,Cramps,36.5,C,,\"Day 1, rested\""))
        assertTrue(csv.contains("2026-11-15,15,,,,,,,PEAK (Clearblue),"))
    }

    @Test
    fun `buildCsvSummary outputs empty notice when no logs exist and never fabricates data`() {
        val csv = HealthExportFormatter.buildCsvSummary(
            userName = null,
            profile = null,
            avgCycleLength = 28,
            avgPeriodLength = 5,
            cycles = emptyList(),
            logs = emptyList(),
            bbtReadings = emptyList(),
            lhTests = emptyList(),
            generatedDate = LocalDate.of(2026, 12, 25),
        )

        assertTrue(csv.contains("No cycles recorded yet."))
        assertTrue(csv.contains("No daily records logged yet."))
        assertFalse(csv.contains("36.4"))
        assertFalse(csv.contains("Spotting"))
    }

    @Test
    fun `csvCell escapes quotes commas and formula prefixes`() {
        assertEquals("", HealthExportFormatter.csvCell(""))
        assertEquals("plain", HealthExportFormatter.csvCell("plain"))
        assertEquals("\"a, b\"", HealthExportFormatter.csvCell("a, b"))
        assertEquals("\"say \"\"hi\"\"\"", HealthExportFormatter.csvCell("say \"hi\""))
        assertEquals("'=SUM(A1:A2)", HealthExportFormatter.csvCell("=SUM(A1:A2)"))
    }
}
