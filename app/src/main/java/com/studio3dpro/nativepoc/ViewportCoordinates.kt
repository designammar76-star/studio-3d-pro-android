package com.studio3dpro.nativepoc

import kotlin.math.floor

data class ViewportPixel(val x: Int, val y: Int)

/**
 * Maps Android touch coordinates (origin top-left) into Filament viewport pixel
 * coordinates (origin bottom-left), accounting for viewport offsets and scaling.
 */
object ViewportCoordinates {
    fun mapTap(
        touchX: Float,
        touchY: Float,
        surfaceWidth: Int,
        surfaceHeight: Int,
        viewportLeft: Int,
        viewportBottom: Int,
        viewportWidth: Int,
        viewportHeight: Int
    ): ViewportPixel? {
        if (!touchX.isFinite() || !touchY.isFinite()) return null
        if (surfaceWidth <= 0 || surfaceHeight <= 0) return null
        if (viewportWidth <= 0 || viewportHeight <= 0) return null

        val normalizedX = (touchX / surfaceWidth).coerceIn(0f, 1f)
        val normalizedTopY = (touchY / surfaceHeight).coerceIn(0f, 1f)
        val localX = floor(normalizedX * viewportWidth)
            .toInt()
            .coerceIn(0, viewportWidth - 1)
        val localTopY = floor(normalizedTopY * viewportHeight)
            .toInt()
            .coerceIn(0, viewportHeight - 1)

        return ViewportPixel(
            x = viewportLeft + localX,
            y = viewportBottom + (viewportHeight - 1 - localTopY)
        )
    }
}
