package tech.honghu.image_collage.collage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CollageLayoutTest {
    @Test
    fun fourGridKeepsGapBetweenCells() {
        val cells = layoutCollage(
            canvasWidth = 1000f,
            canvasHeight = 1000f,
            cells = CollageTemplate.FOUR_GRID.cells,
            outerFraction = 0.02f,
            innerFraction = 0.02f,
        )

        assertEquals(4, cells.size)
        assertEquals(20f, cells[0].left, 0.01f)
        assertEquals(20f, cells[0].top, 0.01f)
        assertEquals(980f, cells[1].right, 0.01f)
        assertEquals(20f, cells[1].left - cells[0].right, 0.01f)
        assertEquals(20f, cells[2].top - cells[0].bottom, 0.01f)
        assertTrue(cells.all { it.width > 0f && it.height > 0f })
    }

    @Test
    fun zeroSpacingFillsCanvas() {
        val cells = layoutCollage(
            canvasWidth = 800f,
            canvasHeight = 800f,
            cells = CollageTemplate.TWO_COLUMNS.cells,
            outerFraction = 0f,
            innerFraction = 0f,
        )

        assertEquals(0f, cells[0].left, 0.01f)
        assertEquals(800f, cells[1].right, 0.01f)
        assertEquals(cells[0].right, cells[1].left, 0.01f)
    }

    @Test
    fun portraitCanvasKeepsRatioBounds() {
        val cells = layoutCollage(
            canvasWidth = 900f,
            canvasHeight = 1600f,
            cells = CollageTemplate.TWO_ROWS.cells,
            outerFraction = 0f,
            innerFraction = 0f,
        )

        assertEquals(900f, cells[0].right, 0.01f)
        assertEquals(1600f, cells[1].bottom, 0.01f)
        assertEquals(800f, cells[0].bottom, 0.01f)
    }
}
