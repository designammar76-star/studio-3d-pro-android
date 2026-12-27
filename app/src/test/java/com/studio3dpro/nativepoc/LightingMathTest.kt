package com.studio3dpro.nativepoc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LightingMathTest {
    @Test
    fun defaultRigPreservesExistingPresetIntensity() {
        val defaults = LightingRigSettings()
        assertEquals(defaults, LightingMath.normalized(defaults))
        assertEquals(100_000f, LightingMath.scaledIntensity(100_000f, defaults.keyIntensityScale), 0f)
        assertEquals(18_000f, LightingMath.scaledIntensity(18_000f, defaults.fillIntensityScale), 0f)
        assertEquals(15_000f, LightingMath.scaledIntensity(15_000f, defaults.rimIntensityScale), 0f)
    }

    @Test
    fun zeroScaleCanDisableAnIndividualLight() {
        assertEquals(0f, LightingMath.scaledIntensity(120_000f, 0f), 0f)
    }

    @Test
    fun scalesAreClampedToTheSupportedRange() {
        val normalized = LightingMath.normalized(
            LightingRigSettings(
                keyIntensityScale = -1f,
                fillIntensityScale = 1.25f,
                rimIntensityScale = 4f
            )
        )
        assertEquals(0f, normalized.keyIntensityScale, 0f)
        assertEquals(1.25f, normalized.fillIntensityScale, 0f)
        assertEquals(2f, normalized.rimIntensityScale, 0f)
    }

    @Test
    fun invalidScaleFallsBackToNeutralAndInvalidBaseIntensityIsIgnored() {
        assertEquals(1f, LightingMath.normalized(LightingRigSettings(Float.NaN, Float.POSITIVE_INFINITY, 1f)).keyIntensityScale, 0f)
        assertEquals(1f, LightingMath.normalized(LightingRigSettings(Float.NaN, Float.POSITIVE_INFINITY, 1f)).fillIntensityScale, 0f)
        assertEquals(0f, LightingMath.scaledIntensity(Float.NaN, 1f), 0f)
        assertEquals(0f, LightingMath.scaledIntensity(-10f, 1f), 0f)
    }

    @Test
    fun allNormalizedMultipliersRemainFiniteAndInRange() {
        val settings = LightingMath.normalized(
            LightingRigSettings(Float.NEGATIVE_INFINITY, 0.75f, Float.NaN)
        )
        assertTrue(
            listOf(settings.keyIntensityScale, settings.fillIntensityScale, settings.rimIntensityScale)
                .all { it.isFinite() && it in 0f..2f }
        )
    }
}
