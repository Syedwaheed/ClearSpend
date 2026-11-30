package com.edu.feature.analytics.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edu.core.presentation.designsystem.Blue
import com.edu.core.presentation.designsystem.Outline
import com.edu.core.presentation.designsystem.Surface
import com.edu.feature.analytics.presentation.model.CategorySliceUi

private val DonutSize = 170.dp
private val DonutRadius = 66.dp
private val DonutStroke = 20.dp
private val DonutFocusedStroke = 26.dp
private val DonutGap = 3.dp
private const val DIMMED_ALPHA = 0.22f

/**
 * Spending by category (17/18). Tapping a segment focuses it; the category rows
 * underneath offer the same action to accessibility services.
 */
@Composable
internal fun DonutChart(
    slices: List<CategorySliceUi>,
    focusedCategory: String?,
    contentDescription: String,
    onSliceTap: (category: String) -> Unit,
    onOutsideTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentSlices by rememberUpdatedState(slices)
    val currentOnSliceTap by rememberUpdatedState(onSliceTap)
    val currentOnOutsideTap by rememberUpdatedState(onOutsideTap)
    val hasFocus = slices.any { it.name == focusedCategory }

    Canvas(
        modifier = modifier
            .size(DonutSize)
            .semantics { this.contentDescription = contentDescription }
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    val radius = DonutRadius.toPx()
                    // A little slack either side of the ring makes thin segments easier to hit.
                    val reach = DonutStroke.toPx()
                    val index = donutSegmentAt(
                        dx = tap.x - size.width / 2f,
                        dy = tap.y - size.height / 2f,
                        innerRadius = radius - reach,
                        outerRadius = radius + reach,
                        fractions = currentSlices.map { it.fraction },
                    )
                    if (index == null) currentOnOutsideTap() else currentOnSliceTap(currentSlices[index].name)
                }
            },
    ) {
        val radius = DonutRadius.toPx()
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(radius * 2, radius * 2)
        if (slices.isEmpty()) {
            drawArc(Outline, 0f, 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(DonutStroke.toPx()))
            return@Canvas
        }
        val gapDegrees = if (slices.size > 1) Math.toDegrees((DonutGap.toPx() / radius).toDouble()).toFloat() else 0f
        val total = slices.sumOf { it.fraction.toDouble() }.toFloat()
        var start = -90f
        slices.forEach { slice ->
            val sweep = if (total > 0f) 360f * slice.fraction / total else 0f
            val focused = slice.name == focusedCategory
            drawArc(
                color = Color(slice.colorArgb).copy(alpha = if (hasFocus && !focused) DIMMED_ALPHA else 1f),
                startAngle = start,
                sweepAngle = (sweep - gapDegrees).coerceAtLeast(0.5f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke((if (focused) DonutFocusedStroke else DonutStroke).toPx()),
            )
            start += sweep
        }
    }
}

private val PreviousLine = Color(0xFF9AA3AF)

/** Cumulative spend: this month solid with a filled area, last month dashed. */
@Composable
internal fun PaceChart(
    points: List<Float>,
    previousPoints: List<Float>,
    axisDays: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(132.dp)
            .semantics { this.contentDescription = contentDescription },
    ) {
        val inset = 6.dp.toPx()
        val plotHeight = size.height - inset * 2
        val bottom = inset + plotHeight
        fun at(index: Int, value: Float) = Offset(
            x = if (axisDays > 1) size.width * index / (axisDays - 1) else 0f,
            y = bottom - plotHeight * value.coerceIn(0f, 1f),
        )

        listOf(0.25f, 0.5f, 0.75f).forEach { line ->
            val y = inset + plotHeight * line
            drawLine(Outline, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        if (previousPoints.isNotEmpty()) {
            drawPath(
                path = linePath(previousPoints.mapIndexed(::at)),
                color = PreviousLine,
                style = Stroke(
                    width = 2.dp.toPx(),
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
                ),
            )
        }
        if (points.isNotEmpty()) {
            val offsets = points.mapIndexed(::at)
            val area = linePath(offsets).apply {
                lineTo(offsets.last().x, bottom)
                lineTo(offsets.first().x, bottom)
                close()
            }
            drawPath(area, Brush.verticalGradient(listOf(Blue.copy(alpha = 0.28f), Blue.copy(alpha = 0f)), inset, bottom))
            drawPath(
                path = linePath(offsets),
                color = Blue,
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawCircle(Surface, radius = 5.dp.toPx(), center = offsets.last())
            drawCircle(Blue, radius = 5.dp.toPx(), center = offsets.last(), style = Stroke(2.6.dp.toPx()))
        }
    }
}

private fun linePath(points: List<Offset>): Path = Path().apply {
    points.forEachIndexed { index, point -> if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y) }
}

/** The two bars of one month in the "Last 6 months" chart. */
@Composable
internal fun GroupedBars(
    inFraction: Float,
    outFraction: Float,
    inColor: Color,
    outColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.width(21.dp).height(86.dp)) {
        val barWidth = 9.dp.toPx()
        val gap = 3.dp.toPx()
        fun bar(x: Float, fraction: Float, color: Color) {
            if (fraction <= 0f) return
            val height = (size.height * fraction).coerceAtLeast(2.dp.toPx())
            drawRoundRect(color, Offset(x, size.height - height), Size(barWidth, height), CornerRadius(3.dp.toPx()))
        }
        bar(0f, inFraction, inColor)
        bar(barWidth + gap, outFraction, outColor)
    }
}

/** A rounded progress bar on a track. */
@Composable
internal fun ProgressBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = Outline,
    thickness: Dp = 5.dp,
) {
    val animated by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "progress")
    Canvas(modifier = modifier.height(thickness)) {
        val corner = CornerRadius(size.height / 2)
        drawRoundRect(trackColor, size = size, cornerRadius = corner)
        if (animated > 0f) {
            drawRoundRect(color, size = Size((size.width * animated).coerceAtLeast(size.height), size.height), cornerRadius = corner)
        }
    }
}

/** Bills and everyday spending as two pieces of one bar. */
@Composable
internal fun SplitBar(
    firstFraction: Float,
    firstColor: Color,
    secondColor: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
    hasValue: Boolean = true,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
            .semantics { this.contentDescription = contentDescription },
    ) {
        val corner = CornerRadius(size.height / 2)
        if (!hasValue) {
            drawRoundRect(Outline, size = size, cornerRadius = corner)
            return@Canvas
        }
        val fraction = firstFraction.coerceIn(0f, 1f)
        val gap = if (fraction > 0f && fraction < 1f) 3.dp.toPx() else 0f
        val first = (size.width - gap) * fraction
        if (first > 0f) drawRoundRect(firstColor, size = Size(first, size.height), cornerRadius = corner)
        val second = size.width - gap - first
        if (second > 0f) drawRoundRect(secondColor, Offset(first + gap, 0f), Size(second, size.height), corner)
    }
}
