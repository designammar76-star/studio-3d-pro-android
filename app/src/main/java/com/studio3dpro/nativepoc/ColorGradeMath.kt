package com.studio3dpro.nativepoc

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Renderer-independent color-grade values shared by the Compose controls and Filament adapter.
 * Brightness is an additive CDL offset; exposure remains an EV-stop adjustment.
 */
data class GradeSettings(
    val exposure: Float = 0f,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val hueRotationDegrees: Float = 0f,
    val sepia: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f
)

enum class ColorGradePreset(val title: String, val settings: GradeSettings) {
    NATURAL("طبيعي", GradeSettings()),
    CINEMA(
        "سينمائي",
        GradeSettings(
            exposure = 0.07f,
            brightness = -0.025f,
            contrast = 1.18f,
            saturation = 0.90f,
            hueRotationDegrees = -6f,
            sepia = 0.14f,
            temperature = 0.18f,
            tint = 0.04f
        )
    ),
    VIVID(
        "حيوي",
        GradeSettings(
            exposure = 0.14f,
            brightness = 0.02f,
            contrast = 1.14f,
            saturation = 1.42f,
            temperature = 0.02f
        )
    ),
    MONO(
        "أحادي",
        GradeSettings(
            exposure = 0.03f,
            brightness = 0.01f,
            contrast = 1.25f,
            saturation = 0f,
            sepia = 0.04f
        )
    )
}

/**
 * Produces a 3x3 RGB channel-mixer matrix for Filament's linear-space grading pipeline.
 *
 * Hue rotation is a Rodrigues rotation around the neutral RGB axis, preserving neutral grays.
 * Sepia is blended with identity, then composed after hue rotation. All output coefficients
 * remain inside Filament's documented [-2, +2] channel-mixer range.
 */
object ColorGradeMath {
    private const val MIN_CHANNEL_COEFFICIENT = -2f
    private const val MAX_CHANNEL_COEFFICIENT = 2f
    private const val MAX_BRIGHTNESS_OFFSET = 0.15f

    private val identity = floatArrayOf(
        1f, 0f, 0f,
        0f, 1f, 0f,
        0f, 0f, 1f
    )

    private val sepiaMatrix = floatArrayOf(
        0.393f, 0.769f, 0.189f,
        0.349f, 0.686f, 0.168f,
        0.272f, 0.534f, 0.131f
    )

    fun channelMixer(hueRotationDegrees: Float, sepia: Float): FloatArray {
        val hue = hueRotationMatrix(hueRotationDegrees)
        val sepiaAmount = if (sepia.isFinite()) sepia.coerceIn(0f, 1f) else 0f
        val sepiaBlend = FloatArray(9) { index ->
            identity[index] * (1f - sepiaAmount) + sepiaMatrix[index] * sepiaAmount
        }
        return multiply3x3(sepiaBlend, hue).map {
            it.coerceIn(MIN_CHANNEL_COEFFICIENT, MAX_CHANNEL_COEFFICIENT)
        }.toFloatArray()
    }

    fun brightnessOffset(brightness: Float): Float {
        if (!brightness.isFinite()) return 0f
        return brightness.coerceIn(-MAX_BRIGHTNESS_OFFSET, MAX_BRIGHTNESS_OFFSET)
    }

    private fun hueRotationMatrix(degrees: Float): FloatArray {
        val safeDegrees = if (degrees.isFinite()) degrees % 360f else 0f
        val radians = Math.toRadians(safeDegrees.toDouble())
        val cosine = cos(radians).toFloat()
        val sine = sin(radians).toFloat()
        val diagonal = (1f + 2f * cosine) / 3f
        val offDiagonal = (1f - cosine) / 3f
        val skew = sine / sqrt(3f)

        return floatArrayOf(
            diagonal, offDiagonal - skew, offDiagonal + skew,
            offDiagonal + skew, diagonal, offDiagonal - skew,
            offDiagonal - skew, offDiagonal + skew, diagonal
        )
    }

    private fun multiply3x3(left: FloatArray, right: FloatArray): FloatArray {
        require(left.size == 9 && right.size == 9) { "3x3 matrices must contain nine values" }
        return FloatArray(9) { index ->
            val row = index / 3
            val column = index % 3
            left[row * 3] * right[column] +
                left[row * 3 + 1] * right[3 + column] +
                left[row * 3 + 2] * right[6 + column]
        }
    }
}
