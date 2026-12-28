package tech.honghu.image_collage.collage

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object CollageRenderer {
    const val OUTPUT_LONG_SIDE = 2048

    fun outputSize(ratio: CollageRatio): Pair<Int, Int> = outputSize(ratio.aspect)

    fun outputSize(aspect: Float): Pair<Int, Int> {
        val safeAspect = aspect.takeIf { it > 0f } ?: 1f
        return if (safeAspect >= 1f) {
            val width = OUTPUT_LONG_SIDE
            val height = (OUTPUT_LONG_SIDE / safeAspect).roundToInt().coerceAtLeast(1)
            width to height
        } else {
            val height = OUTPUT_LONG_SIDE
            val width = (OUTPUT_LONG_SIDE * safeAspect).roundToInt().coerceAtLeast(1)
            width to height
        }
    }

    fun render(
        photos: List<CollagePhoto>,
        template: CollageTemplate,
        ratio: CollageRatio,
        outerFraction: Float,
        innerFraction: Float,
        cornerFraction: Float,
        backgroundColor: Int,
        cells: List<NormCell> = template.cells,
        texts: List<CollageText> = emptyList(),
        doodles: List<DoodleStroke> = emptyList(),
        density: Float = 1f,
        scaledDensity: Float = 1f,
        previewWidth: Float = 0f,
        previewHeight: Float = 0f,
        aspect: Float = ratio.aspect,
    ): Bitmap {
        val (width, height) = outputSize(aspect)
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(backgroundColor)

        val cells = layoutCollage(
            canvasWidth = width.toFloat(),
            canvasHeight = height.toFloat(),
            cells = cells,
            outerFraction = outerFraction,
            innerFraction = innerFraction,
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val shortSide = min(width, height).toFloat()

        cells.forEachIndexed { index, cell ->
            val photo = photos.getOrNull(index) ?: return@forEachIndexed
            val dest = RectF(cell.left, cell.top, cell.right, cell.bottom)
            val radius = (cornerFraction.coerceIn(0f, 0.2f) * shortSide)
                .coerceAtMost(min(dest.width(), dest.height()) / 2f)
            canvas.save()
            canvas.clipPath(cell.toAndroidPath())
            if (cell.isAxisAlignedRect && radius > 0.5f) {
                val path = Path().apply { addRoundRect(dest, radius, radius, Path.Direction.CW) }
                canvas.clipPath(path)
            }
            drawPhoto(canvas, photo, dest, paint)
            canvas.restore()
        }
        val layoutScale = if (previewWidth > 1f) width / previewWidth else 1f
        texts.forEach { text ->
            CollageTextRenderer.draw(
                canvas = canvas,
                text = text,
                canvasWidth = width.toFloat(),
                canvasHeight = height.toFloat(),
                density = density,
                scaledDensity = scaledDensity,
                layoutScale = layoutScale,
            )
        }
        val doodleDensity = if (previewWidth > 1f) density * (width / previewWidth) else density
        DoodleRenderer.draw(
            canvas = canvas,
            strokes = doodles,
            canvasWidth = width.toFloat(),
            canvasHeight = height.toFloat(),
            density = doodleDensity,
        )
        return output
    }

    fun drawPhoto(canvas: Canvas, photo: CollagePhoto, dest: RectF, paint: Paint) {
        val bitmap = photo.displayBitmap
        val baseScale = if (photo.fitInside) {
            min(dest.width() / bitmap.width, dest.height() / bitmap.height)
        } else {
            max(dest.width() / bitmap.width, dest.height() / bitmap.height)
        }
        val scale = baseScale * photo.userScale.coerceIn(1f, 4f)
        val drawWidth = bitmap.width * scale
        val drawHeight = bitmap.height * scale
        val left = dest.centerX() - drawWidth / 2f + photo.offsetX
        val top = dest.centerY() - drawHeight / 2f + photo.offsetY
        val matrix = Matrix().apply {
            setScale(
                photo.flipScaleX,
                photo.flipScaleY,
                bitmap.width / 2f,
                bitmap.height / 2f,
            )
            postScale(scale, scale)
            postTranslate(left, top)
        }
        canvas.drawBitmap(bitmap, matrix, paint)
    }
}

fun LayoutCell.toAndroidPath(): Path {
    val path = Path()
    points.forEachIndexed { index, point ->
        if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
    }
    path.close()
    return path
}
