package tech.honghu.image_collage.collage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CropGeometryTest {
    @Test
    fun freeInitialRectIsCenteredSquare() {
        val rect = CropGeometry.initialRect(1000f, 800f, CropAspectRatio.FREE)
        assertEquals(640f, rect.width, 0.01f)
        assertEquals(640f, rect.height, 0.01f)
        assertEquals(180f, rect.left, 0.01f)
        assertEquals(80f, rect.top, 0.01f)
    }

    @Test
    fun squareRatioUsesLargestCenteredRect() {
        val rect = CropGeometry.initialRect(1200f, 800f, CropAspectRatio.RATIO_1_1)
        assertEquals(800f, rect.width, 0.01f)
        assertEquals(800f, rect.height, 0.01f)
        assertEquals(200f, rect.left, 0.01f)
        assertEquals(0f, rect.top, 0.01f)
    }

    @Test
    fun wideRatioFitsInsidePortraitImage() {
        val rect = CropGeometry.initialRect(900f, 1600f, CropAspectRatio.RATIO_16_9)
        assertEquals(900f, rect.width, 0.01f)
        assertEquals(506.25f, rect.height, 0.01f)
        assertEquals(0f, rect.left, 0.01f)
        assertTrue(rect.top > 0f)
    }

    @Test
    fun moveKeepsRectInsideImage() {
        val start = CropRect(100f, 100f, 300f, 300f)
        val moved = CropGeometry.move(start, -180f, 900f, 500f, 500f)
        assertEquals(0f, moved.left, 0.01f)
        assertEquals(300f, moved.top, 0.01f)
        assertEquals(500f, moved.bottom, 0.01f)
        assertEquals(200f, moved.width, 0.01f)
    }

    @Test
    fun freeResizeHonorsMinimumSize() {
        val start = CropRect(50f, 50f, 200f, 200f)
        val resized = CropGeometry.resize(
            rect = start,
            handle = CropHandle.LEFT,
            dx = 180f,
            dy = 0f,
            imageWidth = 400f,
            imageHeight = 400f,
            ratio = CropAspectRatio.FREE,
        )
        assertEquals(CropGeometry.MIN_SIZE_PX, resized.width, 0.01f)
        assertEquals(200f, resized.right, 0.01f)
    }

    @Test
    fun lockedResizeKeepsAspectRatio() {
        val start = CropGeometry.initialRect(1000f, 1000f, CropAspectRatio.RATIO_4_3)
        val resized = CropGeometry.resize(
            rect = start,
            handle = CropHandle.RIGHT,
            dx = -120f,
            dy = 0f,
            imageWidth = 1000f,
            imageHeight = 1000f,
            ratio = CropAspectRatio.RATIO_4_3,
        )
        assertEquals(4f / 3f, resized.width / resized.height, 0.01f)
        assertTrue(resized.width < start.width)
    }

    @Test
    fun hitTestFindsCornerAndInside() {
        val rect = CropRect(100f, 80f, 300f, 280f)
        assertEquals(CropHandle.TOP_LEFT, CropGeometry.hitTest(rect, 102f, 78f, 10f))
        assertEquals(CropHandle.MOVE, CropGeometry.hitTest(rect, 200f, 180f, 10f))
        assertEquals(CropHandle.NONE, CropGeometry.hitTest(rect, 20f, 20f, 10f))
    }
}
