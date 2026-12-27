package com.nebulatech.lumi.insights.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nebulatech.lumi.data.model.CycleDefaults
import com.nebulatech.lumi.ui.theme.LiterataFontFamily
import com.nebulatech.lumi.ui.theme.LumiTheme
import com.nebulatech.lumi.ui.theme.LumiThemeDefaults
import com.nebulatech.lumi.ui.theme.ManropeFontFamily
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

data class HormoneLevels(
    val estrogen: Float,     // pg/mL
    val progesterone: Float, // ng/mL
    val lh: Float,           // mIU/mL
    val fsh: Float,          // mIU/mL
    val phaseName: String,
)

private enum class HormoneSeries(val label: String) {
    ESTROGEN("Estrogen"),
    PROGESTERONE("Progesterone"),
    LH("LH"),
    FSH("FSH"),
}

fun calculateHormonesForDay(
    day: Float,
    cycleLength: Int = CycleDefaults.DEFAULT_CYCLE_LENGTH,
    periodLength: Int = CycleDefaults.DEFAULT_PERIOD_DURATION,
): HormoneLevels {
    val safeCycleLength = cycleLength.coerceIn(CycleDefaults.MIN_CYCLE_LENGTH, CycleDefaults.MAX_CYCLE_LENGTH)
    val safePeriodLength = periodLength.coerceIn(CycleDefaults.MIN_PERIOD_DURATION, CycleDefaults.MAX_PERIOD_DURATION)
    val d = day.coerceIn(1f, safeCycleLength.toFloat())

    val ovulationDay = maxOf(safeCycleLength - CycleDefaults.DEFAULT_LUTEAL_PHASE_DAYS, safePeriodLength + 2).toFloat()
    val follicularRiseStart = (safePeriodLength + 2.5f).coerceAtMost(ovulationDay - 2f)
    val surgePeakDay = ovulationDay - 0.5f
    val lutealMidDay = ovulationDay + (safeCycleLength - ovulationDay) * 0.55f

    // Estrogen curve (pg/mL)
    val estrogen = when {
        d < follicularRiseStart -> 50f
        d <= surgePeakDay -> {
            val t = ((d - follicularRiseStart) / (surgePeakDay - follicularRiseStart).coerceAtLeast(1f))
            50f + 290f * sin(t * (Math.PI / 2)).toFloat()
        }
        d <= ovulationDay + 2f -> {
            val t = ((d - surgePeakDay) / ((ovulationDay + 2f) - surgePeakDay).coerceAtLeast(1f))
            340f - 250f * sin(t * (Math.PI / 2)).toFloat()
        }
        d <= lutealMidDay -> {
            val t = ((d - (ovulationDay + 2f)) / (lutealMidDay - (ovulationDay + 2f)).coerceAtLeast(1f))
            90f + 100f * sin(t * (Math.PI / 2)).toFloat()
        }
        else -> {
            val t = ((d - lutealMidDay) / (safeCycleLength - lutealMidDay).coerceAtLeast(1f))
            190f - 140f * t
        }
    }.coerceIn(20f, 350f)

    // Progesterone curve (ng/mL)
    val progesterone = when {
        d < surgePeakDay -> 0.5f
        d <= lutealMidDay -> {
            val t = ((d - surgePeakDay) / (lutealMidDay - surgePeakDay).coerceAtLeast(1f))
            0.5f + 17.5f * sin(t * (Math.PI / 2)).toFloat()
        }
        else -> {
            val t = ((d - lutealMidDay) / (safeCycleLength - lutealMidDay).coerceAtLeast(1f))
            18.0f - 17.5f * t
        }
    }.coerceIn(0.5f, 20.0f)

    // LH surge (mIU/mL)
    val lh = when {
        d in (surgePeakDay - 2f)..(surgePeakDay + 2f) -> {
            5f + 55f * exp(-((d - surgePeakDay) / 0.8).pow(2.0)).toFloat()
        }
        else -> 5f
    }.coerceIn(5f, 65f)

    // FSH surge (mIU/mL)
    val fsh = when {
        d in (surgePeakDay - 2f)..(surgePeakDay + 2f) -> {
            8f + 27f * exp(-((d - surgePeakDay) / 0.9).pow(2.0)).toFloat()
        }
        else -> 8f
    }.coerceIn(5f, 35f)

    val phaseName = when {
        d <= safePeriodLength + 0.5f -> "Menstruation"
        d <= ovulationDay - 1.5f -> "Follicular"
        d <= ovulationDay + 1.5f -> "Ovulation"
        else -> "Luteal"
    }

    return HormoneLevels(estrogen, progesterone, lh, fsh, phaseName)
}

@Composable
fun InteractiveHormoneChartCard(
    initialDay: Int = 1,
    cycleLength: Int = CycleDefaults.DEFAULT_CYCLE_LENGTH,
    periodLength: Int = CycleDefaults.DEFAULT_PERIOD_DURATION,
    modifier: Modifier = Modifier,
) {
    val c = LumiThemeDefaults.colors
    val isDark = c.background.luminance() < 0.5f

    val safeCycleLength = cycleLength.coerceIn(CycleDefaults.MIN_CYCLE_LENGTH, CycleDefaults.MAX_CYCLE_LENGTH)
    val safePeriodLength = periodLength.coerceIn(CycleDefaults.MIN_PERIOD_DURATION, CycleDefaults.MAX_PERIOD_DURATION)
    val maxDaySpan = (safeCycleLength - 1).toFloat().coerceAtLeast(1f)
    val ovulationDay = maxOf(safeCycleLength - CycleDefaults.DEFAULT_LUTEAL_PHASE_DAYS, safePeriodLength + 2).toFloat()

    var selectedDay by remember(initialDay, safeCycleLength) {
        mutableFloatStateOf(initialDay.toFloat().coerceIn(1f, safeCycleLength.toFloat()))
    }
    var focusedHormone by remember { mutableStateOf<HormoneSeries?>(null) }

    val selectedDayInt = selectedDay.roundToInt().coerceIn(1, safeCycleLength)
    val currentHormones = remember(selectedDay, safeCycleLength, safePeriodLength) {
        calculateHormonesForDay(selectedDay, safeCycleLength, safePeriodLength)
    }

    // Refined theme-aware botanical palette
    val estrogenColor = if (isDark) Color(0xFF7AA8FF) else Color(0xFF3B6FD8)
    val progesteroneColor = if (isDark) Color(0xFF5ED3A2) else Color(0xFF2C8C68)
    val lhColor = if (isDark) Color(0xFFF5B056) else Color(0xFFD97706)
    val fshColor = if (isDark) Color(0xFFF27D9B) else Color(0xFFC8436A)

    val seriesSamples = remember(safeCycleLength, safePeriodLength) {
        val stepCount = 96
        val days = FloatArray(stepCount + 1)
        val est = FloatArray(stepCount + 1)
        val prog = FloatArray(stepCount + 1)
        val lh = FloatArray(stepCount + 1)
        val fsh = FloatArray(stepCount + 1)
        for (i in 0..stepCount) {
            val d = 1f + (i.toFloat() / stepCount) * maxDaySpan
            val h = calculateHormonesForDay(d, safeCycleLength, safePeriodLength)
            days[i] = d
            est[i] = (h.estrogen / 360f).coerceIn(0.05f, 0.96f)
            prog[i] = (h.progesterone / 20f).coerceIn(0.03f, 0.94f)
            lh[i] = (h.lh / 65f).coerceIn(0.04f, 0.96f)
            fsh[i] = (h.fsh / 42f).coerceIn(0.04f, 0.80f)
        }
        CurveSamples(days, est, prog, lh, fsh)
    }

    val textMeasurer = rememberTextMeasurer()

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = c.cardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp),
        border = if (isDark) BorderStroke(1.dp, c.dividerSubtle) else null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "Hormone Cycle Tracker",
                        fontFamily = LiterataFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Tap or drag chart to inspect daily levels",
                        fontFamily = ManropeFontFamily,
                        fontSize = 12.sp,
                        color = c.textMuted,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.roseTintLight)
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "Day $selectedDayInt · ${currentHormones.phaseName}",
                        fontFamily = ManropeFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.primary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Normalized Smooth Canvas Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(232.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(maxDaySpan) {
                            detectTapGestures { offset ->
                                val paddingLeft = 34.dp.toPx()
                                val paddingRight = 14.dp.toPx()
                                val chartWidth = size.width - paddingLeft - paddingRight
                                if (chartWidth > 0f) {
                                    val ratio = ((offset.x - paddingLeft) / chartWidth).coerceIn(0f, 1f)
                                    selectedDay = 1f + ratio * maxDaySpan
                                }
                            }
                        }
                        .pointerInput(maxDaySpan) {
                            detectDragGestures { change, _ ->
                                val paddingLeft = 34.dp.toPx()
                                val paddingRight = 14.dp.toPx()
                                val chartWidth = size.width - paddingLeft - paddingRight
                                if (chartWidth > 0f) {
                                    val ratio = ((change.position.x - paddingLeft) / chartWidth).coerceIn(0f, 1f)
                                    selectedDay = 1f + ratio * maxDaySpan
                                }
                            }
                        },
                ) {
                    val w = size.width
                    val h = size.height

                    val paddingLeft = 34.dp.toPx()
                    val paddingRight = 14.dp.toPx()
                    val paddingTop = 28.dp.toPx()
                    val paddingBottom = 42.dp.toPx()

                    val chartW = w - paddingLeft - paddingRight
                    val chartH = h - paddingTop - paddingBottom
                    val baselineY = paddingTop + chartH

                    fun dayToX(day: Float): Float =
                        paddingLeft + ((day - 1f) / maxDaySpan).coerceIn(0f, 1f) * chartW

                    fun normToY(norm: Float): Float =
                        paddingTop + (1f - norm.coerceIn(0f, 1f)) * chartH

                    val periodEndDay = (safePeriodLength + 0.5f).coerceAtMost(ovulationDay - 1.5f)
                    val ovuStartDay = (ovulationDay - 1.2f).coerceAtLeast(1f)
                    val ovuEndDay = (ovulationDay + 1.2f).coerceAtMost(safeCycleLength.toFloat())

                    // 1. Soft Phase Background Washes (no harsh solid blocks)
                    val mensX2 = dayToX(periodEndDay)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                c.primary.copy(alpha = if (isDark) 0.12f else 0.08f),
                                Color.Transparent,
                            ),
                            startY = paddingTop,
                            endY = baselineY,
                        ),
                        topLeft = Offset(paddingLeft, paddingTop),
                        size = Size((mensX2 - paddingLeft).coerceAtLeast(0f), chartH),
                    )

                    val ovuX1 = dayToX(ovuStartDay)
                    val ovuX2 = dayToX(ovuEndDay)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                estrogenColor.copy(alpha = if (isDark) 0.16f else 0.12f),
                                estrogenColor.copy(alpha = 0.02f),
                            ),
                            startY = paddingTop,
                            endY = baselineY,
                        ),
                        topLeft = Offset(ovuX1, paddingTop),
                        size = Size((ovuX2 - ovuX1).coerceAtLeast(0f), chartH),
                    )
                    drawLine(
                        color = estrogenColor.copy(alpha = 0.22f),
                        start = Offset(ovuX1, paddingTop),
                        end = Offset(ovuX1, baselineY),
                        strokeWidth = 1.dp.toPx(),
                    )
                    drawLine(
                        color = estrogenColor.copy(alpha = 0.22f),
                        start = Offset(ovuX2, paddingTop),
                        end = Offset(ovuX2, baselineY),
                        strokeWidth = 1.dp.toPx(),
                    )

                    // Subtle "OVU" band caption if cursor pill isn't sitting directly above it
                    val ovuCenterX = (ovuX1 + ovuX2) / 2f
                    val cursorX = dayToX(selectedDay)
                    if (abs(cursorX - ovuCenterX) > 36.dp.toPx()) {
                        val ovuTag = textMeasurer.measure(
                            text = "OVU",
                            style = TextStyle(
                                fontFamily = ManropeFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = estrogenColor.copy(alpha = 0.85f),
                            ),
                        )
                        drawText(
                            textLayoutResult = ovuTag,
                            topLeft = Offset(
                                ovuCenterX - ovuTag.size.width / 2f,
                                paddingTop - ovuTag.size.height - 5.dp.toPx(),
                            ),
                        )
                    }

                    // 2. Subtle Dashed Horizontal Gridlines + micro Y-axis labels
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 7f), 0f)
                    listOf(
                        0.25f to "Low",
                        0.55f to "Med",
                        0.85f to "High",
                    ).forEach { (level, label) ->
                        val y = normToY(level)
                        drawLine(
                            color = c.outlineVariant.copy(alpha = 0.35f),
                            start = Offset(paddingLeft, y),
                            end = Offset(w - paddingRight, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect,
                        )
                        val labelResult = textMeasurer.measure(
                            text = label,
                            style = TextStyle(
                                fontFamily = ManropeFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = c.textSubtle,
                            ),
                        )
                        drawText(
                            textLayoutResult = labelResult,
                            topLeft = Offset(
                                (paddingLeft - labelResult.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                                y - labelResult.size.height / 2f,
                            ),
                        )
                    }

                    // Baseline
                    drawLine(
                        color = c.dividerSubtle,
                        start = Offset(paddingLeft, baselineY),
                        end = Offset(w - paddingRight, baselineY),
                        strokeWidth = 1.2.dp.toPx(),
                    )

                    // 3. Draw Curves (FSH, LH, Progesterone, Estrogen — primary curve on top)
                    val orderedSeries = listOf(
                        Triple(HormoneSeries.FSH, seriesSamples.fsh, fshColor),
                        Triple(HormoneSeries.LH, seriesSamples.lh, lhColor),
                        Triple(HormoneSeries.PROGESTERONE, seriesSamples.progesterone, progesteroneColor),
                        Triple(HormoneSeries.ESTROGEN, seriesSamples.estrogen, estrogenColor),
                    )
                    // Draw focused curve last so it sits cleanly on top
                    val sortedForDraw = orderedSeries.sortedBy { if (it.first == focusedHormone) 1 else 0 }

                    sortedForDraw.forEach { (series, norms, color) ->
                        val isFocused = focusedHormone == series
                        val isDimmed = focusedHormone != null && !isFocused
                        val pts = List(seriesSamples.days.size) { i ->
                            Offset(dayToX(seriesSamples.days[i]), normToY(norms[i]))
                        }
                        drawSmoothHormoneSeries(
                            points = pts,
                            color = color,
                            baselineY = baselineY,
                            isFocused = isFocused,
                            isDimmed = isDimmed,
                            isDark = isDark,
                        )
                    }

                    // 4. Scrubber Vertical Gradient Line
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                c.primary.copy(alpha = 0.85f),
                                c.primary.copy(alpha = 0.25f),
                            ),
                            startY = paddingTop,
                            endY = baselineY,
                        ),
                        start = Offset(cursorX, paddingTop),
                        end = Offset(cursorX, baselineY),
                        strokeWidth = 1.5.dp.toPx(),
                    )

                    // 5. Halo Dots on Active Curves at selectedDay
                    val selDots = listOf(
                        Triple(HormoneSeries.FSH, (currentHormones.fsh / 42f).coerceIn(0.04f, 0.80f), fshColor),
                        Triple(HormoneSeries.LH, (currentHormones.lh / 65f).coerceIn(0.04f, 0.96f), lhColor),
                        Triple(HormoneSeries.PROGESTERONE, (currentHormones.progesterone / 20f).coerceIn(0.03f, 0.94f), progesteroneColor),
                        Triple(HormoneSeries.ESTROGEN, (currentHormones.estrogen / 360f).coerceIn(0.05f, 0.96f), estrogenColor),
                    )
                    selDots.forEach { (series, norm, color) ->
                        if (focusedHormone == null || focusedHormone == series) {
                            val pt = Offset(cursorX, normToY(norm))
                            drawCircle(
                                color = color.copy(alpha = 0.26f),
                                radius = 8.dp.toPx(),
                                center = pt,
                            )
                            drawCircle(
                                color = color,
                                radius = 4.5.dp.toPx(),
                                center = pt,
                            )
                            drawCircle(
                                color = c.cardSurface,
                                radius = 2.dp.toPx(),
                                center = pt,
                            )
                        }
                    }

                    // 6. Floating Day Pill Centered Above Scrubber
                    val pillText = textMeasurer.measure(
                        text = "Day $selectedDayInt",
                        style = TextStyle(
                            fontFamily = ManropeFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        ),
                    )
                    val pillHPad = 8.dp.toPx()
                    val pillVPad = 3.dp.toPx()
                    val pillW = pillText.size.width + pillHPad * 2
                    val pillH = pillText.size.height + pillVPad * 2
                    val pillX = (cursorX - pillW / 2f).coerceIn(paddingLeft, w - paddingRight - pillW)
                    val pillY = (paddingTop - pillH - 4.dp.toPx()).coerceAtLeast(0f)

                    drawRoundRect(
                        color = c.primary,
                        topLeft = Offset(pillX, pillY),
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(pillH / 2f, pillH / 2f),
                    )
                    drawText(
                        textLayoutResult = pillText,
                        topLeft = Offset(pillX + pillHPad, pillY + pillVPad),
                    )

                    // 7. Exact Key X-Axis Day Ticks (deduplicated & spaced)
                    val candidateTicks = listOf(
                        1,
                        safePeriodLength,
                        ovulationDay.roundToInt(),
                        ((ovulationDay + safeCycleLength) / 2f).roundToInt(),
                        safeCycleLength,
                    ).distinct().sorted()

                    val minSpacingPx = 22.dp.toPx()
                    val placedTicks = mutableListOf<Pair<Int, Float>>()
                    candidateTicks.forEach { day ->
                        val x = dayToX(day.toFloat())
                        if (placedTicks.isEmpty() || x - placedTicks.last().second >= minSpacingPx) {
                            placedTicks.add(day to x)
                        }
                    }
                    val closestTickDay = placedTicks.minByOrNull { abs(it.first - selectedDayInt) }?.first

                    placedTicks.forEach { (day, x) ->
                        val isHighlighted = day == closestTickDay
                        val tickResult = textMeasurer.measure(
                            text = "$day",
                            style = TextStyle(
                                fontFamily = ManropeFontFamily,
                                fontSize = 10.sp,
                                fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal,
                                color = if (isHighlighted) c.primary else c.textSubtle,
                            ),
                        )
                        val tx = (x - tickResult.size.width / 2f).coerceIn(paddingLeft, w - paddingRight - tickResult.size.width)
                        drawText(
                            textLayoutResult = tickResult,
                            topLeft = Offset(tx, baselineY + 5.dp.toPx()),
                        )
                    }

                    // 8. Phase Timeline Bar + Centered Phase Labels
                    val barY = baselineY + 22.dp.toPx()
                    val barHeight = 4.dp.toPx()
                    val gap = 2.dp.toPx()

                    val phases = listOf(
                        PhaseSegment("Menstrual", "Menstruation", 1f, periodEndDay, c.primary),
                        PhaseSegment("Follicular", "Follicular", periodEndDay, ovuStartDay, progesteroneColor.copy(alpha = 0.72f)),
                        PhaseSegment("Ovu", "Ovulation", ovuStartDay, ovuEndDay, estrogenColor),
                        PhaseSegment("Luteal", "Luteal", ovuEndDay, safeCycleLength.toFloat(), lhColor.copy(alpha = 0.78f)),
                    )

                    phases.forEach { seg ->
                        val startX = dayToX(seg.startDay) + gap / 2f
                        val endX = dayToX(seg.endDay) - gap / 2f
                        val segW = (endX - startX).coerceAtLeast(2.dp.toPx())
                        val isActive = currentHormones.phaseName == seg.phaseKey

                        drawRoundRect(
                            color = seg.color.copy(alpha = if (isActive) 0.95f else 0.30f),
                            topLeft = Offset(startX, barY),
                            size = Size(segW, barHeight),
                            cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f),
                        )

                        val lblResult = textMeasurer.measure(
                            text = seg.shortLabel,
                            style = TextStyle(
                                fontFamily = ManropeFontFamily,
                                fontSize = 9.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (isActive) c.textPrimary else c.textSubtle,
                            ),
                        )
                        val maxLeft = w - paddingRight - lblResult.size.width
                        val lx = ((startX + segW / 2f) - lblResult.size.width / 2f).coerceIn(paddingLeft, maxLeft.coerceAtLeast(paddingLeft))
                        if (segW >= 18.dp.toPx()) {
                            drawText(
                                textLayoutResult = lblResult,
                                topLeft = Offset(lx, barY + barHeight + 3.dp.toPx()),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Interactive 2x2 Hormone Metric Cards
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HormoneMetricCard(
                        title = HormoneSeries.ESTROGEN.label,
                        valueText = "${currentHormones.estrogen.roundToInt()} pg/mL",
                        color = estrogenColor,
                        isFocused = focusedHormone == HormoneSeries.ESTROGEN,
                        isDimmed = focusedHormone != null && focusedHormone != HormoneSeries.ESTROGEN,
                        isDark = isDark,
                        onClick = {
                            focusedHormone = if (focusedHormone == HormoneSeries.ESTROGEN) null else HormoneSeries.ESTROGEN
                        },
                        modifier = Modifier.weight(1f),
                    )
                    HormoneMetricCard(
                        title = HormoneSeries.PROGESTERONE.label,
                        valueText = "${String.format(Locale.US, "%.1f", currentHormones.progesterone)} ng/mL",
                        color = progesteroneColor,
                        isFocused = focusedHormone == HormoneSeries.PROGESTERONE,
                        isDimmed = focusedHormone != null && focusedHormone != HormoneSeries.PROGESTERONE,
                        isDark = isDark,
                        onClick = {
                            focusedHormone = if (focusedHormone == HormoneSeries.PROGESTERONE) null else HormoneSeries.PROGESTERONE
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HormoneMetricCard(
                        title = HormoneSeries.LH.label,
                        valueText = "${currentHormones.lh.roundToInt()} mIU/mL",
                        color = lhColor,
                        isFocused = focusedHormone == HormoneSeries.LH,
                        isDimmed = focusedHormone != null && focusedHormone != HormoneSeries.LH,
                        isDark = isDark,
                        onClick = {
                            focusedHormone = if (focusedHormone == HormoneSeries.LH) null else HormoneSeries.LH
                        },
                        modifier = Modifier.weight(1f),
                    )
                    HormoneMetricCard(
                        title = HormoneSeries.FSH.label,
                        valueText = "${currentHormones.fsh.roundToInt()} mIU/mL",
                        color = fshColor,
                        isFocused = focusedHormone == HormoneSeries.FSH,
                        isDimmed = focusedHormone != null && focusedHormone != HormoneSeries.FSH,
                        isDark = isDark,
                        onClick = {
                            focusedHormone = if (focusedHormone == HormoneSeries.FSH) null else HormoneSeries.FSH
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (focusedHormone == null) {
                    "Tap a hormone card to isolate its curve"
                } else {
                    "Showing ${focusedHormone!!.label} · Tap again to show all"
                },
                fontFamily = ManropeFontFamily,
                fontSize = 11.sp,
                color = c.textSubtle,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Sleek Day Scrubber Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Day 1",
                    fontFamily = ManropeFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.textMuted,
                )

                Spacer(modifier = Modifier.width(8.dp))

                Slider(
                    value = selectedDay,
                    onValueChange = { selectedDay = it },
                    valueRange = 1f..safeCycleLength.toFloat(),
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = c.primary,
                        activeTrackColor = c.primary,
                        inactiveTrackColor = c.borderSoft,
                    ),
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "Day $safeCycleLength",
                    fontFamily = ManropeFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.textMuted,
                )
            }
        }
    }
}

private class CurveSamples(
    val days: FloatArray,
    val estrogen: FloatArray,
    val progesterone: FloatArray,
    val lh: FloatArray,
    val fsh: FloatArray,
)

private data class PhaseSegment(
    val shortLabel: String,
    val phaseKey: String,
    val startDay: Float,
    val endDay: Float,
    val color: Color,
)

private fun DrawScope.drawSmoothHormoneSeries(
    points: List<Offset>,
    color: Color,
    baselineY: Float,
    isFocused: Boolean,
    isDimmed: Boolean,
    isDark: Boolean,
) {
    if (points.size < 2) return

    val linePath = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 0 until points.size - 1) {
            val p0 = points[i]
            val p1 = points[i + 1]
            val midX = (p0.x + p1.x) / 2f
            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
        }
    }

    val curveAlpha = if (isDimmed) 0.20f else 1f

    if (!isDimmed) {
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, baselineY)
            lineTo(points.first().x, baselineY)
            close()
        }
        val topFillAlpha = when {
            isFocused && isDark -> 0.26f
            isFocused -> 0.20f
            isDark -> 0.14f
            else -> 0.10f
        }
        val minY = points.minOf { it.y }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = topFillAlpha), Color.Transparent),
                startY = minY,
                endY = baselineY,
            ),
        )
    }

    if (isFocused) {
        drawPath(
            path = linePath,
            color = color.copy(alpha = 0.22f),
            style = Stroke(
                width = 6.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }

    drawPath(
        path = linePath,
        color = color.copy(alpha = curveAlpha),
        style = Stroke(
            width = if (isFocused) 3.dp.toPx() else 2.5.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}

@Composable
private fun HormoneMetricCard(
    title: String,
    valueText: String,
    color: Color,
    isFocused: Boolean,
    isDimmed: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LumiThemeDefaults.colors
    val targetBg = if (isFocused) {
        color.copy(alpha = if (isDark) 0.16f else 0.10f)
    } else {
        c.surfaceSoft
    }
    val bgColor by animateColorAsState(targetBg, tween(180), label = "HormoneCardBg")
    val borderColor by animateColorAsState(if (isFocused) color else c.borderSoft, tween(180), label = "HormoneCardBorder")

    Surface(
        modifier = modifier
            .alpha(if (isDimmed) 0.55f else 1f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    fontFamily = ManropeFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textMuted,
                    maxLines = 1,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = valueText,
                fontFamily = LiterataFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary,
                maxLines = 1,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0A0C)
@Composable
private fun InteractiveHormoneChartCardDarkPreview() {
    LumiTheme(darkTheme = true) {
        InteractiveHormoneChartCard(
            initialDay = 14,
            cycleLength = 28,
            periodLength = 5,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF9F7)
@Composable
private fun InteractiveHormoneChartCardLightPreview() {
    LumiTheme(darkTheme = false) {
        InteractiveHormoneChartCard(
            initialDay = 3,
            cycleLength = 28,
            periodLength = 5,
            modifier = Modifier.padding(16.dp),
        )
    }
}
