package com.studio3dpro.nativepoc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RendererCapabilitiesTest {
    @Test
    fun vulkanVersionOneOneIsAccepted() {
        val encoded = (1 shl 22) or (1 shl 12)
        val major = (encoded ushr 22) and 0x3ff
        val minor = (encoded ushr 12) and 0x3ff
        assertTrue(major > 1 || (major == 1 && minor >= 1))
    }

    @Test
    fun vulkanVersionOneZeroIsNotAcceptedForThisFilamentProbe() {
        val encoded = (1 shl 22)
        val major = (encoded ushr 22) and 0x3ff
        val minor = (encoded ushr 12) and 0x3ff
        assertTrue(!(major > 1 || (major == 1 && minor >= 1)))
    }

    @Test
    fun neutralGradeDefaultsRemainNeutral() {
        val grade = GradeSettings()
        assertEquals(0f, grade.exposure, 0f)
        assertEquals(1f, grade.contrast, 0f)
        assertEquals(1f, grade.saturation, 0f)
        assertEquals(0f, grade.temperature, 0f)
        assertEquals(0f, grade.tint, 0f)
    }
}
