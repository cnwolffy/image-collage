package tech.honghu.image_collage.collage

import android.graphics.Bitmap

object PhotoCropper {
    fun crop(source: Bitmap, rect: CropRect): Bitmap {
        val bounds = rect.toPixelBounds(source.width, source.height)
        return Bitmap.createBitmap(
            source,
            bounds.left,
            bounds.top,
            bounds.width.coerceAtLeast(1),
            bounds.height.coerceAtLeast(1),
        )
    }
}
