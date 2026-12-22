package tech.honghu.image_collage.collage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DoodleStrokeTest {
    @Test
    fun defaultBrushIsThirdSize() {
        assertEquals(2, DoodleGeometry.DEFAULT_SIZE_INDEX)
        assertEquals(8f, DoodleGeometry.widthDp(DoodleGeometry.DEFAULT_SIZE_INDEX), 0.01f)
    }

    @Test
    fun eraserHidesSmallSizesAndBrushHidesLargest() {
        assertEquals(2..5, DoodleGeometry.visibleSizeIndices(DoodleTool.ERASER))
        assertEquals(0..4, DoodleGeometry.visibleSizeIndices(DoodleTool.BRUSH))
        assertEquals(2, DoodleGeometry.sizeIndexForTool(DoodleTool.ERASER, 0))
        assertEquals(2, DoodleGeometry.sizeIndexForTool(DoodleTool.BRUSH, 5))
    }

    @Test
    fun eraserStrokeUsesZeroColor() {
        val stroke = DoodleStroke(
            points = listOf(DoodlePoint(0.2f, 0.3f)),
            color = 0,
            widthDp = 8f,
        )
        assertTrue(stroke.eraser)
    }
}
