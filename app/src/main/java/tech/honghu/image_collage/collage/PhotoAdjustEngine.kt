package tech.honghu.image_collage.collage

import android.graphics.Bitmap
import android.graphics.Canvas
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object PhotoAdjustEngine {
    fun apply(source: Bitmap, adjust: PhotoAdjust, maxSide: Int = Int.MAX_VALUE): Bitmap {
        val input = scaleIfNeeded(source, maxSide)
        val output = toMutableArgb(input)
        if (input !== source && input !== output) input.recycle()
        if (adjust.isIdentity) return output

        val width = output.width
        val height = output.height
        val pixels = IntArray(width * height)
        output.getPixels(pixels, 0, width, 0, 0, width, height)

        val brightness = adjust.brightnessGpu
        val contrast = adjust.contrastGpu
        val saturation = adjust.saturationGpu
        val hueRadians = Math.toRadians(adjust.hueDegrees.toDouble()).toFloat()
        val applyHue = adjust.hue != 0

        for (index in pixels.indices) {
            val color = pixels[index]
            val alpha = color ushr 24
            var red = ((color shr 16) and 0xFF) / 255f
            var green = ((color shr 8) and 0xFF) / 255f
            var blue = (color and 0xFF) / 255f

            red += brightness
            green += brightness
            blue += brightness

            red = (red - 0.5f) * contrast + 0.5f
            green = (green - 0.5f) * contrast + 0.5f
            blue = (blue - 0.5f) * contrast + 0.5f

            val luminance = 0.2125f * red + 0.7154f * green + 0.0721f * blue
            red = luminance + (red - luminance) * saturation
            green = luminance + (green - luminance) * saturation
            blue = luminance + (blue - luminance) * saturation

            if (applyHue) {
                val y = 0.299f * red + 0.587f * green + 0.114f * blue
                var i = 0.595716f * red - 0.274453f * green - 0.321263f * blue
                var q = 0.211456f * red - 0.522591f * green + 0.31135f * blue
                val chroma = sqrt(i * i + q * q)
                val hue = atan2(q, i) - hueRadians
                i = chroma * cos(hue)
                q = chroma * sin(hue)
                red = y + 0.9563f * i + 0.6210f * q
                green = y - 0.2721f * i - 0.6474f * q
                blue = y - 1.1070f * i + 1.7046f * q
            }

            pixels[index] = (alpha shl 24) or
                (channel(red) shl 16) or
                (channel(green) shl 8) or
                channel(blue)
        }
        output.setPixels(pixels, 0, width, 0, 0, width, height)
        return output
    }

    private fun channel(value: Float): Int = (value * 255f).roundToInt().coerceIn(0, 255)

    private fun toMutableArgb(source: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        Canvas(output).drawBitmap(source, 0f, 0f, null)
        return output
    }

    private fun scaleIfNeeded(source: Bitmap, maxSide: Int): Bitmap {
        val longest = max(source.width, source.height)
        if (longest <= maxSide) return source
        val scale = maxSide.toFloat() / longest
        val width = (source.width * scale).roundToInt().coerceAtLeast(1)
        val height = (source.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, width, height, true)
    }
}
