package com.nebulatech.lumi.data.analysis

import com.nebulatech.lumi.data.model.BbtReading
import com.nebulatech.lumi.data.model.LhIntensityType
import com.nebulatech.lumi.data.model.LhTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class OvulationDetectorTest {

    private val cycleStart = LocalDate.of(2026, 12, 1)

    @Test
    fun `detects 3-over-6 BBT thermal shift and computes coverline`() {
        val readings = listOf(
            bbt("2026-12-08", 36.3),
            bbt("2026-12-09", 36.4),
            bbt("2026-12-10", 36.3),
            bbt("2026-12-11", 36.4),
            bbt("2026-12-12", 36.3),
            bbt("2026-12-13", 36.4), // ovulation day = day 13
            bbt("2026-12-14", 36.65),
            bbt("2026-12-15", 36.70),
            bbt("2026-12-16", 36.72),
        )

        val result = OvulationDetector.detect(cycleStart, readings, emptyList())
        assertNotNull(result)
        assertEquals(LocalDate.of(2026, 12, 13), result?.ovulationDate)
        assertEquals(13, result?.cycleDay)
        assertEquals(OvulationConfirmationMethod.BBT_SHIFT, result?.method)
        assertEquals(36.4, result!!.coverlineCelsius!!, 0.01)
    }

    @Test
    fun `excludes fever and disturbed sleep readings from thermal shift`() {
        val readings = listOf(
            bbt("2026-12-08", 36.3),
            bbt("2026-12-09", 36.3),
            bbt("2026-12-10", 36.3),
            bbt("2026-12-11", 36.3),
            bbt("2026-12-12", 36.3),
            bbt("2026-12-13", 36.3),
            bbt("2026-12-14", 37.5, fever = true),
            bbt("2026-12-15", 37.1, disturbed = true),
            bbt("2026-12-16", 36.8),
        )

        val result = OvulationDetector.detect(cycleStart, readings, emptyList())
        assertNull(result)
    }

    @Test
    fun `combines mixed C and F readings and LH peak into BBT_AND_LH confirmation`() {
        val readings = listOf(
            bbt("2026-12-08", 97.3, unit = "F"),
            bbt("2026-12-09", 36.3, unit = "C"),
            bbt("2026-12-10", 97.4, unit = "F"),
            bbt("2026-12-11", 36.3, unit = "C"),
            bbt("2026-12-12", 97.3, unit = "F"),
            bbt("2026-12-13", 36.4, unit = "C"),
            bbt("2026-12-14", 98.1, unit = "F"),
            bbt("2026-12-15", 36.75, unit = "C"),
            bbt("2026-12-16", 98.2, unit = "F"),
        )
        val lhTests = listOf(
            LhTest(
                id = "lh-1",
                userId = "u1",
                testDate = "2026-12-12",
                intensity = LhIntensityType.PEAK,
                createdAt = "now",
                updatedAt = "now",
            ),
        )

        val result = OvulationDetector.detect(cycleStart, readings, lhTests)
        assertNotNull(result)
        assertEquals(OvulationConfirmationMethod.BBT_AND_LH, result?.method)
        assertEquals(LocalDate.of(2026, 12, 13), result?.ovulationDate)
    }

    @Test
    fun `LH peak alone estimates ovulation as day after surge`() {
        val lhTests = listOf(
            LhTest(
                id = "lh-1",
                userId = "u1",
                testDate = "2026-12-13",
                intensity = LhIntensityType.PEAK,
                createdAt = "now",
                updatedAt = "now",
            ),
        )
        val result = OvulationDetector.detect(cycleStart, emptyList(), lhTests)
        assertNotNull(result)
        assertEquals(OvulationConfirmationMethod.LH_PEAK, result?.method)
        assertEquals(LocalDate.of(2026, 12, 14), result?.ovulationDate)
        assertEquals(14, result?.cycleDay)
    }

    private fun bbt(
        date: String,
        temp: Double,
        unit: String = "C",
        disturbed: Boolean = false,
        fever: Boolean = false,
    ) = BbtReading(
        id = date,
        userId = "u1",
        readingDate = date,
        temperature = temp,
        temperatureUnit = unit,
        disturbedSleep = disturbed,
        feverIllness = fever,
        createdAt = "now",
        updatedAt = "now",
    )
}
