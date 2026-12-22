package tech.honghu.image_collage.collage

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import kotlin.math.abs

data class DoodlePoint(
    val x: Float,
    val y: Float,
)

data class DoodleStroke(
    val points: List<DoodlePoint>,
    val color: Int,
    val widthDp: Float,
) {
    val eraser: Boolean
        get() = color == 0
}

enum class DoodleTool {
    BRUSH,
    ERASER,
}

object DoodleGeometry {
    const val WEIGHT_DP = 4f / 3f
    const val DEFAULT_SIZE_INDEX = 2
    const val DEFAULT_COLOR = 0xFFFF0000.toInt()
    val factors = floatArrayOf(2f, 4f, 6f, 9f, 12f, 15f)

    fun widthDp(sizeIndex: Int): Float {
        val factor = factors[sizeIndex.coerceIn(0, factors.lastIndex)]
        return WEIGHT_DP * factor
    }

    fun visibleSizeIndices(tool: DoodleTool): IntRange {
        return if (tool == DoodleTool.ERASER) 2..5 else 0..4
    }

    fun sizeIndexForTool(tool: DoodleTool, sizeIndex: Int): Int {
        return when {
            tool == DoodleTool.ERASER && sizeIndex < 2 -> 2
            tool == DoodleTool.BRUSH && sizeIndex > 4 -> DEFAULT_SIZE_INDEX
            else -> sizeIndex.coerceIn(0, factors.lastIndex)
        }
    }
}

object DoodleRenderer {
    fun draw(
        canvas: Canvas,
        strokes: List<DoodleStroke>,
        canvasWidth: Float,
        canvasHeight: Float,
        density: Float,
    ) {
        if (strokes.isEmpty() || canvasWidth <= 0f || canvasHeight <= 0f) return
        val layer = canvas.saveLayer(0f, 0f, canvasWidth, canvasHeight, null)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        strokes.forEach { stroke ->
            drawStroke(canvas, stroke, canvasWidth, canvasHeight, density, paint)
        }
        canvas.restoreToCount(layer)
    }

    private fun drawStroke(
        canvas: Canvas,
        stroke: DoodleStroke,
        canvasWidth: Float,
        canvasHeight: Float,
        density: Float,
        paint: Paint,
    ) {
        if (stroke.points.isEmpty()) return
        val width = (stroke.widthDp * density).coerceAtLeast(1f)
        paint.strokeWidth = width
        if (stroke.eraser) {
            paint.color = 0
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
        } else {
            paint.color = stroke.color
            paint.xfermode = null
        }
        val first = stroke.points.first()
        val last = stroke.points.last()
        val startX = first.x * canvasWidth
        val startY = first.y * canvasHeight
        val endX = last.x * canvasWidth
        val endY = last.y * canvasHeight
        paint.style = Paint.Style.FILL
        canvas.drawCircle(startX, startY, width / 2f, paint)
        if (stroke.points.size == 1) {
            paint.style = Paint.Style.STROKE
            return
        }
        canvas.drawCircle(endX, endY, width / 2f, paint)
        paint.style = Paint.Style.STROKE
        canvas.drawPath(buildPath(stroke.points, canvasWidth, canvasHeight), paint)
    }

    fun buildPath(points: List<DoodlePoint>, canvasWidth: Float, canvasHeight: Float): Path {
        val path = Path()
        if (points.isEmpty()) return path
        var prevX = points.first().x * canvasWidth
        var prevY = points.first().y * canvasHeight
        path.moveTo(prevX, prevY)
        for (index in 1 until points.size) {
            val x = points[index].x * canvasWidth
            val y = points[index].y * canvasHeight
            if (abs(x - prevX) > 0f || abs(y - prevY) > 0f) {
                path.quadTo(prevX, prevY, (x + prevX) / 2f, (y + prevY) / 2f)
                prevX = x
                prevY = y
            }
        }
        path.lineTo(prevX, prevY)
        return path
    }
}
