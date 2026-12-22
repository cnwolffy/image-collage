package tech.honghu.image_collage.collage

import android.graphics.Bitmap
import android.graphics.Matrix

data class CollagePhoto(
    val bitmap: Bitmap,
    val filter: PhotoFilter = PhotoFilter.NONE,
    val filteredBitmap: Bitmap? = null,
    val mosaicStrokes: List<MosaicStroke> = emptyList(),
    val mosaicBlockSize: Int = 0,
    val mosaicBitmap: Bitmap? = null,
    val fitInside: Boolean = false,
    val userScale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
) {
    val mosaicSource: Bitmap
        get() {
            val filtered = filteredBitmap
            return if (filtered != null && !filtered.isRecycled) filtered else bitmap
        }

    val displayBitmap: Bitmap
        get() {
            val mosaic = mosaicBitmap
            if (mosaic != null && !mosaic.isRecycled) return mosaic
            return mosaicSource
        }

    fun withAppliedFilter(next: PhotoFilter): CollagePhoto {
        recycleFiltered()
        recycleMosaic()
        val filtered = if (next == PhotoFilter.NONE) {
            null
        } else {
            PhotoFilterEngine.apply(bitmap, next)
        }
        return copy(
            filter = next,
            filteredBitmap = filtered,
            mosaicBitmap = null,
        ).withBakedMosaic()
    }

    fun rotatedClockwise(): CollagePhoto {
        val matrix = Matrix().apply { postRotate(90f) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        val rotatedStrokes = mosaicStrokes.map {
            it.rotatedClockwise(bitmap.width.toFloat(), bitmap.height.toFloat())
        }
        recycleFiltered()
        recycleMosaic()
        val next = copy(
            bitmap = rotated,
            filteredBitmap = null,
            mosaicBitmap = null,
            mosaicStrokes = rotatedStrokes,
            userScale = 1f,
            offsetX = 0f,
            offsetY = 0f,
        )
        return if (filter == PhotoFilter.NONE) next.withBakedMosaic() else next.withAppliedFilter(filter)
    }

    fun withCrop(rect: CropRect): CollagePhoto {
        val cropped = PhotoCropper.crop(bitmap, rect)
        val croppedStrokes = mosaicStrokes.map { it.cropped(rect) }
        recycleFiltered()
        recycleMosaic()
        val next = copy(
            bitmap = cropped,
            filteredBitmap = null,
            mosaicBitmap = null,
            mosaicStrokes = croppedStrokes,
            fitInside = false,
            userScale = 1f,
            offsetX = 0f,
            offsetY = 0f,
        )
        return if (filter == PhotoFilter.NONE) next.withBakedMosaic() else next.withAppliedFilter(filter)
    }

    fun withMosaic(strokes: List<MosaicStroke>, blockSize: Int): CollagePhoto {
        recycleMosaic()
        if (strokes.isEmpty() || blockSize <= 0) {
            return copy(
                mosaicStrokes = emptyList(),
                mosaicBlockSize = 0,
                mosaicBitmap = null,
            )
        }
        return copy(
            mosaicStrokes = strokes,
            mosaicBlockSize = blockSize,
            mosaicBitmap = null,
        ).withBakedMosaic()
    }

    fun recycle() {
        if (!bitmap.isRecycled) bitmap.recycle()
        recycleFiltered()
        recycleMosaic()
    }

    private fun withBakedMosaic(): CollagePhoto {
        if (mosaicStrokes.isEmpty() || mosaicBlockSize <= 0) {
            return copy(mosaicBitmap = null)
        }
        return copy(
            mosaicBitmap = MosaicEngine.bake(mosaicSource, mosaicStrokes, mosaicBlockSize),
        )
    }

    private fun recycleFiltered() {
        val filtered = filteredBitmap ?: return
        if (filtered !== bitmap && !filtered.isRecycled) filtered.recycle()
    }

    private fun recycleMosaic() {
        val mosaic = mosaicBitmap ?: return
        if (mosaic !== bitmap && mosaic !== filteredBitmap && !mosaic.isRecycled) {
            mosaic.recycle()
        }
    }
}
