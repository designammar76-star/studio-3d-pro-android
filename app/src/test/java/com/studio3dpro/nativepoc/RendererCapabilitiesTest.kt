package com.studio3dpro.nativepoc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RendererCapabilitiesTest {
    @Test
    fun vulkanVersionOneOneIsAccepted() {
        assertTrue(RendererCapabilities.supportsVulkan11(encodeVulkanVersion(1, 1, 0)))
    }

    @Test
    fun vulkanVersionOneZeroIsRejected() {
        assertFalse(RendererCapabilities.supportsVulkan11(encodeVulkanVersion(1, 0, 0)))
    }

    @Test
    fun vulkanVersionOneThreeIsAccepted() {
        assertTrue(RendererCapabilities.supportsVulkan11(encodeVulkanVersion(1, 3, 0)))
    }

    @Test
    fun missingVulkanFeatureIsRejected() {
        assertFalse(RendererCapabilities.supportsVulkan11(0))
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

    private fun encodeVulkanVersion(major: Int, minor: Int, patch: Int): Int {
        return (major shl 22) or (minor shl 12) or patch
    }
}
