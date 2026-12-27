package com.studio3dpro.nativepoc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ViewportCoordinatesTest {
    @Test
    fun topLeftAndroidTouchMapsToTopLeftFilamentPixel() {
        assertEquals(
            ViewportPixel(0, 199),
            ViewportCoordinates.mapTap(0f, 0f, 100, 200, 0, 0, 100, 200)
        )
    }

    @Test
    fun bottomRightAndroidTouchMapsToBottomRightFilamentPixel() {
        assertEquals(
            ViewportPixel(99, 0),
            ViewportCoordinates.mapTap(99.9f, 199.9f, 100, 200, 0, 0, 100, 200)
        )
    }

    @Test
    fun touchCoordinatesScaleIntoOffsetViewport() {
        assertEquals(
            ViewportPixel(60, 319),
            ViewportCoordinates.mapTap(25f, 50f, 100, 200, 10, 20, 200, 400)
        )
    }

    @Test
    fun outsideTouchesAreClampedToViewportEdge() {
        assertEquals(
            ViewportPixel(5, 39),
            ViewportCoordinates.mapTap(-10f, -4f, 100, 100, 5, 10, 5, 30)
        )
    }

    @Test
    fun invalidDimensionsAndNonFiniteCoordinatesAreRejected() {
        assertNull(ViewportCoordinates.mapTap(1f, 1f, 0, 100, 0, 0, 10, 10))
        assertNull(ViewportCoordinates.mapTap(1f, 1f, 100, 100, 0, 0, 0, 10))
        assertNull(ViewportCoordinates.mapTap(Float.NaN, 1f, 100, 100, 0, 0, 10, 10))
        assertNull(ViewportCoordinates.mapTap(1f, Float.POSITIVE_INFINITY, 100, 100, 0, 0, 10, 10))
    }
}
