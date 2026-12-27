package com.studio3dpro.nativepoc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ModelLoadProgressTest {
    @Test
    fun normalizedFractionsConvertToPercent() {
        assertEquals(0, ModelLoadProgress.percent(0f))
        assertEquals(25, ModelLoadProgress.percent(0.25f))
        assertEquals(50, ModelLoadProgress.percent(0.5f))
        assertEquals(100, ModelLoadProgress.percent(1f))
    }

    @Test
    fun outOfRangeProgressIsClamped() {
        assertEquals(0, ModelLoadProgress.percent(-1f))
        assertEquals(100, ModelLoadProgress.percent(2f))
    }

    @Test
    fun nonFiniteProgressIsIgnored() {
        assertNull(ModelLoadProgress.percent(Float.NaN))
        assertNull(ModelLoadProgress.percent(Float.POSITIVE_INFINITY))
        assertNull(ModelLoadProgress.percent(Float.NEGATIVE_INFINITY))
    }

    @Test
    fun intermediateProgressRoundsToNearestPercent() {
        assertEquals(34, ModelLoadProgress.percent(0.335f))
        assertEquals(67, ModelLoadProgress.percent(0.665f))
    }
}
