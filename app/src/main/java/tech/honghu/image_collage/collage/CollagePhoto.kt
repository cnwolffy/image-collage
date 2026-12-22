package tech.honghu.image_collage.collage

import android.graphics.Bitmap
import android.graphics.Matrix

data class CollagePhoto(
    val bitmap: Bitmap,
    val filter: PhotoFilter = PhotoFilter.NONE,
    val adjust: PhotoAdjust = PhotoAdjust.NONE,
    val filteredBitmap: Bitmap? = null,
    val mosaicStrokes: List<MosaicStroke> = emptyList(),
    val mosaicBlockSize: Int = 0,
    val mosaicBitmap: Bitmap? = null,
    val fitInside: Boolean = false,
    val userScale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
) {
    val flipScaleX: Float
        get() = if (flipHorizontal) -1f else 1f

    val flipScaleY: Float
        get() = if (flipVertical) -1f else 1f
    val mosaicSource: Bitmap
        get() {
            val processed = filteredBitmap
            return if (processed != null && !processed.isRecycled) processed else bitmap
        }

    val displayBitmap: Bitmap
        get() {
            val mosaic = mosaicBitmap
            if (mosaic != null && !mosaic.isRecycled) return mosaic
            return mosaicSource
        }

    fun withAppliedFilter(next: PhotoFilter): CollagePhoto {
        return withLooks(next, adjust)
    }

    fun withAppliedAdjust(next: PhotoAdjust): CollagePhoto {
        return withLooks(filter, next)
    }

    fun withLooks(nextFilter: PhotoFilter, nextAdjust: PhotoAdjust): CollagePhoto {
        if (nextFilter == filter && nextAdjust == adjust) return this
        return copy(filter = nextFilter, adjust = nextAdjust).rebuildLooks()
    }

    fun rotatedClockwise(): CollagePhoto {
        val matrix = Matrix().apply { postRotate(90f) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        val rotatedStrokes = mosaicStrokes.map {
            it.rotatedClockwise(bitmap.width.toFloat(), bitmap.height.toFloat())
        }
        recycleFiltered()
        recycleMosaic()
        return copy(
            bitmap = rotated,
            filteredBitmap = null,
            mosaicBitmap = null,
            mosaicStrokes = rotatedStrokes,
            userScale = 1f,
            offsetX = 0f,
            offsetY = 0f,
            flipHorizontal = flipVertical,
            flipVertical = flipHorizontal,
        ).rebuildLooks()
    }

    fun withCrop(rect: CropRect): CollagePhoto {
        val mapped = cropRectOnBitmap(rect)
        val cropped = PhotoCropper.crop(bitmap, mapped)
        val croppedStrokes = mosaicStrokes.map { it.cropped(rect) }
        return copy(
            bitmap = cropped,
            filteredBitmap = null,
            mosaicBitmap = null,
            mosaicStrokes = croppedStrokes,
            fitInside = true,
            userScale = 1f,
            offsetX = 0f,
            offsetY = 0f,
        ).rebuildLooks()
    }

    private fun cropRectOnBitmap(rect: CropRect): CropRect {
        val display = displayBitmap
        if (display.width == bitmap.width && display.height == bitmap.height) return rect
        val scaleX = bitmap.width.toFloat() / display.width.coerceAtLeast(1)
        val scaleY = bitmap.height.toFloat() / display.height.coerceAtLeast(1)
        return CropRect(
            left = rect.left * scaleX,
            top = rect.top * scaleY,
            right = rect.right * scaleX,
            bottom = rect.bottom * scaleY,
        )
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

    private fun rebuildLooks(): CollagePhoto {
        recycleFiltered()
        recycleMosaic()
        return copy(
            filteredBitmap = processBitmap(bitmap, filter, adjust),
            mosaicBitmap = null,
        ).withBakedMosaic()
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
        val processed = filteredBitmap ?: return
        if (processed !== bitmap && !processed.isRecycled) processed.recycle()
    }

    private fun recycleMosaic() {
        val mosaic = mosaicBitmap ?: return
        if (mosaic !== bitmap && mosaic !== filteredBitmap && !mosaic.isRecycled) {
            mosaic.recycle()
        }
    }

    companion object {
        fun processBitmap(source: Bitmap, filter: PhotoFilter, adjust: PhotoAdjust): Bitmap? {
            if (filter == PhotoFilter.NONE && adjust.isIdentity) return null
            val filtered = if (filter == PhotoFilter.NONE) {
                source
            } else {
                PhotoFilterEngine.apply(source, filter)
            }
            if (adjust.isIdentity) {
                return if (filtered === source) source.copy(Bitmap.Config.ARGB_8888, false) else filtered
            }
            val adjusted = PhotoAdjustEngine.apply(filtered, adjust)
            if (filtered !== source && filtered !== adjusted && !filtered.isRecycled) {
                filtered.recycle()
            }
            return adjusted
        }
    }
}
