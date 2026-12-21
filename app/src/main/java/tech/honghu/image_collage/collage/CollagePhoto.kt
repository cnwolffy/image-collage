package tech.honghu.image_collage.collage

import android.graphics.Bitmap
import android.graphics.Matrix

data class CollagePhoto(
    val bitmap: Bitmap,
    val fitInside: Boolean = false,
    val userScale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
) {
    fun rotatedClockwise(): CollagePhoto {
        val matrix = Matrix().apply { postRotate(90f) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        return copy(
            bitmap = rotated,
            userScale = 1f,
            offsetX = 0f,
            offsetY = 0f,
        )
    }

    fun recycle() {
        if (!bitmap.isRecycled) bitmap.recycle()
    }
}
