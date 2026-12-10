package com.edu.feature.analytics.presentation.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DonutGeometryTest {

    private val fractions = listOf(0.5f, 0.25f, 0.25f)

    private fun hit(dx: Float, dy: Float, shares: List<Float> = fractions) =
        donutSegmentAt(dx, dy, innerRadius = 40f, outerRadius = 80f, fractions = shares)

    @Test
    fun `Should hit the first segment at three o'clock`() {
        assertEquals(0, hit(60f, 1f))
    }

    @Test
    fun `Should hit the second segment in the lower left`() {
        assertEquals(1, hit(-45f, 45f))
    }

    @Test
    fun `Should hit the last segment just before twelve o'clock`() {
        assertEquals(2, hit(-1f, -60f))
    }

    @Test
    fun `Should miss the hole`() {
        assertNull(hit(10f, 10f))
    }

    @Test
    fun `Should miss outside the ring`() {
        assertNull(hit(90f, 0f))
    }

    @Test
    fun `Should leave no gap when rounded shares fall short of one`() {
        assertEquals(2, hit(-0.01f, -60f, listOf(0.3333f, 0.3333f, 0.3333f)))
    }

    @Test
    fun `Should hit nothing without segments`() {
        assertNull(hit(60f, 0f, emptyList()))
    }
}
