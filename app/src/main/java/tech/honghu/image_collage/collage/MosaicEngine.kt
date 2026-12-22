package tech.honghu.image_collage.collage

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import kotlin.math.max
import kotlin.math.roundToInt

object MosaicEngine {
    fun pixelate(source: Bitmap, blockSize: Int): Bitmap {
        val block = blockSize.coerceAtLeast(1)
        val width = source.width.coerceAtLeast(1)
        val height = source.height.coerceAtLeast(1)
        val columns = ((width + block - 1) / block).coerceAtLeast(1)
        val rows = ((height + block - 1) / block).coerceAtLeast(1)
        val sampled = Bitmap.createScaledBitmap(source, columns, rows, true)
        val expanded = Bitmap.createScaledBitmap(sampled, columns * block, rows * block, false)
        if (sampled !== source && sampled !== expanded && !sampled.isRecycled) {
            sampled.recycle()
        }
        if (expanded.width == width && expanded.height == height) {
            return expanded
        }
        val cropped = Bitmap.createBitmap(expanded, 0, 0, width, height)
        if (expanded !== cropped && !expanded.isRecycled) {
            expanded.recycle()
        }
        return cropped
    }

    fun bake(
        source: Bitmap,
        strokes: List<MosaicStroke>,
        blockSize: Int,
    ): Bitmap {
        if (strokes.isEmpty()) {
            return copyArgb(source)
        }
        val mosaic = pixelate(source, blockSize)
        return try {
            compose(source, mosaic, strokes)
        } finally {
            if (mosaic !== source && !mosaic.isRecycled) mosaic.recycle()
        }
    }

    fun compose(
        source: Bitmap,
        mosaic: Bitmap,
        strokes: List<MosaicStroke>,
        current: MosaicStroke? = null,
    ): Bitmap {
        val output = copyArgb(source)
        val allStrokes = if (current == null) strokes else strokes + current
        if (allStrokes.isEmpty()) return output

        val mask = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        try {
            drawMask(mask, allStrokes)
            blendMosaic(output, mosaic, mask)
        } finally {
            if (!mask.isRecycled) mask.recycle()
        }
        return output
    }

    private fun copyArgb(source: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        output.setHasAlpha(source.hasAlpha())
        Canvas(output).drawBitmap(source, 0f, 0f, null)
        return output
    }

    private fun blendMosaic(output: Bitmap, mosaic: Bitmap, mask: Bitmap) {
        val width = output.width
        val height = output.height
        val mosaicBitmap = if (mosaic.width == width && mosaic.height == height) {
            mosaic
        } else {
            Bitmap.createScaledBitmap(mosaic, width, height, false)
        }
        val sourcePixels = IntArray(width * height)
        val mosaicPixels = IntArray(width * height)
        val maskPixels = IntArray(width * height)
        output.getPixels(sourcePixels, 0, width, 0, 0, width, height)
        mosaicBitmap.getPixels(mosaicPixels, 0, width, 0, 0, width, height)
        mask.getPixels(maskPixels, 0, width, 0, 0, width, height)
        for (index in sourcePixels.indices) {
            val maskAlpha = maskPixels[index] ushr 24
            if (maskAlpha == 0) continue
            sourcePixels[index] = if (maskAlpha == 255) {
                mosaicPixels[index] or (sourcePixels[index] and 0xFF000000.toInt())
            } else {
                blendPixel(sourcePixels[index], mosaicPixels[index], maskAlpha)
            }
        }
        output.setPixels(sourcePixels, 0, width, 0, 0, width, height)
        if (mosaicBitmap !== mosaic && !mosaicBitmap.isRecycled) {
            mosaicBitmap.recycle()
        }
    }

    private fun blendPixel(source: Int, mosaic: Int, maskAlpha: Int): Int {
        val inverse = 255 - maskAlpha
        val alpha = source ushr 24
        val red = (((source shr 16) and 0xFF) * inverse + ((mosaic shr 16) and 0xFF) * maskAlpha) / 255
        val green = (((source shr 8) and 0xFF) * inverse + ((mosaic shr 8) and 0xFF) * maskAlpha) / 255
        val blue = ((source and 0xFF) * inverse + (mosaic and 0xFF) * maskAlpha) / 255
        return (alpha shl 24) or (red shl 16) or (green shl 8) or blue
    }

    fun scaleBitmap(source: Bitmap, scale: Float): Bitmap {
        if (scale >= 0.999f) return source
        val width = (source.width * scale).roundToInt().coerceAtLeast(1)
        val height = (source.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, width, height, true)
    }

    private fun drawMask(mask: Bitmap, strokes: List<MosaicStroke>) {
        val canvas = Canvas(mask)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = 0xFFFFFFFF.toInt()
        }
        strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            paint.strokeWidth = stroke.width.coerceAtLeast(1f)
            paint.xfermode = if (stroke.eraser) {
                PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            } else {
                null
            }
            if (stroke.points.size == 1) {
                val point = stroke.points.first()
                paint.style = Paint.Style.FILL
                canvas.drawCircle(point.x, point.y, paint.strokeWidth / 2f, paint)
                paint.style = Paint.Style.STROKE
            } else {
                canvas.drawPath(smoothPath(stroke.points), paint)
            }
        }
    }

    private fun smoothPath(points: List<MosaicPoint>): Path {
        val path = Path()
        val first = points.first()
        path.moveTo(first.x, first.y)
        var previous = first
        for (index in 1 until points.size) {
            val current = points[index]
            val midX = (previous.x + current.x) / 2f
            val midY = (previous.y + current.y) / 2f
            path.quadTo(previous.x, previous.y, midX, midY)
            previous = current
        }
        path.lineTo(previous.x, previous.y)
        return path
    }

    fun scaledStrokes(strokes: List<MosaicStroke>, scale: Float): List<MosaicStroke> {
        if (scale == 1f) return strokes
        return strokes.map { it.scaled(scale) }
    }

    fun previewBlockSize(blockSize: Int, scale: Float): Int {
        return max(1, (blockSize * scale).roundToInt())
    }
}
