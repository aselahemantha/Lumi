package com.nebulatech.lumi.data.export

import com.nebulatech.lumi.data.model.BbtReading
import com.nebulatech.lumi.data.model.Cycle
import com.nebulatech.lumi.data.model.DailyLog
import com.nebulatech.lumi.data.model.LhTest
import com.nebulatech.lumi.data.model.UserProfile
import java.time.LocalDate

/**
 * Formats persisted health & cycle records into a CSV clinical summary for sharing/export.
 */
object HealthExportFormatter {

    fun buildCsvSummary(
        userName: String?,
        profile: UserProfile?,
        avgCycleLength: Int,
        avgPeriodLength: Int,
        cycles: List<Cycle>,
        logs: List<DailyLog>,
        bbtReadings: List<BbtReading>,
        lhTests: List<LhTest>,
        generatedDate: LocalDate = LocalDate.now(),
    ): String {
        val sb = StringBuilder()

        sb.appendLine("LUMI HEALTH & CYCLE SUMMARY")
        sb.appendLine("Generated,${csvCell(generatedDate.toString())}")
        if (!userName.isNullOrBlank()) {
            sb.appendLine("User,${csvCell(userName)}")
        }
        sb.appendLine("Average Cycle Length (days),$avgCycleLength")
        sb.appendLine("Average Period Duration (days),$avgPeriodLength")
        if (profile != null) {
            sb.appendLine("Primary Goal,${csvCell(profile.primaryGoal.name)}")
        }
        sb.appendLine("Recorded Cycles,${cycles.size}")
        sb.appendLine()

        // Cycle History Section
        sb.appendLine("CYCLE HISTORY")
        sb.appendLine("CycleNumber,StartDate,EndDate,CycleLengthDays,PeriodLengthDays,Status")
        val sortedCycles = cycles.sortedBy { it.startDate }
        if (sortedCycles.isEmpty()) {
            sb.appendLine("No cycles recorded yet.")
        } else {
            sortedCycles.forEach { cycle ->
                val status = when {
                    cycle.isMissed -> "Missed"
                    cycle.isCurrent -> "Current"
                    cycle.isRegular == true -> "Regular"
                    cycle.isRegular == false -> "Irregular"
                    else -> "Completed"
                }
                sb.appendLine(
                    listOf(
                        cycle.cycleNumber.toString(),
                        csvCell(cycle.startDate),
                        csvCell(cycle.endDate.orEmpty()),
                        cycle.cycleLength?.toString().orEmpty(),
                        cycle.periodLength?.toString().orEmpty(),
                        csvCell(status),
                    ).joinToString(","),
                )
            }
        }
        sb.appendLine()

        // Daily Records Section
        sb.appendLine("DAILY RECORDS")
        sb.appendLine("Date,CycleDay,Phase,Flow,Mood,Symptoms,BBT,BBT_Unit,LH_Test,Notes")

        val logsByDate = logs.associateBy { it.logDate }
        val bbtByDate = bbtReadings.associateBy { it.readingDate }
        val lhByDate = lhTests.associateBy { it.testDate }
        val allDates = (logsByDate.keys + bbtByDate.keys + lhByDate.keys).sorted()

        if (allDates.isEmpty()) {
            sb.appendLine("No daily records logged yet.")
        } else {
            allDates.forEach { date ->
                val log = logsByDate[date]
                val bbt = bbtByDate[date]
                val lh = lhByDate[date]

                val cycleDay = log?.cycleDay ?: bbt?.cycleDay ?: lh?.cycleDay
                val phase = log?.cyclePhase?.name.orEmpty()
                val flow = log?.flowIntensity?.name.orEmpty()
                val mood = log?.mood?.name.orEmpty()
                val symptoms = log?.symptoms
                    ?.joinToString("; ") { it.symptomDisplayName }
                    .orEmpty()
                val bbtValue = bbt?.temperature?.toString().orEmpty()
                val bbtUnit = bbt?.temperatureUnit.orEmpty()
                val lhValue = lh?.let {
                    val brandSuffix = if (!it.testBrand.isNullOrBlank()) " (${it.testBrand})" else ""
                    "${it.intensity.name}$brandSuffix"
                }.orEmpty()
                val notes = log?.notes.orEmpty()

                sb.appendLine(
                    listOf(
                        csvCell(date),
                        cycleDay?.toString().orEmpty(),
                        csvCell(phase),
                        csvCell(flow),
                        csvCell(mood),
                        csvCell(symptoms),
                        csvCell(bbtValue),
                        csvCell(bbtUnit),
                        csvCell(lhValue),
                        csvCell(notes),
                    ).joinToString(","),
                )
            }
        }

        return sb.toString().trimEnd()
    }

    internal fun csvCell(raw: String): String {
        if (raw.isEmpty()) return ""
        val sanitized = if (raw.first() in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$raw"
        } else {
            raw
        }
        val needsQuotes = sanitized.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) {
            "\"${sanitized.replace("\"", "\"\"")}\""
        } else {
            sanitized
        }
    }
}
