package com.studio3dpro.nativepoc

/**
 * A transient local-space translation offset from the selected entity's original
 * TransformManager matrix. This is UI/domain data; no Filament handles are stored here.
 */
data class TransformOffset(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f
)

object TransformMath {
    /**
     * Returns a new column-major 4x4 matrix with an additive local translation.
     * Rotation, scale, shear and the caller's original matrix remain untouched.
     */
    fun withLocalTranslationOffset(
        baseTransform: FloatArray,
        offset: TransformOffset
    ): FloatArray? {
        if (baseTransform.size != 16 || baseTransform.any { !it.isFinite() }) return null
        if (!offset.x.isFinite() || !offset.y.isFinite() || !offset.z.isFinite()) return null

        val result = baseTransform.copyOf()
        result[12] += offset.x
        result[13] += offset.y
        result[14] += offset.z
        if (!result[12].isFinite() || !result[13].isFinite() || !result[14].isFinite()) return null
        return result
    }
}
