package tech.honghu.image_collage.collage

import kotlin.math.max
import kotlin.math.min

object PhotoFlip {
    fun mapX(x: Float, width: Float, flipped: Boolean): Float {
        return if (flipped) width - x else x
    }

    fun mapY(y: Float, height: Float, flipped: Boolean): Float {
        return if (flipped) height - y else y
    }

    fun mapPoint(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        flipHorizontal: Boolean,
        flipVertical: Boolean,
    ): Pair<Float, Float> {
        return mapX(x, width, flipHorizontal) to mapY(y, height, flipVertical)
    }

    fun mapDelta(
        dx: Float,
        dy: Float,
        flipHorizontal: Boolean,
        flipVertical: Boolean,
    ): Pair<Float, Float> {
        val mappedX = if (flipHorizontal) -dx else dx
        val mappedY = if (flipVertical) -dy else dy
        return mappedX to mappedY
    }

    fun mapRect(
        rect: CropRect,
        width: Float,
        height: Float,
        flipHorizontal: Boolean,
        flipVertical: Boolean,
    ): CropRect {
        val left = mapX(rect.left, width, flipHorizontal)
        val right = mapX(rect.right, width, flipHorizontal)
        val top = mapY(rect.top, height, flipVertical)
        val bottom = mapY(rect.bottom, height, flipVertical)
        return CropRect(
            left = min(left, right),
            top = min(top, bottom),
            right = max(left, right),
            bottom = max(top, bottom),
        )
    }
}
