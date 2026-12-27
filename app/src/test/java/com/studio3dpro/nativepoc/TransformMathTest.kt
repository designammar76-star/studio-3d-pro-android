package com.studio3dpro.nativepoc

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Test

class TransformMathTest {
    @Test
    fun zeroOffsetReturnsAnIndependentCopyOfTheOriginalMatrix() {
        val original = FloatArray(16) { it.toFloat() }
        val result = TransformMath.withLocalTranslationOffset(original, TransformOffset())!!
        assertArrayEquals(original, result, 0f)
        assertNotSame(original, result)
    }

    @Test
    fun translationChangesOnlyColumnMajorPositionSlots() {
        val original = floatArrayOf(
            2f, 0f, 0f, 0f,
            0f, 3f, 0f, 0f,
            0f, 0f, 4f, 0f,
            5f, 6f, 7f, 1f
        )
        val expected = floatArrayOf(
            2f, 0f, 0f, 0f,
            0f, 3f, 0f, 0f,
            0f, 0f, 4f, 0f,
            5.5f, 4f, 9f, 1f
        )
        val result = TransformMath.withLocalTranslationOffset(
            original,
            TransformOffset(0.5f, -2f, 2f)
        )!!
        assertArrayEquals(expected, result, 0f)
        assertArrayEquals(floatArrayOf(5f, 6f, 7f), original.copyOfRange(12, 15), 0f)
    }

    @Test
    fun invalidMatrixAndNonFiniteOffsetsAreRejected() {
        assertNull(TransformMath.withLocalTranslationOffset(FloatArray(15), TransformOffset()))
        assertNull(
            TransformMath.withLocalTranslationOffset(
                FloatArray(16) { if (it == 2) Float.NaN else 0f },
                TransformOffset()
            )
        )
        assertNull(
            TransformMath.withLocalTranslationOffset(
                FloatArray(16),
                TransformOffset(Float.POSITIVE_INFINITY, 0f, 0f)
            )
        )
    }

    @Test
    fun finiteOverflowInUpdatedPositionIsRejected() {
        val matrix = FloatArray(16)
        matrix[12] = Float.MAX_VALUE
        assertNull(
            TransformMath.withLocalTranslationOffset(matrix, TransformOffset(Float.MAX_VALUE, 0f, 0f))
        )
    }

    @Test
    fun inputTranslationIsAddedToTheOriginalNotAccumulated() {
        val base = FloatArray(16)
        base[12] = 1f
        val first = TransformMath.withLocalTranslationOffset(base, TransformOffset(0.5f, 0f, 0f))!!
        val second = TransformMath.withLocalTranslationOffset(base, TransformOffset(1f, 0f, 0f))!!
        assertEquals(1.5f, first[12], 0f)
        assertEquals(2f, second[12], 0f)
        assertEquals(1f, base[12], 0f)
    }
}
