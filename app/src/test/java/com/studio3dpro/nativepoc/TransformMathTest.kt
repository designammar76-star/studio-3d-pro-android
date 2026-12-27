package com.studio3dpro.nativepoc

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransformMathTest {
    @Test
    fun neutralEditReturnsIndependentCopyOfTheOriginalMatrix() {
        val original = identityMatrix()
        val result = TransformMath.apply(original, TransformEdit())!!
        assertArrayEquals(original, result, 0f)
        assertNotSame(original, result)
    }

    @Test
    fun translationChangesOnlyPositionSlots() {
        val original = scaledMatrix(2f, 3f, 4f).also {
            it[12] = 5f
            it[13] = 6f
            it[14] = 7f
        }
        val result = TransformMath.apply(
            original,
            TransformEdit(x = 0.5f, y = -2f, z = 2f)
        )!!
        assertEquals(5.5f, result[12], 0f)
        assertEquals(4f, result[13], 0f)
        assertEquals(9f, result[14], 0f)
        assertArrayEquals(original.copyOfRange(0, 12), result.copyOfRange(0, 12), 0f)
    }

    @Test
    fun scaleMultipliersPreserveOriginalAxisDirections() {
        val original = scaledMatrix(2f, 3f, 4f)
        val result = TransformMath.apply(
            original,
            TransformEdit(scaleX = 2f, scaleY = 0.5f, scaleZ = 1.5f)
        )!!
        assertArrayEquals(
            floatArrayOf(4f, 0f, 0f, 0f, 1.5f, 0f, 0f, 0f, 6f),
            floatArrayOf(result[0], result[1], result[2], result[4], result[5], result[6], result[8], result[9], result[10]),
            1e-5f
        )
    }

    @Test
    fun zRotationNinetyDegreesRotatesBasisAndPreservesScale() {
        val result = TransformMath.apply(identityMatrix(), TransformEdit(rotationZDegrees = 90f))!!
        assertArrayEquals(floatArrayOf(0f, 1f, 0f), result.copyOfRange(0, 3), 1e-5f)
        assertArrayEquals(floatArrayOf(-1f, 0f, 0f), result.copyOfRange(4, 7), 1e-5f)
        assertArrayEquals(floatArrayOf(0f, 0f, 1f), result.copyOfRange(8, 11), 1e-5f)
    }

    @Test
    fun rotationAndScaleCanBeComposedTogether() {
        val result = TransformMath.apply(
            identityMatrix(),
            TransformEdit(rotationZDegrees = 90f, scaleX = 2f, scaleY = 3f, scaleZ = 4f)
        )!!
        assertArrayEquals(floatArrayOf(0f, 2f, 0f), result.copyOfRange(0, 3), 1e-5f)
        assertArrayEquals(floatArrayOf(-3f, 0f, 0f), result.copyOfRange(4, 7), 1e-5f)
        assertArrayEquals(floatArrayOf(0f, 0f, 4f), result.copyOfRange(8, 11), 1e-5f)
    }

    @Test
    fun nonUniformOriginalScaleAndTranslationRemainWhenNeutral() {
        val original = scaledMatrix(2f, 3f, 4f).also {
            it[12] = 10f
            it[13] = -2f
            it[14] = 1.5f
        }
        val result = TransformMath.apply(original, TransformEdit())!!
        assertArrayEquals(original, result, 0f)
    }

    @Test
    fun unsupportedShearReflectionAndSingularMatricesAreRejected() {
        val shear = identityMatrix().also { it[4] = 0.3f }
        val reflection = identityMatrix().also { it[0] = -1f }
        val singular = identityMatrix().also { it[0] = 0f }
        assertNull(TransformMath.apply(shear, TransformEdit(rotationXDegrees = 10f)))
        assertNull(TransformMath.apply(reflection, TransformEdit(scaleX = 2f)))
        assertNull(TransformMath.apply(singular, TransformEdit()))
        assertTrue(!TransformMath.canEdit(shear))
        assertTrue(!TransformMath.canEdit(reflection))
        assertTrue(!TransformMath.canEdit(singular))
    }

    @Test
    fun malformedAndNonFiniteValuesAreRejected() {
        assertNull(TransformMath.apply(FloatArray(15), TransformEdit()))
        assertNull(TransformMath.apply(FloatArray(16) { if (it == 0) Float.NaN else 0f }, TransformEdit()))
        assertNull(TransformMath.apply(identityMatrix(), TransformEdit(rotationYDegrees = Float.NaN)))
        assertNull(TransformMath.apply(identityMatrix(), TransformEdit(scaleX = Float.POSITIVE_INFINITY)))
        assertNull(TransformMath.apply(identityMatrix(), TransformEdit(scaleZ = 0f)))
    }

    @Test
    fun finiteOverflowInUpdatedPositionIsRejected() {
        val matrix = identityMatrix().also { it[12] = Float.MAX_VALUE }
        assertNull(TransformMath.apply(matrix, TransformEdit(x = Float.MAX_VALUE)))
    }

    @Test
    fun editsAreAlwaysAppliedRelativeToOriginalMatrixNotAccumulated() {
        val base = identityMatrix().also { it[12] = 1f }
        val first = TransformMath.apply(base, TransformEdit(x = 0.5f))!!
        val second = TransformMath.apply(base, TransformEdit(x = 1f))!!
        assertEquals(1.5f, first[12], 0f)
        assertEquals(2f, second[12], 0f)
        assertEquals(1f, base[12], 0f)
    }

    private fun identityMatrix() = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f,
        0f, 0f, 1f, 0f,
        0f, 0f, 0f, 1f
    )

    private fun scaledMatrix(x: Float, y: Float, z: Float) = floatArrayOf(
        x, 0f, 0f, 0f,
        0f, y, 0f, 0f,
        0f, 0f, z, 0f,
        0f, 0f, 0f, 1f
    )
}
