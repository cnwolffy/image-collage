package tech.honghu.image_collage.collage

data class MosaicPoint(
    val x: Float,
    val y: Float,
)

data class MosaicStroke(
    val points: List<MosaicPoint>,
    val width: Float,
    val eraser: Boolean,
) {
    fun scaled(scaleX: Float, scaleY: Float = scaleX): MosaicStroke = copy(
        points = points.map { MosaicPoint(it.x * scaleX, it.y * scaleY) },
        width = width * ((scaleX + scaleY) / 2f),
    )

    fun translated(dx: Float, dy: Float): MosaicStroke = copy(
        points = points.map { MosaicPoint(it.x + dx, it.y + dy) },
    )

    fun cropped(rect: CropRect): MosaicStroke = translated(-rect.left, -rect.top)

    fun rotatedClockwise(imageWidth: Float, imageHeight: Float): MosaicStroke = copy(
        points = points.map { MosaicPoint(imageHeight - it.y, it.x) },
    )
}

enum class MosaicBrushSize(val factor: Float) {
    XS(2f),
    S(4f),
    M(6f),
    L(9f),
    XL(12f);

    companion object {
        const val ERASER_FACTOR = 15f
        const val DEFAULT_INDEX = 2
        val strip: List<MosaicBrushSize> = entries
    }
}

enum class MosaicTool {
    BRUSH,
    ERASER,
}

object MosaicGeometry {
    const val BLOCK_VIEW_DP = 24f
    const val BRUSH_UNIT_DP = 4f

    fun brushViewWidth(size: MosaicBrushSize, eraser: Boolean, density: Float): Float {
        val factor = if (eraser) MosaicBrushSize.ERASER_FACTOR else size.factor
        return BRUSH_UNIT_DP * factor * density
    }

    fun blockSizeForImage(blockViewPx: Float, displayScale: Float): Int {
        val scale = displayScale.coerceAtLeast(0.0001f)
        return (blockViewPx / scale).toInt().coerceAtLeast(2)
    }

    fun previewScale(imageWidth: Int, imageHeight: Int, maxSide: Int): Float {
        val longest = maxOf(imageWidth, imageHeight).coerceAtLeast(1)
        return if (longest <= maxSide) 1f else maxSide.toFloat() / longest
    }
}
