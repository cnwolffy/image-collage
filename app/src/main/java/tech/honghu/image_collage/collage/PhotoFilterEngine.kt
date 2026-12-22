package tech.honghu.image_collage.collage

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object PhotoFilterEngine {
    fun apply(source: Bitmap, filter: PhotoFilter, maxSide: Int = Int.MAX_VALUE): Bitmap {
        val input = scaleIfNeeded(source, maxSide)
        if (filter == PhotoFilter.NONE) {
            return if (input === source) {
                source.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                input.copy(Bitmap.Config.ARGB_8888, false).also {
                    if (input !== source) input.recycle()
                }
            }
        }

        val spec = specFor(filter)
        var current = toArgb(input)
        if (input !== source && input !== current) input.recycle()

        if (spec.sketch) {
            val sketched = sketch(current)
            if (sketched !== current) current.recycle()
            return sketched
        }

        current = applyColorAdjustments(current, spec)
        current = applyCurve(current, spec.curve)
        current = applyOverlay(current, spec)
        current = applyLuminosity(current, spec.luminosity)
        if (spec.vignette > 0f) current = applyVignette(current, spec.vignette)
        if (spec.threshold) current = applyThreshold(current)
        return current
    }

    fun thumbnail(source: Bitmap, filter: PhotoFilter, size: Int = 96): Bitmap {
        val longest = max(source.width, source.height).coerceAtLeast(1)
        val scale = size.toFloat() / longest
        val width = (source.width * scale).roundToInt().coerceAtLeast(1)
        val height = (source.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(source, width, height, true)
        val filtered = apply(scaled, filter)
        if (filtered !== scaled && scaled !== source && !scaled.isRecycled) {
            scaled.recycle()
        }
        return filtered
    }

    private fun specFor(filter: PhotoFilter): FilterSpec = when (filter) {
        PhotoFilter.NONE -> FilterSpec()
        PhotoFilter.A1 -> FilterSpec(
            curve = ToneCurve.warmRed,
            overlayColor = 0x66FF4A3A,
            overlayMode = OverlayMode.SCREEN,
            overlayAlpha = 0.28f,
        )
        PhotoFilter.A2 -> FilterSpec(
            saturation = 1.15f,
            hue = -8f,
            curve = ToneCurve.coolBlue,
            overlayColor = 0x663A78FF,
            overlayMode = OverlayMode.SCREEN,
            overlayAlpha = 0.22f,
            vignette = 0.22f,
        )
        PhotoFilter.A3 -> FilterSpec(
            curve = ToneCurve.instant,
            contrast = 1.08f,
            vignette = 0.42f,
        )
        PhotoFilter.A4 -> FilterSpec(
            saturation = 1.4f,
            contrast = 1.06f,
            curve = ToneCurve.punch,
            vignette = 0.22f,
        )
        PhotoFilter.A5 -> FilterSpec(
            saturation = 0.62f,
            curve = ToneCurve.romance,
            overlayColor = 0x55FFB0C8.toInt(),
            overlayMode = OverlayMode.MIX,
            overlayAlpha = 0.16f,
            vignette = 0.22f,
        )
        PhotoFilter.A6 -> FilterSpec(
            saturation = 0f,
            curve = ToneCurve.softBw,
        )
        PhotoFilter.A7 -> FilterSpec(
            saturation = 1.12f,
            curve = ToneCurve.diana,
            overlayColor = 0x44FFD27A,
            overlayMode = OverlayMode.SCREEN,
            overlayAlpha = 0.18f,
            vignette = 0.42f,
        )
        PhotoFilter.A8 -> FilterSpec(sketch = true)
        PhotoFilter.A9 -> FilterSpec(
            saturation = 0.82f,
            curve = ToneCurve.damp,
            vignette = 0.22f,
        )
        PhotoFilter.A10 -> FilterSpec(
            saturation = 0.8f,
            curve = ToneCurve.stannum,
            vignette = 0.22f,
        )
        PhotoFilter.A11 -> FilterSpec(
            saturation = 0.9f,
            curve = ToneCurve.vintage,
            overlayColor = 0x44C9A36A,
            overlayMode = OverlayMode.OVERLAY,
            overlayAlpha = 0.2f,
            vignette = 0.42f,
        )
        PhotoFilter.A12 -> FilterSpec(
            saturation = 1.18f,
            brightness = 8f,
            curve = ToneCurve.sunshine,
            vignette = 0.22f,
        )
        PhotoFilter.A13 -> FilterSpec(
            saturation = 1.12f,
            luminosity = 0.08f,
            curve = ToneCurve.warmYellow,
            overlayColor = 0x66FFD24A,
            overlayMode = OverlayMode.SCREEN,
            overlayAlpha = 0.26f,
        )
        PhotoFilter.A14 -> FilterSpec(
            curve = ToneCurve.purpleThick,
            overlayColor = 0x887A3CFF.toInt(),
            overlayMode = OverlayMode.OVERLAY,
            overlayAlpha = 0.34f,
        )
        PhotoFilter.A15 -> FilterSpec(
            saturation = 0f,
            curve = ToneCurve.bw,
            vignette = 0.22f,
        )
        PhotoFilter.A16 -> FilterSpec(
            saturation = 0.15f,
            curve = ToneCurve.oldPhoto,
            overlayColor = 0x55C2A06A,
            overlayMode = OverlayMode.MIX,
            overlayAlpha = 0.22f,
            vignette = 0.22f,
        )
        PhotoFilter.A17 -> FilterSpec(
            saturation = 0f,
            curve = ToneCurve.monoBw,
            vignette = 0.22f,
            threshold = true,
        )
        PhotoFilter.A18 -> FilterSpec(
            saturation = 0f,
            curve = ToneCurve.vintageBw,
            overlayColor = 0x55B08958,
            overlayMode = OverlayMode.SCREEN,
            overlayAlpha = 0.2f,
        )
        PhotoFilter.A19 -> FilterSpec(
            saturation = 1.1f,
            luminosity = 0.06f,
            curve = ToneCurve.purpleMid,
            overlayColor = 0x667B4DFF,
            overlayMode = OverlayMode.SCREEN,
            overlayAlpha = 0.24f,
        )
        PhotoFilter.A20 -> FilterSpec(
            saturation = 0.5f,
            curve = ToneCurve.london,
            vignette = 0.22f,
        )
        PhotoFilter.A21 -> FilterSpec(
            saturation = 0f,
            luminosity = -0.08f,
            contrast = 1.28f,
            curve = ToneCurve.thickBw,
        )
        PhotoFilter.A22 -> FilterSpec(
            saturation = 1.08f,
            luminosity = 0.06f,
            curve = ToneCurve.pinkMid,
            overlayColor = 0x66FF7AA8,
            overlayMode = OverlayMode.OVERLAY,
            overlayAlpha = 0.22f,
        )
        PhotoFilter.A23 -> FilterSpec(
            saturation = 0f,
            luminosity = 0.04f,
            curve = ToneCurve.middleBw,
        )
        PhotoFilter.A24 -> FilterSpec(
            saturation = 1.12f,
            hue = -10f,
            curve = ToneCurve.blueMid,
            overlayColor = 0x6648C8FF,
            overlayMode = OverlayMode.OVERLAY,
            overlayAlpha = 0.22f,
        )
        PhotoFilter.A25 -> FilterSpec(
            saturation = 0f,
            curve = ToneCurve.softBw,
            overlayColor = 0x88FF6A9A.toInt(),
            overlayMode = OverlayMode.MIX,
            overlayAlpha = 0.42f,
            vignette = 0.22f,
        )
        PhotoFilter.A26 -> FilterSpec(
            saturation = 1.08f,
            hue = 12f,
            luminosity = 0.05f,
            curve = ToneCurve.purpleThin,
        )
        PhotoFilter.A27 -> FilterSpec(
            saturation = 0.5f,
            curve = ToneCurve.moment,
            vignette = 0.42f,
        )
        PhotoFilter.A28 -> FilterSpec(
            curve = ToneCurve.greenMid,
            overlayColor = 0x663DCC6A,
            overlayMode = OverlayMode.SCREEN,
            overlayAlpha = 0.24f,
        )
        PhotoFilter.A29 -> FilterSpec(
            saturation = 0.35f,
            curve = ToneCurve.silence,
            vignette = 0.42f,
        )
        PhotoFilter.A30 -> FilterSpec(
            saturation = 1.05f,
            hue = 18f,
            curve = ToneCurve.violet,
            vignette = 0.22f,
        )
        PhotoFilter.A31 -> FilterSpec(
            saturation = 0.25f,
            curve = ToneCurve.inkBlue,
            overlayColor = 0x553A5C88,
            overlayMode = OverlayMode.MIX,
            overlayAlpha = 0.18f,
            vignette = 0.22f,
        )
        PhotoFilter.A32 -> FilterSpec(
            saturation = 0.92f,
            curve = ToneCurve.forest,
            overlayColor = 0x443E7A4A,
            overlayMode = OverlayMode.OVERLAY,
            overlayAlpha = 0.16f,
            vignette = 0.22f,
        )
    }

    private fun applyColorAdjustments(source: Bitmap, spec: FilterSpec): Bitmap {
        if (spec.saturation == 1f && spec.hue == 0f && spec.brightness == 0f && spec.contrast == 1f) {
            return source
        }
        val matrix = ColorMatrix()
        matrix.setSaturation(spec.saturation)
        if (spec.hue != 0f) {
            val hue = ColorMatrix().apply { setRotate(0, spec.hue) }
            hue.postConcat(ColorMatrix().apply { setRotate(1, spec.hue) })
            hue.postConcat(ColorMatrix().apply { setRotate(2, spec.hue) })
            matrix.postConcat(hue)
        }
        if (spec.contrast != 1f || spec.brightness != 0f) {
            val translate = (1f - spec.contrast) * 128f + spec.brightness
            val adjust = ColorMatrix(
                floatArrayOf(
                    spec.contrast, 0f, 0f, 0f, translate,
                    0f, spec.contrast, 0f, 0f, translate,
                    0f, 0f, spec.contrast, 0f, translate,
                    0f, 0f, 0f, 1f, 0f,
                ),
            )
            matrix.postConcat(adjust)
        }
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        if (output !== source) source.recycle()
        return output
    }

    private fun applyCurve(source: Bitmap, curve: ToneCurve?): Bitmap {
        if (curve == null) return source
        return mapPixels(source) { _, _, color ->
            val a = color ushr 24
            val r = curve.red[(color shr 16) and 0xFF]
            val g = curve.green[(color shr 8) and 0xFF]
            val b = curve.blue[color and 0xFF]
            (a shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    private fun applyOverlay(source: Bitmap, spec: FilterSpec): Bitmap {
        if (spec.overlayMode == OverlayMode.NONE || spec.overlayAlpha <= 0f) return source
        val or = (spec.overlayColor shr 16) and 0xFF
        val og = (spec.overlayColor shr 8) and 0xFF
        val ob = spec.overlayColor and 0xFF
        val alpha = spec.overlayAlpha.coerceIn(0f, 1f)
        return mapPixels(source) { x, y, color ->
            val a = color ushr 24
            var r = (color shr 16) and 0xFF
            var g = (color shr 8) and 0xFF
            var b = color and 0xFF
            val texture = overlayTexture(x, y, source.width, source.height)
            val tr = (or * texture).roundToInt().coerceIn(0, 255)
            val tg = (og * texture).roundToInt().coerceIn(0, 255)
            val tb = (ob * texture).roundToInt().coerceIn(0, 255)
            r = blendChannel(r, tr, spec.overlayMode, alpha)
            g = blendChannel(g, tg, spec.overlayMode, alpha)
            b = blendChannel(b, tb, spec.overlayMode, alpha)
            (a shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    private fun applyLuminosity(source: Bitmap, amount: Float): Bitmap {
        if (amount == 0f) return source
        return mapPixels(source) { _, _, color ->
            val a = color ushr 24
            var r = (color shr 16) and 0xFF
            var g = (color shr 8) and 0xFF
            var b = color and 0xFF
            if (amount > 0f) {
                r = (r + (255 - r) * amount).roundToInt()
                g = (g + (255 - g) * amount).roundToInt()
                b = (b + (255 - b) * amount).roundToInt()
            } else {
                val scale = 1f + amount
                r = (r * scale).roundToInt()
                g = (g * scale).roundToInt()
                b = (b * scale).roundToInt()
            }
            (a shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)
        }
    }

    private fun applyVignette(source: Bitmap, strength: Float): Bitmap {
        val cx = (source.width - 1) / 2f
        val cy = (source.height - 1) / 2f
        val maxDist = hypot(cx, cy).coerceAtLeast(1f)
        return mapPixels(source) { x, y, color ->
            val a = color ushr 24
            val dist = hypot(x - cx, y - cy) / maxDist
            val factor = (1f - strength * dist * dist).coerceIn(0.18f, 1f)
            val r = (((color shr 16) and 0xFF) * factor).roundToInt()
            val g = (((color shr 8) and 0xFF) * factor).roundToInt()
            val b = ((color and 0xFF) * factor).roundToInt()
            (a shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    private fun applyThreshold(source: Bitmap): Bitmap {
        return mapPixels(source) { _, _, color ->
            val a = color ushr 24
            val y = luminance((color shr 16) and 0xFF, (color shr 8) and 0xFF, color and 0xFF)
            val v = if (y >= 128) 255 else 0
            (a shl 24) or (v shl 16) or (v shl 8) or v
        }
    }

    private fun sketch(source: Bitmap): Bitmap {
        val width = source.width
        val height = source.height
        val pixels = IntArray(width * height)
        source.getPixels(pixels, 0, width, 0, 0, width, height)
        val gray = IntArray(pixels.size)
        val inverted = IntArray(pixels.size)
        for (i in pixels.indices) {
            val color = pixels[i]
            val y = luminance((color shr 16) and 0xFF, (color shr 8) and 0xFF, color and 0xFF)
            gray[i] = y
            inverted[i] = 255 - y
        }
        val radius = max(2, min(width, height) / 90)
        val blurred = boxBlur(inverted, width, height, radius)
        val output = IntArray(pixels.size)
        for (i in pixels.indices) {
            val dodge = colorDodge(gray[i], blurred[i])
            val a = pixels[i] ushr 24
            output[i] = (a shl 24) or (dodge shl 16) or (dodge shl 8) or dodge
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(output, 0, width, 0, 0, width, height)
        return bitmap
    }

    private fun mapPixels(source: Bitmap, transform: (Int, Int, Int) -> Int): Bitmap {
        val width = source.width
        val height = source.height
        val pixels = IntArray(width * height)
        source.getPixels(pixels, 0, width, 0, 0, width, height)
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                pixels[row + x] = transform(x, y, pixels[row + x])
            }
        }
        val output = if (source.isMutable) source else Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        output.setPixels(pixels, 0, width, 0, 0, width, height)
        if (output !== source) source.recycle()
        return output
    }

    private fun blendChannel(base: Int, blend: Int, mode: OverlayMode, alpha: Float): Int {
        val mixed = when (mode) {
            OverlayMode.NONE -> base
            OverlayMode.MIX -> (base + (blend - base) * alpha).roundToInt()
            OverlayMode.SCREEN -> {
                val screened = 255 - ((255 - base) * (255 - blend) / 255f).roundToInt()
                (base + (screened - base) * alpha).roundToInt()
            }
            OverlayMode.OVERLAY -> {
                val over = if (base < 128) {
                    (2f * base * blend / 255f).roundToInt()
                } else {
                    (255 - 2f * (255 - base) * (255 - blend) / 255f).roundToInt()
                }
                (base + (over - base) * alpha).roundToInt()
            }
        }
        return mixed.coerceIn(0, 255)
    }

    private fun overlayTexture(x: Int, y: Int, width: Int, height: Int): Float {
        val nx = x / width.toFloat()
        val ny = y / height.toFloat()
        return (0.82f + 0.18f * ((nx * 7f + ny * 5f) % 1f)).coerceIn(0.7f, 1f)
    }

    private fun boxBlur(source: IntArray, width: Int, height: Int, radius: Int): IntArray {
        val temp = IntArray(source.size)
        val output = IntArray(source.size)
        val window = radius * 2 + 1
        for (y in 0 until height) {
            var sum = 0
            for (x in -radius..radius) {
                sum += source[y * width + x.coerceIn(0, width - 1)]
            }
            for (x in 0 until width) {
                temp[y * width + x] = sum / window
                val remove = source[y * width + (x - radius).coerceIn(0, width - 1)]
                val add = source[y * width + (x + radius + 1).coerceIn(0, width - 1)]
                sum += add - remove
            }
        }
        for (x in 0 until width) {
            var sum = 0
            for (y in -radius..radius) {
                sum += temp[y.coerceIn(0, height - 1) * width + x]
            }
            for (y in 0 until height) {
                output[y * width + x] = sum / window
                val remove = temp[(y - radius).coerceIn(0, height - 1) * width + x]
                val add = temp[(y + radius + 1).coerceIn(0, height - 1) * width + x]
                sum += add - remove
            }
        }
        return output
    }

    private fun colorDodge(base: Int, blend: Int): Int {
        if (blend >= 255) return 255
        return min(255, (base * 255) / (255 - blend))
    }

    private fun luminance(r: Int, g: Int, b: Int): Int =
        ((r * 299) + (g * 587) + (b * 114)) / 1000

    private fun toArgb(source: Bitmap): Bitmap {
        return source.copy(Bitmap.Config.ARGB_8888, true)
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

private enum class OverlayMode { NONE, MIX, SCREEN, OVERLAY }

private data class FilterSpec(
    val saturation: Float = 1f,
    val hue: Float = 0f,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val luminosity: Float = 0f,
    val curve: ToneCurve? = null,
    val overlayColor: Int = 0,
    val overlayMode: OverlayMode = OverlayMode.NONE,
    val overlayAlpha: Float = 0f,
    val vignette: Float = 0f,
    val sketch: Boolean = false,
    val threshold: Boolean = false,
)

private class ToneCurve(
    val red: IntArray,
    val green: IntArray,
    val blue: IntArray,
) {
    companion object {
        val warmRed = rgb(
            r = pts(0 to 8, 64 to 78, 128 to 150, 192 to 214, 255 to 255),
            g = pts(0 to 0, 64 to 60, 128 to 126, 192 to 190, 255 to 246),
            b = pts(0 to 0, 64 to 52, 128 to 112, 192 to 176, 255 to 232),
        )
        val coolBlue = rgb(
            r = pts(0 to 0, 64 to 54, 128 to 116, 192 to 180, 255 to 236),
            g = pts(0 to 4, 64 to 64, 128 to 130, 192 to 196, 255 to 248),
            b = pts(0 to 12, 64 to 80, 128 to 150, 192 to 214, 255 to 255),
        )
        val instant = rgb(
            r = pts(0 to 18, 64 to 78, 128 to 146, 192 to 214, 255 to 250),
            g = pts(0 to 10, 64 to 68, 128 to 132, 192 to 198, 255 to 242),
            b = pts(0 to 6, 64 to 58, 128 to 118, 192 to 184, 255 to 228),
        )
        val punch = rgb(
            r = pts(0 to 0, 64 to 52, 128 to 136, 192 to 214, 255 to 255),
            g = pts(0 to 0, 64 to 52, 128 to 136, 192 to 214, 255 to 255),
            b = pts(0 to 0, 64 to 52, 128 to 136, 192 to 214, 255 to 255),
        )
        val romance = rgb(
            r = pts(0 to 12, 64 to 76, 128 to 146, 192 to 210, 255 to 250),
            g = pts(0 to 6, 64 to 64, 128 to 128, 192 to 192, 255 to 242),
            b = pts(0 to 10, 64 to 70, 128 to 136, 192 to 198, 255 to 246),
        )
        val softBw = gray(pts(0 to 8, 64 to 70, 128 to 132, 192 to 196, 255 to 248))
        val diana = rgb(
            r = pts(0 to 16, 64 to 80, 128 to 150, 192 to 216, 255 to 255),
            g = pts(0 to 8, 64 to 66, 128 to 128, 192 to 190, 255 to 236),
            b = pts(0 to 4, 64 to 54, 128 to 112, 192 to 176, 255 to 224),
        )
        val damp = rgb(
            r = pts(0 to 6, 64 to 62, 128 to 124, 192 to 186, 255 to 236),
            g = pts(0 to 8, 64 to 66, 128 to 128, 192 to 190, 255 to 238),
            b = pts(0 to 10, 64 to 70, 128 to 134, 192 to 196, 255 to 242),
        )
        val stannum = rgb(
            r = pts(0 to 4, 64 to 60, 128 to 124, 192 to 188, 255 to 240),
            g = pts(0 to 6, 64 to 64, 128 to 128, 192 to 192, 255 to 242),
            b = pts(0 to 10, 64 to 72, 128 to 138, 192 to 202, 255 to 248),
        )
        val vintage = rgb(
            r = pts(0 to 20, 64 to 82, 128 to 150, 192 to 214, 255 to 248),
            g = pts(0 to 12, 64 to 68, 128 to 128, 192 to 188, 255 to 230),
            b = pts(0 to 4, 64 to 50, 128 to 104, 192 to 164, 255 to 210),
        )
        val sunshine = rgb(
            r = pts(0 to 10, 64 to 78, 128 to 150, 192 to 216, 255 to 255),
            g = pts(0 to 8, 64 to 72, 128 to 140, 192 to 206, 255 to 250),
            b = pts(0 to 0, 64 to 52, 128 to 112, 192 to 176, 255 to 228),
        )
        val warmYellow = rgb(
            r = pts(0 to 8, 64 to 76, 128 to 148, 192 to 214, 255 to 255),
            g = pts(0 to 6, 64 to 72, 128 to 142, 192 to 208, 255 to 250),
            b = pts(0 to 0, 64 to 48, 128 to 104, 192 to 164, 255 to 214),
        )
        val purpleThick = rgb(
            r = pts(0 to 8, 64 to 70, 128 to 136, 192 to 200, 255 to 246),
            g = pts(0 to 0, 64 to 52, 128 to 112, 192 to 176, 255 to 230),
            b = pts(0 to 16, 64 to 84, 128 to 154, 192 to 216, 255 to 255),
        )
        val bw = gray(pts(0 to 0, 64 to 58, 128 to 132, 192 to 204, 255 to 255))
        val oldPhoto = rgb(
            r = pts(0 to 18, 64 to 80, 128 to 148, 192 to 210, 255 to 244),
            g = pts(0 to 12, 64 to 68, 128 to 128, 192 to 186, 255 to 226),
            b = pts(0 to 4, 64 to 48, 128 to 100, 192 to 156, 255 to 200),
        )
        val monoBw = gray(pts(0 to 0, 64 to 48, 128 to 128, 192 to 214, 255 to 255))
        val vintageBw = gray(pts(0 to 10, 64 to 68, 128 to 130, 192 to 190, 255 to 236))
        val purpleMid = rgb(
            r = pts(0 to 6, 64 to 68, 128 to 132, 192 to 196, 255 to 244),
            g = pts(0 to 2, 64 to 56, 128 to 118, 192 to 182, 255 to 234),
            b = pts(0 to 12, 64 to 78, 128 to 146, 192 to 210, 255 to 252),
        )
        val london = rgb(
            r = pts(0 to 4, 64 to 58, 128 to 120, 192 to 184, 255 to 236),
            g = pts(0 to 6, 64 to 62, 128 to 124, 192 to 186, 255 to 236),
            b = pts(0 to 10, 64 to 70, 128 to 134, 192 to 196, 255 to 242),
        )
        val thickBw = gray(pts(0 to 0, 64 to 40, 128 to 128, 192 to 224, 255 to 255))
        val pinkMid = rgb(
            r = pts(0 to 10, 64 to 78, 128 to 150, 192 to 216, 255 to 255),
            g = pts(0 to 4, 64 to 60, 128 to 124, 192 to 188, 255 to 240),
            b = pts(0 to 8, 64 to 68, 128 to 136, 192 to 200, 255 to 246),
        )
        val middleBw = gray(pts(0 to 4, 64 to 60, 128 to 130, 192 to 200, 255 to 250))
        val blueMid = rgb(
            r = pts(0 to 0, 64 to 52, 128 to 114, 192 to 178, 255 to 234),
            g = pts(0 to 6, 64 to 66, 128 to 132, 192 to 198, 255 to 248),
            b = pts(0 to 14, 64 to 82, 128 to 152, 192 to 216, 255 to 255),
        )
        val purpleThin = rgb(
            r = pts(0 to 4, 64 to 66, 128 to 130, 192 to 194, 255 to 246),
            g = pts(0 to 2, 64 to 60, 128 to 124, 192 to 188, 255 to 240),
            b = pts(0 to 8, 64 to 72, 128 to 140, 192 to 204, 255 to 250),
        )
        val moment = rgb(
            r = pts(0 to 8, 64 to 68, 128 to 130, 192 to 192, 255 to 240),
            g = pts(0 to 6, 64 to 64, 128 to 126, 192 to 188, 255 to 236),
            b = pts(0 to 8, 64 to 66, 128 to 128, 192 to 190, 255 to 238),
        )
        val greenMid = rgb(
            r = pts(0 to 0, 64 to 54, 128 to 116, 192 to 180, 255 to 236),
            g = pts(0 to 8, 64 to 76, 128 to 148, 192 to 214, 255 to 255),
            b = pts(0 to 2, 64 to 58, 128 to 120, 192 to 184, 255 to 238),
        )
        val silence = rgb(
            r = pts(0 to 6, 64 to 62, 128 to 124, 192 to 186, 255 to 234),
            g = pts(0 to 8, 64 to 64, 128 to 126, 192 to 188, 255 to 236),
            b = pts(0 to 10, 64 to 68, 128 to 132, 192 to 194, 255 to 240),
        )
        val violet = rgb(
            r = pts(0 to 8, 64 to 70, 128 to 136, 192 to 200, 255 to 246),
            g = pts(0 to 2, 64 to 56, 128 to 118, 192 to 182, 255 to 234),
            b = pts(0 to 14, 64 to 80, 128 to 150, 192 to 214, 255 to 255),
        )
        val inkBlue = rgb(
            r = pts(0 to 2, 64 to 54, 128 to 116, 192 to 180, 255 to 232),
            g = pts(0 to 6, 64 to 62, 128 to 126, 192 to 190, 255 to 238),
            b = pts(0 to 14, 64 to 78, 128 to 146, 192 to 210, 255 to 250),
        )
        val forest = rgb(
            r = pts(0 to 2, 64 to 56, 128 to 118, 192 to 182, 255 to 234),
            g = pts(0 to 8, 64 to 72, 128 to 140, 192 to 204, 255 to 248),
            b = pts(0 to 4, 64 to 58, 128 to 120, 192 to 184, 255 to 236),
        )

        private fun rgb(r: IntArray, g: IntArray, b: IntArray) = ToneCurve(r, g, b)

        private fun gray(curve: IntArray) = ToneCurve(curve, curve, curve)

        private fun pts(vararg points: Pair<Int, Int>): IntArray {
            val lut = IntArray(256)
            for (i in 0 until points.lastIndex) {
                val (x0, y0) = points[i]
                val (x1, y1) = points[i + 1]
                val span = (x1 - x0).coerceAtLeast(1)
                for (x in x0..x1) {
                    val t = (x - x0).toFloat() / span
                    lut[x] = (y0 + (y1 - y0) * t).roundToInt().coerceIn(0, 255)
                }
            }
            return lut
        }
    }
}
