package tech.honghu.image_collage.collage

enum class AdjustKind(
    val label: String,
    val min: Int,
    val max: Int,
) {
    BRIGHTNESS("亮度", -150, 150),
    CONTRAST("对比度", -100, 100),
    SATURATION("饱和度", -100, 100),
    HUE("色彩", -180, 180),
}

data class PhotoAdjust(
    val brightness: Int = 0,
    val contrast: Int = 0,
    val saturation: Int = 0,
    val hue: Int = 0,
) {
    val isIdentity: Boolean
        get() = brightness == 0 && contrast == 0 && saturation == 0 && hue == 0

    fun valueOf(kind: AdjustKind): Int = when (kind) {
        AdjustKind.BRIGHTNESS -> brightness
        AdjustKind.CONTRAST -> contrast
        AdjustKind.SATURATION -> saturation
        AdjustKind.HUE -> hue
    }

    fun withValue(kind: AdjustKind, value: Int): PhotoAdjust {
        val clamped = value.coerceIn(kind.min, kind.max)
        return when (kind) {
            AdjustKind.BRIGHTNESS -> copy(brightness = clamped)
            AdjustKind.CONTRAST -> copy(contrast = clamped)
            AdjustKind.SATURATION -> copy(saturation = clamped)
            AdjustKind.HUE -> copy(hue = clamped)
        }
    }

    val brightnessGpu: Float
        get() = brightness / 150f

    val contrastGpu: Float
        get() = if (contrast > 0) {
            1f + 3f * contrast / 100f
        } else {
            1f + contrast / 100f
        }

    val saturationGpu: Float
        get() = 1f + saturation / 100f

    val hueDegrees: Float
        get() = hue.toFloat()

    companion object {
        val NONE = PhotoAdjust()
    }
}
