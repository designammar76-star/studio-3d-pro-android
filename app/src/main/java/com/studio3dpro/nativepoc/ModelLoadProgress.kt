package com.studio3dpro.nativepoc

import kotlin.math.roundToInt

/**
 * Filament 1.82.0 ResourceLoader reports asynchronous load progress as a normalized
 * fraction in [0, 1], despite describing completion as 100 percent in its docs.
 */
object ModelLoadProgress {
    fun percent(progress: Float): Int? {
        if (!progress.isFinite()) return null
        return (progress.coerceIn(0f, 1f) * 100f).roundToInt()
    }
}
