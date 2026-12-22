package tech.honghu.image_collage.collage

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoFlipTest {
    @Test
    fun horizontalFlipMirrorsXAndRect() {
        val point = PhotoFlip.mapPoint(20f, 10f, 100f, 80f, flipHorizontal = true, flipVertical = false)
        assertEquals(80f, point.first, 0.01f)
        assertEquals(10f, point.second, 0.01f)

        val rect = PhotoFlip.mapRect(
            rect = CropRect(10f, 15f, 40f, 55f),
            width = 100f,
            height = 80f,
            flipHorizontal = true,
            flipVertical = false,
        )
        assertEquals(60f, rect.left, 0.01f)
        assertEquals(90f, rect.right, 0.01f)
        assertEquals(15f, rect.top, 0.01f)
        assertEquals(55f, rect.bottom, 0.01f)
    }

    @Test
    fun verticalFlipMirrorsYAndDragDelta() {
        val point = PhotoFlip.mapPoint(20f, 10f, 100f, 80f, flipHorizontal = false, flipVertical = true)
        assertEquals(20f, point.first, 0.01f)
        assertEquals(70f, point.second, 0.01f)

        val delta = PhotoFlip.mapDelta(6f, -4f, flipHorizontal = true, flipVertical = true)
        assertEquals(-6f, delta.first, 0.01f)
        assertEquals(4f, delta.second, 0.01f)
    }
}
