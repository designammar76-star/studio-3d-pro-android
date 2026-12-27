package com.studio3dpro.nativepoc

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorGradeMathTest {
    @Test
    fun neutralGradeProducesIdentityChannelMixer() {
        assertArrayEquals(
            floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f),
            ColorGradeMath.channelMixer(0f, 0f),
            1e-6f
        )
    }

    @Test
    fun zeroHueAndFullSepiaMatchFilamentSepiaReferenceMatrix() {
        val actual = ColorGradeMath.channelMixer(0f, 1f)
        val expected = floatArrayOf(
            0.393f, 0.769f, 0.189f,
            0.349f, 0.686f, 0.168f,
            0.272f, 0.534f, 0.131f
        )
        assertArrayEquals(expected, actual, 1e-6f)
    }

    @Test
    fun fullTurnHueRotationReturnsNeutralIdentity() {
        assertArrayEquals(
            ColorGradeMath.channelMixer(0f, 0f),
            ColorGradeMath.channelMixer(360f, 0f),
            1e-5f
        )
    }

    @Test
    fun hueRotationPreservesNeutralGrayAxis() {
        val matrix = ColorGradeMath.channelMixer(73f, 0f)
        for (row in 0..2) {
            val rowSum = matrix[row * 3] + matrix[row * 3 + 1] + matrix[row * 3 + 2]
            assertEquals(1f, rowSum, 1e-5f)
        }
    }

    @Test
    fun extremeAndInvalidInputsStayFiniteAndWithinFilamentBounds() {
        val matrix = ColorGradeMath.channelMixer(Float.NaN, Float.POSITIVE_INFINITY)
        assertTrue(matrix.all { it.isFinite() && it in -2f..2f })
        assertEquals(0f, ColorGradeMath.brightnessOffset(Float.NaN), 0f)
        assertEquals(0.15f, ColorGradeMath.brightnessOffset(99f), 0f)
        assertEquals(-0.15f, ColorGradeMath.brightnessOffset(-99f), 0f)
    }

    @Test
    fun colorPresetsKeepNeutralDefaultsAvailable() {
        assertEquals(GradeSettings(), ColorGradePreset.NATURAL.settings)
        assertEquals(0f, GradeSettings().exposure, 0f)
        assertEquals(0f, GradeSettings().brightness, 0f)
        assertEquals(1f, GradeSettings().contrast, 0f)
        assertEquals(1f, GradeSettings().saturation, 0f)
        assertEquals(0f, GradeSettings().hueRotationDegrees, 0f)
        assertEquals(0f, GradeSettings().sepia, 0f)
        assertEquals(0f, GradeSettings().temperature, 0f)
        assertEquals(0f, GradeSettings().tint, 0f)
    }
}
