package com.edu.feature.analytics.presentation.components

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Which donut segment a tap hit, or null outside the ring. Segments start at
 * 12 o'clock and run clockwise, each [fractions] of the circle. Coordinates are
 * relative to the centre, y pointing down.
 */
internal fun donutSegmentAt(
    dx: Float,
    dy: Float,
    innerRadius: Float,
    outerRadius: Float,
    fractions: List<Float>,
): Int? {
    val distance = hypot(dx, dy)
    if (distance < innerRadius || distance > outerRadius) return null
    val total = fractions.sum()
    if (total <= 0f) return null
    val turn = ((atan2(dx, -dy) / (2 * PI) + 1.0) % 1.0).toFloat()
    var end = 0f
    fractions.forEachIndexed { index, fraction ->
        // Normalised so rounding in the shares never leaves a dead sliver at the end.
        end += fraction / total
        if (turn < end) return index
    }
    return fractions.lastIndex
}
