package com.studio3dpro.nativepoc

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Transient edit values relative to the selected entity's original local transform.
 * Scale values are multipliers, so 1.0 preserves imported size.
 */
data class TransformEdit(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val rotationXDegrees: Float = 0f,
    val rotationYDegrees: Float = 0f,
    val rotationZDegrees: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val scaleZ: Float = 1f
)

object TransformMath {
    private const val MIN_AXIS_LENGTH = 1e-6f
    private const val ORTHOGONAL_TOLERANCE = 0.02f
    private const val MIN_SCALE_MULTIPLIER = 0.01f
    private const val MAX_SCALE_MULTIPLIER = 10f

    fun canEdit(baseTransform: FloatArray): Boolean = decompose(baseTransform) != null

    /**
     * Applies relative translation, local Euler rotation (Z * Y * X), and axis
     * scale multipliers to a column-major 4x4 TRS matrix.
     *
     * Sheared, singular, reflected, malformed or non-finite transforms are rejected
     * rather than being silently decomposed into a visually incorrect pose.
     */
    fun apply(baseTransform: FloatArray, edit: TransformEdit): FloatArray? {
        if (!isFinite(edit)) return null
        val decomposition = decompose(baseTransform) ?: return null

        if (edit == TransformEdit()) return baseTransform.copyOf()

        val deltaRotation = eulerRotation(
            edit.rotationXDegrees,
            edit.rotationYDegrees,
            edit.rotationZDegrees
        )
        val combinedRotation = multiply3x3(decomposition.rotation, deltaRotation)
        val multipliers = floatArrayOf(edit.scaleX, edit.scaleY, edit.scaleZ)
        val result = baseTransform.copyOf()

        for (column in 0..2) {
            val scale = decomposition.scale[column] * multipliers[column]
            if (!scale.isFinite() || scale < MIN_AXIS_LENGTH) return null
            for (row in 0..2) {
                result[column * 4 + row] = combinedRotation[column * 3 + row] * scale
                if (!result[column * 4 + row].isFinite()) return null
            }
        }

        result[12] = baseTransform[12] + edit.x
        result[13] = baseTransform[13] + edit.y
        result[14] = baseTransform[14] + edit.z
        if (!result[12].isFinite() || !result[13].isFinite() || !result[14].isFinite()) return null
        return result
    }

    private fun decompose(matrix: FloatArray): DecomposedTrs? {
        if (matrix.size != 16 || matrix.any { !it.isFinite() }) return null

        val columns = Array(3) { column ->
            val offset = column * 4
            floatArrayOf(matrix[offset], matrix[offset + 1], matrix[offset + 2])
        }
        val scales = FloatArray(3) { index -> length(columns[index]) }
        if (scales.any { !it.isFinite() || it < MIN_AXIS_LENGTH }) return null

        val axes = Array(3) { index -> normalize(columns[index], scales[index]) }
        if (abs(dot(axes[0], axes[1])) > ORTHOGONAL_TOLERANCE) return null
        if (abs(dot(axes[0], axes[2])) > ORTHOGONAL_TOLERANCE) return null
        if (abs(dot(axes[1], axes[2])) > ORTHOGONAL_TOLERANCE) return null

        val handedness = dot(cross(axes[0], axes[1]), axes[2])
        if (!handedness.isFinite() || handedness < 0.98f) return null

        // Re-orthogonalize slight floating point drift before applying rotations.
        val xAxis = normalize(axes[0], 1f)
        val projectedY = subtract(axes[1], multiply(xAxis, dot(axes[1], xAxis)))
        val yAxis = normalize(projectedY, length(projectedY))
        val zAxis = normalize(cross(xAxis, yAxis), 1f)

        val rotation = floatArrayOf(
            xAxis[0], xAxis[1], xAxis[2],
            yAxis[0], yAxis[1], yAxis[2],
            zAxis[0], zAxis[1], zAxis[2]
        )
        return DecomposedTrs(rotation, scales)
    }

    private fun isFinite(edit: TransformEdit): Boolean =
        listOf(
            edit.x, edit.y, edit.z,
            edit.rotationXDegrees, edit.rotationYDegrees, edit.rotationZDegrees,
            edit.scaleX, edit.scaleY, edit.scaleZ
        ).all { it.isFinite() } &&
            edit.scaleX in MIN_SCALE_MULTIPLIER..MAX_SCALE_MULTIPLIER &&
            edit.scaleY in MIN_SCALE_MULTIPLIER..MAX_SCALE_MULTIPLIER &&
            edit.scaleZ in MIN_SCALE_MULTIPLIER..MAX_SCALE_MULTIPLIER

    private fun eulerRotation(xDegrees: Float, yDegrees: Float, zDegrees: Float): FloatArray {
        val x = Math.toRadians(xDegrees.toDouble())
        val y = Math.toRadians(yDegrees.toDouble())
        val z = Math.toRadians(zDegrees.toDouble())
        val cx = cos(x).toFloat()
        val sx = sin(x).toFloat()
        val cy = cos(y).toFloat()
        val sy = sin(y).toFloat()
        val cz = cos(z).toFloat()
        val sz = sin(z).toFloat()

        val rx = floatArrayOf(
            1f, 0f, 0f,
            0f, cx, sx,
            0f, -sx, cx
        )
        val ry = floatArrayOf(
            cy, 0f, -sy,
            0f, 1f, 0f,
            sy, 0f, cy
        )
        val rz = floatArrayOf(
            cz, sz, 0f,
            -sz, cz, 0f,
            0f, 0f, 1f
        )
        return multiply3x3(multiply3x3(rz, ry), rx)
    }

    private fun multiply3x3(left: FloatArray, right: FloatArray): FloatArray =
        FloatArray(9) { index ->
            val row = index % 3
            val column = index / 3
            left[row] * right[column * 3] +
                left[3 + row] * right[column * 3 + 1] +
                left[6 + row] * right[column * 3 + 2]
        }

    private fun length(vector: FloatArray): Float =
        sqrt(vector.sumOf { it.toDouble() * it.toDouble() }.toFloat())

    private fun normalize(vector: FloatArray, magnitude: Float): FloatArray =
        FloatArray(3) { vector[it] / magnitude }

    private fun dot(a: FloatArray, b: FloatArray): Float =
        a[0] * b[0] + a[1] * b[1] + a[2] * b[2]

    private fun cross(a: FloatArray, b: FloatArray): FloatArray = floatArrayOf(
        a[1] * b[2] - a[2] * b[1],
        a[2] * b[0] - a[0] * b[2],
        a[0] * b[1] - a[1] * b[0]
    )

    private fun multiply(vector: FloatArray, value: Float): FloatArray =
        FloatArray(3) { vector[it] * value }

    private fun subtract(a: FloatArray, b: FloatArray): FloatArray =
        FloatArray(3) { a[it] - b[it] }

    private data class DecomposedTrs(
        val rotation: FloatArray,
        val scale: FloatArray
    )
}
