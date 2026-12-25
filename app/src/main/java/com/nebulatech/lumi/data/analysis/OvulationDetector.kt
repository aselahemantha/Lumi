package com.nebulatech.lumi.data.analysis

import com.nebulatech.lumi.data.model.BbtReading
import com.nebulatech.lumi.data.model.LhIntensityType
import com.nebulatech.lumi.data.model.LhTest
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.round

enum class OvulationConfirmationMethod {
    BBT_SHIFT,
    LH_PEAK,
    BBT_AND_LH,
}

data class OvulationConfirmation(
    val ovulationDate: LocalDate,
    val cycleDay: Int?,
    val method: OvulationConfirmationMethod,
    val coverlineCelsius: Double? = null,
)

/**
 * Detects confirmed or probable ovulation using:
 *  - Standard symptothermal 3-over-6 BBT thermal shift rule
 *    (3 consecutive valid readings >= max(prior 6 readings) + 0.2°C), excluding
 *    readings flagged with disturbed sleep or fever/illness.
 *  - PEAK LH ovulation test strip (ovulation expected ~24h after peak surge).
 */
object OvulationDetector {

    private const val THERMAL_SHIFT_THRESHOLD_CELSIUS = 0.2

    fun detect(
        cycleStart: LocalDate?,
        bbtReadings: List<BbtReading>,
        lhTests: List<LhTest>,
    ): OvulationConfirmation? {
        val validTemps = bbtReadings
            .filter { !it.disturbedSleep && !it.feverIllness }
            .mapNotNull { reading ->
                val date = runCatching { LocalDate.parse(reading.readingDate) }.getOrNull() ?: return@mapNotNull null
                date to toCelsius(reading.temperature, reading.temperatureUnit)
            }
            .sortedBy { it.first }

        var bbtOvuDate: LocalDate? = null
        var coverlineCelsius: Double? = null

        if (validTemps.size >= 9) {
            for (i in 6..(validTemps.size - 3)) {
                val priorSixMax = validTemps.subList(i - 6, i).maxOf { it.second }
                val threshold = priorSixMax + THERMAL_SHIFT_THRESHOLD_CELSIUS
                val threeHigh = validTemps[i].second >= threshold &&
                    validTemps[i + 1].second >= threshold &&
                    validTemps[i + 2].second >= threshold
                if (threeHigh) {
                    bbtOvuDate = validTemps[i - 1].first
                    coverlineCelsius = round(priorSixMax * 100.0) / 100.0
                    break
                }
            }
        }

        val latestPeakLhDate = lhTests
            .filter { it.intensity == LhIntensityType.PEAK }
            .mapNotNull { test -> runCatching { LocalDate.parse(test.testDate) }.getOrNull() }
            .maxOrNull()
        val lhOvuDate = latestPeakLhDate?.plusDays(1)

        val (confirmedDate, method) = when {
            bbtOvuDate != null && lhOvuDate != null -> bbtOvuDate to OvulationConfirmationMethod.BBT_AND_LH
            bbtOvuDate != null -> bbtOvuDate to OvulationConfirmationMethod.BBT_SHIFT
            lhOvuDate != null -> lhOvuDate to OvulationConfirmationMethod.LH_PEAK
            else -> return null
        }

        val cycleDay = cycleStart?.let {
            (ChronoUnit.DAYS.between(it, confirmedDate).toInt() + 1).takeIf { d -> d > 0 }
        }

        return OvulationConfirmation(
            ovulationDate = confirmedDate,
            cycleDay = cycleDay,
            method = method,
            coverlineCelsius = coverlineCelsius,
        )
    }

    fun toCelsius(value: Double, unit: String): Double =
        if (unit.equals("F", ignoreCase = true)) {
            (value - 32.0) * 5.0 / 9.0
        } else {
            value
        }

    fun convertTemperature(value: Double, fromUnit: String, toUnit: String): Double {
        if (fromUnit.equals(toUnit, ignoreCase = true)) return round(value * 10.0) / 10.0
        val converted = when {
            fromUnit.equals("C", ignoreCase = true) && toUnit.equals("F", ignoreCase = true) ->
                value * 9.0 / 5.0 + 32.0
            fromUnit.equals("F", ignoreCase = true) && toUnit.equals("C", ignoreCase = true) ->
                (value - 32.0) * 5.0 / 9.0
            else -> value
        }
        return round(converted * 10.0) / 10.0
    }
}
