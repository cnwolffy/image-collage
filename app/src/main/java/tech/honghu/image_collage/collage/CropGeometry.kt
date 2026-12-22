package tech.honghu.image_collage.collage

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class CropRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f

    fun translated(dx: Float, dy: Float): CropRect = CropRect(
        left = left + dx,
        top = top + dy,
        right = right + dx,
        bottom = bottom + dy,
    )

    fun movedInside(imageWidth: Float, imageHeight: Float): CropRect {
        var dx = 0f
        var dy = 0f
        if (left < 0f) dx = -left
        if (top < 0f) dy = -top
        if (right + dx > imageWidth) dx = imageWidth - right
        if (bottom + dy > imageHeight) dy = imageHeight - bottom
        return translated(dx, dy)
    }

    fun toPixelBounds(imageWidth: Int, imageHeight: Int): IntCropBounds {
        val maxLeft = (imageWidth - 1).coerceAtLeast(0)
        val maxTop = (imageHeight - 1).coerceAtLeast(0)
        val pixelLeft = left.roundToInt().coerceIn(0, maxLeft)
        val pixelTop = top.roundToInt().coerceIn(0, maxTop)
        val pixelRight = right.roundToInt().coerceIn(pixelLeft + 1, imageWidth.coerceAtLeast(1))
        val pixelBottom = bottom.roundToInt().coerceIn(pixelTop + 1, imageHeight.coerceAtLeast(1))
        return IntCropBounds(
            left = pixelLeft,
            top = pixelTop,
            right = pixelRight,
            bottom = pixelBottom,
        )
    }
}

data class IntCropBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

enum class CropHandle {
    NONE,
    MOVE,
    LEFT,
    TOP,
    RIGHT,
    BOTTOM,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
}

object CropGeometry {
    const val MIN_SIZE_PX = 25f
    const val HIT_TOLERANCE_PX = 30f
    const val FREE_INITIAL_FRACTION = 0.8f

    fun initialRect(
        imageWidth: Float,
        imageHeight: Float,
        ratio: CropAspectRatio,
    ): CropRect {
        val width = imageWidth.coerceAtLeast(1f)
        val height = imageHeight.coerceAtLeast(1f)
        if (ratio.isFree) {
            val side = min(width, height) * FREE_INITIAL_FRACTION
            val left = (width - side) / 2f
            val top = (height - side) / 2f
            return CropRect(left, top, left + side, top + side)
        }

        val targetAspect = ratio.aspect
        val imageAspect = width / height
        val cropWidth: Float
        val cropHeight: Float
        if (imageAspect > targetAspect) {
            cropHeight = height
            cropWidth = cropHeight * targetAspect
        } else {
            cropWidth = width
            cropHeight = cropWidth / targetAspect
        }
        val left = (width - cropWidth) / 2f
        val top = (height - cropHeight) / 2f
        return CropRect(left, top, left + cropWidth, top + cropHeight)
    }

    fun hitTest(
        rect: CropRect,
        imageX: Float,
        imageY: Float,
        tolerance: Float,
    ): CropHandle {
        val nearLeft = abs(imageX - rect.left) <= tolerance
        val nearRight = abs(imageX - rect.right) <= tolerance
        val nearTop = abs(imageY - rect.top) <= tolerance
        val nearBottom = abs(imageY - rect.bottom) <= tolerance
        val withinX = imageX >= rect.left - tolerance && imageX <= rect.right + tolerance
        val withinY = imageY >= rect.top - tolerance && imageY <= rect.bottom + tolerance
        if (!withinX || !withinY) return CropHandle.NONE

        return when {
            nearLeft && nearTop -> CropHandle.TOP_LEFT
            nearRight && nearTop -> CropHandle.TOP_RIGHT
            nearLeft && nearBottom -> CropHandle.BOTTOM_LEFT
            nearRight && nearBottom -> CropHandle.BOTTOM_RIGHT
            nearLeft -> CropHandle.LEFT
            nearRight -> CropHandle.RIGHT
            nearTop -> CropHandle.TOP
            nearBottom -> CropHandle.BOTTOM
            imageX in rect.left..rect.right && imageY in rect.top..rect.bottom -> CropHandle.MOVE
            else -> CropHandle.NONE
        }
    }

    fun move(
        rect: CropRect,
        dx: Float,
        dy: Float,
        imageWidth: Float,
        imageHeight: Float,
    ): CropRect = rect.translated(dx, dy).movedInside(imageWidth, imageHeight)

    fun resize(
        rect: CropRect,
        handle: CropHandle,
        dx: Float,
        dy: Float,
        imageWidth: Float,
        imageHeight: Float,
        ratio: CropAspectRatio,
        minSize: Float = MIN_SIZE_PX,
    ): CropRect {
        if (handle == CropHandle.NONE || handle == CropHandle.MOVE) return rect
        return if (ratio.isFree) {
            resizeFree(rect, handle, dx, dy, imageWidth, imageHeight, minSize)
        } else {
            resizeLocked(rect, handle, dx, dy, imageWidth, imageHeight, ratio.aspect, minSize)
        }
    }

    private fun resizeFree(
        rect: CropRect,
        handle: CropHandle,
        dx: Float,
        dy: Float,
        imageWidth: Float,
        imageHeight: Float,
        minSize: Float,
    ): CropRect {
        var left = rect.left
        var top = rect.top
        var right = rect.right
        var bottom = rect.bottom
        val movesLeft = handle == CropHandle.LEFT ||
            handle == CropHandle.TOP_LEFT ||
            handle == CropHandle.BOTTOM_LEFT
        val movesRight = handle == CropHandle.RIGHT ||
            handle == CropHandle.TOP_RIGHT ||
            handle == CropHandle.BOTTOM_RIGHT
        val movesTop = handle == CropHandle.TOP ||
            handle == CropHandle.TOP_LEFT ||
            handle == CropHandle.TOP_RIGHT
        val movesBottom = handle == CropHandle.BOTTOM ||
            handle == CropHandle.BOTTOM_LEFT ||
            handle == CropHandle.BOTTOM_RIGHT

        if (movesLeft) left = (left + dx).coerceIn(0f, right - minSize)
        if (movesRight) right = (right + dx).coerceIn(left + minSize, imageWidth)
        if (movesTop) top = (top + dy).coerceIn(0f, bottom - minSize)
        if (movesBottom) bottom = (bottom + dy).coerceIn(top + minSize, imageHeight)
        return CropRect(left, top, right, bottom)
    }

    private fun resizeLocked(
        rect: CropRect,
        handle: CropHandle,
        dx: Float,
        dy: Float,
        imageWidth: Float,
        imageHeight: Float,
        aspect: Float,
        minSize: Float,
    ): CropRect {
        var nextWidth = rect.width
        var nextHeight = rect.height
        when (handle) {
            CropHandle.LEFT -> nextWidth = rect.width - dx
            CropHandle.RIGHT -> nextWidth = rect.width + dx
            CropHandle.TOP -> nextHeight = rect.height - dy
            CropHandle.BOTTOM -> nextHeight = rect.height + dy
            CropHandle.TOP_LEFT,
            CropHandle.TOP_RIGHT,
            CropHandle.BOTTOM_LEFT,
            CropHandle.BOTTOM_RIGHT,
            -> {
                val widthFromX = if (
                    handle == CropHandle.TOP_LEFT || handle == CropHandle.BOTTOM_LEFT
                ) {
                    rect.width - dx
                } else {
                    rect.width + dx
                }
                val heightFromY = if (
                    handle == CropHandle.TOP_LEFT || handle == CropHandle.TOP_RIGHT
                ) {
                    rect.height - dy
                } else {
                    rect.height + dy
                }
                if (abs(dx) >= abs(dy)) {
                    nextWidth = widthFromX
                    nextHeight = nextWidth / aspect
                } else {
                    nextHeight = heightFromY
                    nextWidth = nextHeight * aspect
                }
            }
            else -> Unit
        }

        if (handle == CropHandle.LEFT || handle == CropHandle.RIGHT) {
            nextHeight = nextWidth / aspect
        }
        if (handle == CropHandle.TOP || handle == CropHandle.BOTTOM) {
            nextWidth = nextHeight * aspect
        }

        nextWidth = nextWidth.coerceAtLeast(minSize)
        nextHeight = nextWidth / aspect
        if (nextHeight < minSize) {
            nextHeight = minSize
            nextWidth = nextHeight * aspect
        }
        if (nextWidth > imageWidth) {
            nextWidth = imageWidth
            nextHeight = nextWidth / aspect
        }
        if (nextHeight > imageHeight) {
            nextHeight = imageHeight
            nextWidth = nextHeight * aspect
        }

        val halfWidth = nextWidth / 2f
        val halfHeight = nextHeight / 2f
        return CropRect(
            left = rect.centerX - halfWidth,
            top = rect.centerY - halfHeight,
            right = rect.centerX + halfWidth,
            bottom = rect.centerY + halfHeight,
        ).movedInside(imageWidth, imageHeight)
    }

    fun fitScale(
        viewWidth: Float,
        viewHeight: Float,
        imageWidth: Float,
        imageHeight: Float,
        maxUpscale: Float = 2f,
    ): Float {
        if (viewWidth <= 0f || viewHeight <= 0f || imageWidth <= 0f || imageHeight <= 0f) return 1f
        val fitted = min(viewWidth / imageWidth, viewHeight / imageHeight)
        return min(fitted, maxUpscale)
    }

    fun imageToView(
        imageX: Float,
        imageY: Float,
        viewWidth: Float,
        viewHeight: Float,
        imageWidth: Float,
        imageHeight: Float,
        scale: Float,
        panX: Float,
        panY: Float,
    ): Pair<Float, Float> {
        val originX = (viewWidth - imageWidth * scale) / 2f + panX
        val originY = (viewHeight - imageHeight * scale) / 2f + panY
        return (originX + imageX * scale) to (originY + imageY * scale)
    }

    fun viewToImage(
        viewX: Float,
        viewY: Float,
        viewWidth: Float,
        viewHeight: Float,
        imageWidth: Float,
        imageHeight: Float,
        scale: Float,
        panX: Float,
        panY: Float,
    ): Pair<Float, Float> {
        val safeScale = max(scale, 0.0001f)
        val originX = (viewWidth - imageWidth * safeScale) / 2f + panX
        val originY = (viewHeight - imageHeight * safeScale) / 2f + panY
        return ((viewX - originX) / safeScale) to ((viewY - originY) / safeScale)
    }
}
