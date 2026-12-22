package tech.honghu.image_collage.collage

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.LeadingMarginSpan
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class TextAlign {
    LEFT,
    CENTER,
    RIGHT,
}

enum class TextFont(val label: String) {
    DEFAULT("默认"),
    SANS("黑体"),
    SERIF("宋体"),
    MONO("等宽"),
    BOLD("粗体");

    fun typeface(): Typeface = when (this) {
        DEFAULT -> Typeface.DEFAULT
        SANS -> Typeface.SANS_SERIF
        SERIF -> Typeface.SERIF
        MONO -> Typeface.MONOSPACE
        BOLD -> Typeface.DEFAULT_BOLD
    }
}

enum class TextPanel {
    COLOR,
    FONT,
    STROKE,
    SHADOW,
    BACKGROUND,
    ALIGN,

    CONFIRM,
}

data class CollageText(
    val id: Long,
    val content: String = "",
    val color: Int = Color.BLACK,
    val font: TextFont = TextFont.DEFAULT,
    val align: TextAlign = TextAlign.LEFT,
    val backgroundColor: Int? = null,
    val strokeColor: Int? = null,
    val strokeWidth: Float = 0f,
    val shadowEnabled: Boolean = false,
    val shadowColor: Int = Color.BLACK,
    val shadowOffset: Float = 0f,
    val shadowBlur: Float = 0f,
    val alpha: Int = 255,
    val centerX: Float = 0.5f,
    val centerY: Float = 0.25f,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val fontSizeSp: Float = 30f,
) {
    val hasStroke: Boolean
        get() = strokeColor != null && strokeWidth > 0f
}

data class TextLayoutMetrics(
    val width: Float,
    val height: Float,
    val padding: Float,
)

object TextPalette {
    val colors: List<Int> = listOf(
        Color.WHITE,
        Color.BLACK,
        0xFFF12762.toInt(),
        0xFFEC8B00.toInt(),
        0xFFE8BA02.toInt(),
        0xFF5AC533.toInt(),
        0xFF179DE1.toInt(),
        0xFFB868CB.toInt(),
        0xFFF44336.toInt(),
        0xFF673AB7.toInt(),
        0xFF3F51B5.toInt(),
        0xFF03A9F4.toInt(),
        0xFF00BCD4.toInt(),
        0xFF009688.toInt(),
        0xFF4CAF50.toInt(),
        0xFF8BC34A.toInt(),
        0xFFCDDC39.toInt(),
        0xFFFFEB3B.toInt(),
        0xFF9B9B9B.toInt(),
        0xFF4A4A4A.toInt(),
        0xFF8B572A.toInt(),
    )
}

object CollageTextRenderer {
    private const val MIN_BOX_PX = 10f
    private const val MAX_CANVAS_FRACTION = 0.9f

    fun metrics(
        text: CollageText,
        density: Float,
        scaledDensity: Float,
    ): TextLayoutMetrics {
        val layout = buildLayout(text, density, scaledDensity, stroke = false)
        val padding = 8f * density
        return TextLayoutMetrics(
            width = layout.width + padding * 2f,
            height = layout.height + padding * 2f,
            padding = padding,
        )
    }

    fun draw(
        canvas: Canvas,
        text: CollageText,
        canvasWidth: Float,
        canvasHeight: Float,
        density: Float,
        scaledDensity: Float,
        layoutScale: Float = 1f,
    ) {
        if (text.content.isBlank()) return
        val fillLayout = buildLayout(text, density, scaledDensity, stroke = false)
        val strokeLayout = if (text.hasStroke) {
            buildLayout(text, density, scaledDensity, stroke = true)
        } else {
            null
        }
        val padding = 8f * density
        val boxWidth = fillLayout.width + padding * 2f
        val boxHeight = fillLayout.height + padding * 2f
        val cx = text.centerX * canvasWidth
        val cy = text.centerY * canvasHeight
        val scale = text.scale * layoutScale

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(text.rotation)
        canvas.scale(scale, scale)
        canvas.translate(-boxWidth / 2f, -boxHeight / 2f)

        val background = text.backgroundColor
        if (background != null) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = background
                alpha = text.alpha
            }
            canvas.drawRect(0f, 0f, boxWidth, boxHeight, paint)
        }

        canvas.translate(padding, padding)
        strokeLayout?.draw(canvas)
        fillLayout.draw(canvas)
        canvas.restore()
    }

    fun hitTest(
        text: CollageText,
        x: Float,
        y: Float,
        canvasWidth: Float,
        canvasHeight: Float,
        density: Float,
        scaledDensity: Float,
    ): Boolean {
        val metrics = metrics(text, density, scaledDensity)
        val local = toLocal(text, x, y, canvasWidth, canvasHeight)
        val halfW = metrics.width * text.scale / 2f
        val halfH = metrics.height * text.scale / 2f
        return abs(local.first) <= halfW && abs(local.second) <= halfH
    }

    fun handleCenters(
        text: CollageText,
        canvasWidth: Float,
        canvasHeight: Float,
        density: Float,
        scaledDensity: Float,
    ): Pair<Pair<Float, Float>, Pair<Float, Float>> {
        val metrics = metrics(text, density, scaledDensity)
        val halfW = metrics.width * text.scale / 2f
        val halfH = metrics.height * text.scale / 2f
        val delete = fromLocal(text, -halfW, -halfH, canvasWidth, canvasHeight)
        val transform = fromLocal(text, halfW, halfH, canvasWidth, canvasHeight)
        return delete to transform
    }

    fun clampTransform(
        text: CollageText,
        canvasWidth: Float,
        canvasHeight: Float,
        density: Float,
        scaledDensity: Float,
    ): CollageText {
        val metrics = metrics(text, density, scaledDensity)
        val maxScale = min(
            canvasWidth * MAX_CANVAS_FRACTION / metrics.width.coerceAtLeast(1f),
            canvasHeight * MAX_CANVAS_FRACTION / metrics.height.coerceAtLeast(1f),
        ).coerceAtLeast(0.1f)
        val minScale = max(
            MIN_BOX_PX / metrics.width.coerceAtLeast(1f),
            MIN_BOX_PX / metrics.height.coerceAtLeast(1f),
        )
        val scale = text.scale.coerceIn(minScale, maxScale)
        val halfW = metrics.width * scale / 2f
        val halfH = metrics.height * scale / 2f
        val cx = (text.centerX * canvasWidth).coerceIn(halfW * 0.2f, canvasWidth - halfW * 0.2f)
        val cy = (text.centerY * canvasHeight).coerceIn(halfH * 0.2f, canvasHeight - halfH * 0.2f)
        return text.copy(
            scale = scale,
            centerX = cx / canvasWidth.coerceAtLeast(1f),
            centerY = cy / canvasHeight.coerceAtLeast(1f),
            rotation = snapRotation(text.rotation),
        )
    }

    fun snapRotation(rotation: Float): Float {
        val normalized = ((rotation % 360f) + 360f) % 360f
        val snaps = floatArrayOf(0f, 90f, 180f, 270f, 360f)
        val nearest = snaps.minBy { abs(normalized - it) }
        return if (abs(normalized - nearest) <= 6f) nearest % 360f else rotation
    }

    fun selectionRect(
        text: CollageText,
        canvasWidth: Float,
        canvasHeight: Float,
        density: Float,
        scaledDensity: Float,
    ): RectF {
        val metrics = metrics(text, density, scaledDensity)
        return RectF(
            -metrics.width * text.scale / 2f,
            -metrics.height * text.scale / 2f,
            metrics.width * text.scale / 2f,
            metrics.height * text.scale / 2f,
        )
    }

    private fun buildLayout(
        text: CollageText,
        density: Float,
        scaledDensity: Float,
        stroke: Boolean,
    ): StaticLayout {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = text.font.typeface()
            textSize = text.fontSizeSp * scaledDensity
            alpha = text.alpha
            if (stroke) {
                style = Paint.Style.STROKE
                strokeWidth = 2f * text.strokeWidth * density
                color = text.strokeColor ?: Color.WHITE
                strokeJoin = Paint.Join.ROUND
            } else {
                style = Paint.Style.FILL
                color = text.color
            }
            val shadowOnStroke = text.hasStroke
            if (text.shadowEnabled && stroke == shadowOnStroke) {
                val radius = if (text.shadowBlur <= 0f) 0.0001f else text.shadowBlur * density
                setShadowLayer(radius, text.shadowOffset * density, text.shadowOffset * density, text.shadowColor)
            }
        }
        val raw = text.content.ifBlank { " " }
        val maxLine = raw.lines().maxOf { line -> paint.measureText(line).coerceAtLeast(1f) }
        val shadowPad = shadowExtent(text, density)
        val width = (maxLine + shadowPad * 2f).toInt().coerceAtLeast(1)
        val content: CharSequence = if (shadowPad > 0f) {
            SpannableString(raw).apply {
                setSpan(
                    LeadingMarginSpan.Standard(shadowPad.toInt().coerceAtLeast(1)),
                    0,
                    length,
                    Spanned.SPAN_INCLUSIVE_INCLUSIVE,
                )
            }
        } else {
            raw
        }
        val alignment = when (text.align) {
            TextAlign.LEFT -> Layout.Alignment.ALIGN_NORMAL
            TextAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
            TextAlign.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
        }
        return StaticLayout.Builder.obtain(content, 0, content.length, paint, width)
            .setAlignment(alignment)
            .setIncludePad(false)
            .build()
    }

    private fun toLocal(
        text: CollageText,
        x: Float,
        y: Float,
        canvasWidth: Float,
        canvasHeight: Float,
    ): Pair<Float, Float> {
        val dx = x - text.centerX * canvasWidth
        val dy = y - text.centerY * canvasHeight
        val rad = Math.toRadians(-text.rotation.toDouble())
        val cos = cos(rad).toFloat()
        val sin = sin(rad).toFloat()
        return (dx * cos - dy * sin) to (dx * sin + dy * cos)
    }

    private fun fromLocal(
        text: CollageText,
        localX: Float,
        localY: Float,
        canvasWidth: Float,
        canvasHeight: Float,
    ): Pair<Float, Float> {
        val rad = Math.toRadians(text.rotation.toDouble())
        val cos = cos(rad).toFloat()
        val sin = sin(rad).toFloat()
        val cx = text.centerX * canvasWidth
        val cy = text.centerY * canvasHeight
        return (cx + localX * cos - localY * sin) to (cy + localX * sin + localY * cos)
    }

    private fun shadowExtent(text: CollageText, density: Float): Float {
        if (!text.shadowEnabled) return 0f
        val blur = text.shadowBlur.coerceAtLeast(0.5f)
        return (abs(text.shadowOffset) + blur + 2f) * density
    }

    fun angleOf(x: Float, y: Float, cx: Float, cy: Float): Float {
        return Math.toDegrees(atan2((y - cy).toDouble(), (x - cx).toDouble())).toFloat()
    }

    fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float = hypot(x1 - x2, y1 - y2)
}
