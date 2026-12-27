package com.studio3dpro.nativepoc

/**
 * Relative strengths for the three direct-light sources. A value of 1.0 preserves
 * the existing preset exactly; 0.0 disables that source without changing its color
 * or direction, and 2.0 doubles its preset intensity.
 */
data class LightingRigSettings(
    val keyIntensityScale: Float = 1f,
    val fillIntensityScale: Float = 1f,
    val rimIntensityScale: Float = 1f
)

object LightingMath {
    private const val MIN_SCALE = 0f
    private const val MAX_SCALE = 2f

    fun normalized(settings: LightingRigSettings): LightingRigSettings = LightingRigSettings(
        keyIntensityScale = normalizeScale(settings.keyIntensityScale),
        fillIntensityScale = normalizeScale(settings.fillIntensityScale),
        rimIntensityScale = normalizeScale(settings.rimIntensityScale)
    )

    fun scaledIntensity(baseIntensity: Float, scale: Float): Float {
        if (!baseIntensity.isFinite() || baseIntensity <= 0f) return 0f
        return baseIntensity * normalizeScale(scale)
    }

    private fun normalizeScale(value: Float): Float {
        if (!value.isFinite()) return 1f
        return value.coerceIn(MIN_SCALE, MAX_SCALE)
    }
}
