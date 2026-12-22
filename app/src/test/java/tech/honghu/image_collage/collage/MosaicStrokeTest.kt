package tech.honghu.image_collage.collage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MosaicStrokeTest {
    @Test
    fun defaultBrushIsMiddleSize() {
        assertEquals(MosaicBrushSize.M, MosaicBrushSize.strip[MosaicBrushSize.DEFAULT_INDEX])
        assertEquals(5, MosaicBrushSize.strip.size)
    }

    @Test
    fun eraserIsWiderThanLargestBrush() {
        val density = 2f
        val brush = MosaicGeometry.brushViewWidth(MosaicBrushSize.XL, eraser = false, density = density)
        val eraser = MosaicGeometry.brushViewWidth(MosaicBrushSize.XL, eraser = true, density = density)
        assertTrue(eraser > brush)
    }

    @Test
    fun blockSizeTracksDisplayScale() {
        assertEquals(48, MosaicGeometry.blockSizeForImage(blockViewPx = 24f, displayScale = 0.5f))
        assertEquals(12, MosaicGeometry.blockSizeForImage(blockViewPx = 24f, displayScale = 2f))
    }

    @Test
    fun cropShiftsStrokeIntoCroppedImage() {
        val stroke = MosaicStroke(
            points = listOf(MosaicPoint(120f, 80f), MosaicPoint(160f, 90f)),
            width = 20f,
            eraser = false,
        )
        val cropped = stroke.cropped(CropRect(100f, 50f, 300f, 250f))
        assertEquals(20f, cropped.points[0].x, 0.01f)
        assertEquals(30f, cropped.points[0].y, 0.01f)
        assertEquals(60f, cropped.points[1].x, 0.01f)
        assertEquals(40f, cropped.points[1].y, 0.01f)
        assertEquals(20f, cropped.width, 0.01f)
    }

    @Test
    fun rotateClockwiseMovesPointToNewOrigin() {
        val stroke = MosaicStroke(
            points = listOf(MosaicPoint(10f, 20f)),
            width = 8f,
            eraser = true,
        )
        val rotated = stroke.rotatedClockwise(imageWidth = 100f, imageHeight = 200f)
        assertEquals(180f, rotated.points[0].x, 0.01f)
        assertEquals(10f, rotated.points[0].y, 0.01f)
        assertTrue(rotated.eraser)
    }

    @Test
    fun scaleKeepsStrokeProportions() {
        val stroke = MosaicStroke(
            points = listOf(MosaicPoint(10f, 20f)),
            width = 8f,
            eraser = false,
        )
        val scaled = stroke.scaled(0.5f)
        assertEquals(5f, scaled.points[0].x, 0.01f)
        assertEquals(10f, scaled.points[0].y, 0.01f)
        assertEquals(4f, scaled.width, 0.01f)
    }
}
