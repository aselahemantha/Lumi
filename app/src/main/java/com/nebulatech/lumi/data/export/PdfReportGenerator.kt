package com.nebulatech.lumi.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.nebulatech.lumi.data.analysis.OvulationDetector
import com.nebulatech.lumi.data.model.BbtReading
import com.nebulatech.lumi.data.model.Cycle
import com.nebulatech.lumi.data.model.DailyLog
import com.nebulatech.lumi.data.model.LhTest
import com.nebulatech.lumi.data.model.UserProfile
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.Locale

/**
 * Generates an A4 clinical cycle summary PDF report using Android's native [PdfDocument].
 */
object PdfReportGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    private val PLUM = Color.rgb(115, 62, 89)
    private val ROSE_BG = Color.rgb(253, 242, 246)
    private val BORDER = Color.rgb(234, 219, 223)
    private val TEXT_DARK = Color.rgb(38, 24, 31)
    private val TEXT_MUTED = Color.rgb(122, 106, 115)

    fun generateClinicalReport(
        context: Context,
        userName: String?,
        profile: UserProfile?,
        avgCycleLength: Int,
        avgPeriodLength: Int,
        preferredTempUnit: String,
        cycles: List<Cycle>,
        logs: List<DailyLog>,
        bbtReadings: List<BbtReading>,
        lhTests: List<LhTest>,
        generatedDate: LocalDate = LocalDate.now(),
    ): File {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PLUM
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PLUM
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_DARK
            textSize = 9.5f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_MUTED
            textSize = 8.5f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BORDER
            strokeWidth = 1f
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ROSE_BG
            style = Paint.Style.FILL
        }

        var y = MARGIN + 16f

        // Header
        canvas.drawText("Lumi Clinical Cycle Summary", MARGIN, y, titlePaint)
        y += 14f
        canvas.drawText("Generated: $generatedDate  •  User: ${userName?.ifBlank { "Lumi User" } ?: "Lumi User"}", MARGIN, y, mutedPaint)
        y += 16f

        // Summary box
        val summaryRect = RectF(MARGIN, y, MARGIN + CONTENT_WIDTH, y + 54f)
        canvas.drawRoundRect(summaryRect, 10f, 10f, bgPaint)
        val goalLabel = profile?.primaryGoal?.name?.replace("_", " ") ?: "TRACK CYCLE"
        val conditionsLabel = profile?.healthConditions
            ?.takeIf { it.isNotEmpty() }
            ?.joinToString(", ") { it.name }
            ?: "None recorded"
        canvas.drawText("Avg Cycle Length: $avgCycleLength days", MARGIN + 14f, y + 20f, bodyPaint)
        canvas.drawText("Avg Period Duration: $avgPeriodLength days", MARGIN + 190f, y + 20f, bodyPaint)
        canvas.drawText("Cycles Recorded: ${cycles.size}", MARGIN + 380f, y + 20f, bodyPaint)
        canvas.drawText("Goal: $goalLabel", MARGIN + 14f, y + 38f, bodyPaint)
        canvas.drawText("Conditions: $conditionsLabel", MARGIN + 190f, y + 38f, bodyPaint)
        y += 74f

        // 1. Cycle History Table
        canvas.drawText("CYCLE HISTORY (RECENT 8)", MARGIN, y, sectionPaint)
        y += 14f
        canvas.drawText("Cycle #", MARGIN, y, mutedPaint)
        canvas.drawText("Start Date", MARGIN + 55f, y, mutedPaint)
        canvas.drawText("End Date", MARGIN + 145f, y, mutedPaint)
        canvas.drawText("Length", MARGIN + 235f, y, mutedPaint)
        canvas.drawText("Flow", MARGIN + 295f, y, mutedPaint)
        canvas.drawText("Ovulation", MARGIN + 355f, y, mutedPaint)
        canvas.drawText("Status", MARGIN + 445f, y, mutedPaint)
        y += 5f
        canvas.drawLine(MARGIN, y, MARGIN + CONTENT_WIDTH, y, linePaint)
        y += 12f

        val recentCycles = cycles.sortedByDescending { it.startDate }.take(8)
        if (recentCycles.isEmpty()) {
            canvas.drawText("No cycle records yet.", MARGIN, y, mutedPaint)
            y += 16f
        } else {
            recentCycles.forEach { cycle ->
                val status = when {
                    cycle.isMissed -> "Missed"
                    cycle.isCurrent -> "Active"
                    cycle.isRegular == true -> "Regular"
                    cycle.isRegular == false -> "Irregular"
                    else -> "Done"
                }
                canvas.drawText("#${cycle.cycleNumber}", MARGIN, y, bodyPaint)
                canvas.drawText(cycle.startDate, MARGIN + 55f, y, bodyPaint)
                canvas.drawText(cycle.endDate ?: "—", MARGIN + 145f, y, bodyPaint)
                canvas.drawText(cycle.cycleLength?.let { "${it}d" } ?: "—", MARGIN + 235f, y, bodyPaint)
                canvas.drawText(cycle.periodLength?.let { "${it}d" } ?: "—", MARGIN + 295f, y, bodyPaint)
                canvas.drawText(cycle.ovulationDate ?: "—", MARGIN + 355f, y, bodyPaint)
                canvas.drawText(status, MARGIN + 445f, y, bodyPaint)
                y += 14f
            }
        }
        y += 14f

        // 2. Symptom Frequency Bars
        canvas.drawText("TOP SYMPTOMS & TAGS", MARGIN, y, sectionPaint)
        y += 14f
        val symptomCounts = logs.flatMap { it.symptoms }
            .groupingBy { it.symptomDisplayName }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(6)

        if (symptomCounts.isEmpty()) {
            canvas.drawText("No symptoms logged yet.", MARGIN, y, mutedPaint)
            y += 16f
        } else {
            val maxCount = symptomCounts.maxOf { it.value }.coerceAtLeast(1)
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PLUM }
            val barTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BORDER }
            symptomCounts.forEach { (name, count) ->
                canvas.drawText(name.take(22), MARGIN, y, bodyPaint)
                val trackLeft = MARGIN + 130f
                val trackRight = MARGIN + 430f
                canvas.drawRoundRect(RectF(trackLeft, y - 7f, trackRight, y + 1f), 4f, 4f, barTrackPaint)
                val fillRight = trackLeft + (count.toFloat() / maxCount) * (trackRight - trackLeft)
                canvas.drawRoundRect(RectF(trackLeft, y - 7f, fillRight, y + 1f), 4f, 4f, barPaint)
                canvas.drawText("${count}×", trackRight + 10f, y, bodyPaint)
                y += 15f
            }
        }
        y += 16f

        // 3. BBT Curve Chart
        val currentCycle = cycles.firstOrNull { it.isCurrent }
        val currentStart = currentCycle?.startDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val sortedBbt = bbtReadings.sortedBy { it.readingDate }.takeLast(30)
        val ovulationConfirmation = OvulationDetector.detect(currentStart, bbtReadings, lhTests)

        canvas.drawText("BASAL BODY TEMPERATURE CURVE (°$preferredTempUnit)", MARGIN, y, sectionPaint)
        y += 12f
        if (ovulationConfirmation != null) {
            val methodLabel = ovulationConfirmation.method.name.replace("_", " + ")
            val coverlineNote = ovulationConfirmation.coverlineCelsius?.let { c ->
                val displayCover = OvulationDetector.convertTemperature(c, "C", preferredTempUnit)
                "  •  Coverline: ${String.format(Locale.US, "%.1f°%s", displayCover, preferredTempUnit)}"
            }.orEmpty()
            canvas.drawText(
                "Confirmed ovulation: ${ovulationConfirmation.ovulationDate} ($methodLabel)$coverlineNote",
                MARGIN,
                y + 2f,
                mutedPaint,
            )
            y += 12f
        }

        val chartRect = RectF(MARGIN, y + 4f, MARGIN + CONTENT_WIDTH, y + 124f)
        drawBbtChart(canvas, chartRect, sortedBbt, preferredTempUnit, ovulationConfirmation?.coverlineCelsius, mutedPaint)
        y += 142f

        // 4. Recent Daily Logs Table
        canvas.drawText("RECENT DAILY LOGS (LAST 12)", MARGIN, y, sectionPaint)
        y += 14f
        canvas.drawText("Date", MARGIN, y, mutedPaint)
        canvas.drawText("Day", MARGIN + 72f, y, mutedPaint)
        canvas.drawText("Flow", MARGIN + 105f, y, mutedPaint)
        canvas.drawText("Mood", MARGIN + 165f, y, mutedPaint)
        canvas.drawText("Symptoms / Notes", MARGIN + 225f, y, mutedPaint)
        y += 5f
        canvas.drawLine(MARGIN, y, MARGIN + CONTENT_WIDTH, y, linePaint)
        y += 12f

        val recentLogs = logs.sortedByDescending { it.logDate }.take(12)
        if (recentLogs.isEmpty()) {
            canvas.drawText("No daily logs recorded yet.", MARGIN, y, mutedPaint)
        } else {
            recentLogs.forEach { log ->
                if (y > PAGE_HEIGHT - 44f) return@forEach
                val symptomsAndNotes = buildList {
                    if (log.symptoms.isNotEmpty()) {
                        add(log.symptoms.joinToString(", ") { it.symptomDisplayName })
                    }
                    if (!log.notes.isNullOrBlank()) {
                        add("\"${log.notes}\"")
                    }
                }.joinToString(" · ").take(58)

                canvas.drawText(log.logDate, MARGIN, y, bodyPaint)
                canvas.drawText(log.cycleDay?.toString() ?: "—", MARGIN + 72f, y, bodyPaint)
                canvas.drawText(log.flowIntensity?.name ?: "—", MARGIN + 105f, y, bodyPaint)
                canvas.drawText(log.mood?.name ?: "—", MARGIN + 165f, y, bodyPaint)
                canvas.drawText(symptomsAndNotes.ifBlank { "—" }, MARGIN + 225f, y, bodyPaint)
                y += 14f
            }
        }

        // Footer disclaimer
        canvas.drawText(
            "Generated by Lumi (local-first wellness tracking). Not a medical diagnosis or contraceptive device.",
            MARGIN,
            PAGE_HEIGHT - 20f,
            mutedPaint,
        )

        pdfDocument.finishPage(page)

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outputFile = File(exportsDir, "lumi_clinical_report_$generatedDate.pdf")
        FileOutputStream(outputFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()
        return outputFile
    }

    private fun drawBbtChart(
        canvas: Canvas,
        rect: RectF,
        readings: List<BbtReading>,
        unit: String,
        coverlineCelsius: Double?,
        labelPaint: Paint,
    ) {
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(rect, 8f, 8f, framePaint)

        if (readings.isEmpty()) {
            canvas.drawText("No BBT readings logged yet.", rect.left + 16f, rect.centerY(), labelPaint)
            return
        }

        val temps = readings.map { OvulationDetector.convertTemperature(it.temperature, it.temperatureUnit, unit) }
        val minT = temps.min() - 0.3
        val maxT = temps.max() + 0.3
        val range = (maxT - minT).coerceAtLeast(0.8)

        val plotLeft = rect.left + 44f
        val plotRight = rect.right - 14f
        val plotTop = rect.top + 14f
        val plotBottom = rect.bottom - 18f

        fun yForTemp(t: Double): Float =
            plotBottom - (((t - minT) / range).toFloat() * (plotBottom - plotTop))

        fun xForIndex(idx: Int): Float =
            if (readings.size <= 1) (plotLeft + plotRight) / 2f
            else plotLeft + (idx.toFloat() / (readings.size - 1)) * (plotRight - plotLeft)

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BORDER
            strokeWidth = 0.75f
            pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f)
        }
        listOf(minT, (minT + maxT) / 2.0, maxT).forEach { level ->
            val gy = yForTemp(level)
            canvas.drawLine(plotLeft, gy, plotRight, gy, gridPaint)
            canvas.drawText(String.format(Locale.US, "%.1f°", level), rect.left + 6f, gy + 3f, labelPaint)
        }

        if (coverlineCelsius != null) {
            val coverlineDisplay = OvulationDetector.convertTemperature(coverlineCelsius, "C", unit)
            if (coverlineDisplay in minT..maxT) {
                val cy = yForTemp(coverlineDisplay)
                val coverPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(181, 72, 118)
                    strokeWidth = 1.2f
                    pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
                }
                canvas.drawLine(plotLeft, cy, plotRight, cy, coverPaint)
            }
        }

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PLUM
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PLUM }
        val path = Path()
        temps.forEachIndexed { idx, temp ->
            val x = xForIndex(idx)
            val y = yForTemp(temp)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            canvas.drawCircle(x, y, 2.5f, dotPaint)
        }
        if (temps.size >= 2) {
            canvas.drawPath(path, linePaint)
        }
        canvas.drawText(readings.first().readingDate, plotLeft, rect.bottom - 5f, labelPaint)
        if (readings.size >= 2) {
            canvas.drawText(readings.last().readingDate, plotRight - 56f, rect.bottom - 5f, labelPaint)
        }
    }
}
