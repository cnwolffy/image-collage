package tech.honghu.image_collage.collage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun twoPhotosOnlyShowTwoSlotTemplates() {
        val templates = CollageTemplate.availableFor(2)

        assertTrue(templates.isNotEmpty())
        assertTrue(templates.all { it.slotCount == 2 })
        assertTrue(templates.contains(CollageTemplate.TWO_COLUMNS))
        assertTrue(templates.contains(CollageTemplate.TWO_ROWS))
        assertTrue(templates.contains(CollageTemplate.TWO_COLUMNS_WIDE_LEFT))
        assertTrue(templates.contains(CollageTemplate.TWO_ROWS_TALL_TOP))
        assertTrue(templates.contains(CollageTemplate.TWO_COLUMNS_WIDE_RIGHT))
        assertTrue(templates.contains(CollageTemplate.TWO_ROWS_DIAGONAL))
        assertTrue(templates.contains(CollageTemplate.TWO_COLUMNS_DIAGONAL))
        assertFalse(templates.any { it.slotCount != 2 })
        assertEquals("左右均分", CollageTemplate.TWO_COLUMNS.label)
        assertEquals("上下均分", CollageTemplate.TWO_ROWS.label)
        assertEquals("左宽右窄", CollageTemplate.TWO_COLUMNS_WIDE_LEFT.label)
        assertEquals("左窄右宽", CollageTemplate.TWO_COLUMNS_WIDE_RIGHT.label)
        assertEquals("上高下矮", CollageTemplate.TWO_ROWS_TALL_TOP.label)
        assertEquals("上矮下高", CollageTemplate.TWO_ROWS_TALL_BOTTOM.label)
        assertEquals("横向斜切", CollageTemplate.TWO_ROWS_DIAGONAL.label)
        assertEquals("纵向斜切", CollageTemplate.TWO_COLUMNS_DIAGONAL.label)
        assertEquals("左宽右窄 3:1", CollageTemplate.TWO_COLUMNS_WIDER_LEFT.label)
        assertEquals("上高下矮 3:1", CollageTemplate.TWO_ROWS_TALLER_TOP.label)
    }

    @Test
    fun threeAndFourPhotosHideTwoSlotTemplates() {
        assertTrue(CollageTemplate.availableFor(3).all { it.slotCount == 3 })
        assertTrue(CollageTemplate.availableFor(4).all { it.slotCount == 4 })
        assertEquals(CollageTemplate.TWO_COLUMNS, CollageTemplate.resolve(2, CollageTemplate.THREE_LEFT))
        assertEquals(CollageTemplate.THREE_LEFT, CollageTemplate.resolve(3, CollageTemplate.FOUR_GRID))
    }

    @Test
    fun threePhotosFollowDocsTemplateOrder() {
        val templates = CollageTemplate.availableFor(3)
        assertEquals(
            listOf(
                CollageTemplate.THREE_LEFT,
                CollageTemplate.THREE_RIGHT,
                CollageTemplate.THREE_TOP,
                CollageTemplate.THREE_ROWS,
                CollageTemplate.THREE_COLUMNS,
                CollageTemplate.THREE_ROWS_THIN_TOP,
                CollageTemplate.THREE_LEFT_SMALL_TOP,
                CollageTemplate.THREE_Y_SPLIT,
                CollageTemplate.THREE_ROWS_DIAGONAL,
                CollageTemplate.THREE_TOP_DIAGONAL,
                CollageTemplate.THREE_ROWS_DIAGONAL_REVERSE,
            ),
            templates,
        )
        assertTrue(templates.all { it.painterId != 0 && it.cells.size == 3 })
        assertEquals(CollageTemplate.THREE_LEFT, CollageTemplate.defaultFor(3))
    }

    @Test
    fun fourPhotosFollowDocsTemplateOrder() {
        val templates = CollageTemplate.availableFor(4)
        assertEquals(
            listOf(
                CollageTemplate.FOUR_GRID,
                CollageTemplate.FOUR_COLUMNS,
                CollageTemplate.FOUR_ROWS,
                CollageTemplate.FOUR_OFFSET_GRID,
                CollageTemplate.FOUR_OFFSET_COLUMNS,
                CollageTemplate.FOUR_TOP_THREE,
                CollageTemplate.FOUR_BOTTOM_THREE,
                CollageTemplate.FOUR_LEFT,
                CollageTemplate.FOUR_RIGHT,
                CollageTemplate.FOUR_TOP_SPLIT,
                CollageTemplate.FOUR_BOTTOM_BAR,
                CollageTemplate.FOUR_GRID_DIAGONAL,
                CollageTemplate.FOUR_DIAGONAL_COLUMNS,
                CollageTemplate.FOUR_LARGE_CORNER,
                CollageTemplate.FOUR_BANNER_MIDDLE,
                CollageTemplate.FOUR_SMALL_CORNER,
                CollageTemplate.FOUR_LEFT_DIAGONAL,
                CollageTemplate.FOUR_ROWS_DIAGONAL,
            ),
            templates,
        )
        assertTrue(templates.all { it.painterId != 0 && it.cells.size == 4 })
        assertEquals(CollageTemplate.FOUR_GRID, CollageTemplate.defaultFor(4))
    }

    @Test
    fun fivePhotosFollowDocsTemplateOrder() {
        val templates = CollageTemplate.availableFor(5)
        assertEquals(
            listOf(
                CollageTemplate.FIVE_MIXED,
                CollageTemplate.FIVE_TOP_TWO,
                CollageTemplate.FIVE_LEFT_TWO,
                CollageTemplate.FIVE_RIGHT_FOUR,
                CollageTemplate.FIVE_BOTTOM_THREE,
                CollageTemplate.FIVE_RIGHT_SPLIT,
                CollageTemplate.FIVE_LEFT_COLUMN,
                CollageTemplate.FIVE_MIDDLE_BAR,
                CollageTemplate.FIVE_LEFT_SPLIT,
                CollageTemplate.FIVE_BOTTOM_FULL,
                CollageTemplate.FIVE_CENTER_BAR,
                CollageTemplate.FIVE_TOP_FULL,
                CollageTemplate.FIVE_STAGGERED,
                CollageTemplate.FIVE_DIAGONAL_ROWS,
                CollageTemplate.FIVE_DIAGONAL_SPLIT,
            ),
            templates,
        )
        assertTrue(templates.all { it.painterId != 0 && it.cells.size == 5 && it.slotCount == 5 })
        assertEquals(CollageTemplate.FIVE_MIXED, CollageTemplate.defaultFor(5))
        assertEquals(CollageTemplate.FIVE_MIXED, CollageTemplate.resolve(5, CollageTemplate.FOUR_GRID))
    }

    @Test
    fun sixPhotosFollowDocsTemplateOrder() {
        val templates = CollageTemplate.availableFor(6)
        assertEquals(
            listOf(
                CollageTemplate.SIX_GRID,
                CollageTemplate.SIX_MIXED,
                CollageTemplate.SIX_TOP_THREE,
                CollageTemplate.SIX_LEFT_THREE,
                CollageTemplate.SIX_LARGE_CORNER,
                CollageTemplate.SIX_ROWS,
                CollageTemplate.SIX_NARROW_LEFT,
                CollageTemplate.SIX_STAGGERED,
                CollageTemplate.SIX_PROGRESSIVE,
                CollageTemplate.SIX_GRID_DIAGONAL,
                CollageTemplate.SIX_MOSAIC_DIAGONAL,
            ),
            templates,
        )
        assertTrue(templates.all { it.painterId != 0 && it.cells.size == 6 && it.slotCount == 6 })
        assertEquals(CollageTemplate.SIX_GRID, CollageTemplate.defaultFor(6))
        assertEquals(CollageTemplate.SIX_GRID, CollageTemplate.resolve(6, CollageTemplate.FIVE_MIXED))
        assertEquals(CollageTemplate.SIX_GRID, CollageTemplate.resolve(6, CollageTemplate.FOUR_GRID))
    }

    @Test
    fun sevenPhotosFollowDocsTemplateOrder() {
        val templates = CollageTemplate.availableFor(7)
        assertEquals(
            listOf(
                CollageTemplate.SEVEN_LEFT_TALL,
                CollageTemplate.SEVEN_MIXED,
                CollageTemplate.SEVEN_LEFT_THREE,
                CollageTemplate.SEVEN_BANDS,
                CollageTemplate.SEVEN_BOTTOM_FULL,
                CollageTemplate.SEVEN_DIAGONAL,
                CollageTemplate.SEVEN_RIGHT_FOUR,
                CollageTemplate.SEVEN_MIDDLE_BAR,
                CollageTemplate.SEVEN_RIGHT_ALIGN,
            ),
            templates,
        )
        assertTrue(templates.all { it.painterId != 0 && it.cells.size == 7 && it.slotCount == 7 })
        assertEquals(CollageTemplate.SEVEN_LEFT_TALL, CollageTemplate.defaultFor(7))
        assertEquals(CollageTemplate.SEVEN_LEFT_TALL, CollageTemplate.resolve(7, CollageTemplate.SIX_GRID))
        assertEquals(CollageTemplate.SEVEN_LEFT_TALL, CollageTemplate.resolve(7, CollageTemplate.FOUR_GRID))
    }

    @Test
    fun eightPhotosFollowDocsTemplateOrder() {
        val templates = CollageTemplate.availableFor(8)
        assertEquals(
            listOf(
                CollageTemplate.EIGHT_SIDE_STACKS,
                CollageTemplate.EIGHT_MIXED,
                CollageTemplate.EIGHT_TOP_SMALL,
                CollageTemplate.EIGHT_BANDS,
                CollageTemplate.EIGHT_ROWS,
                CollageTemplate.EIGHT_MIDDLE_SPAN,
                CollageTemplate.EIGHT_CENTER_PAIR,
                CollageTemplate.EIGHT_BARS,
                CollageTemplate.EIGHT_TOP_TWO,
                CollageTemplate.EIGHT_COLUMNS_SPLIT,
                CollageTemplate.EIGHT_ALTERNATE,
                CollageTemplate.EIGHT_RIGHT_STACK,
                CollageTemplate.EIGHT_DIAGONAL,
            ),
            templates,
        )
        assertTrue(templates.all { it.painterId != 0 && it.cells.size == 8 && it.slotCount == 8 })
        assertEquals(CollageTemplate.EIGHT_SIDE_STACKS, CollageTemplate.defaultFor(8))
        assertEquals(CollageTemplate.EIGHT_SIDE_STACKS, CollageTemplate.resolve(8, CollageTemplate.SEVEN_LEFT_TALL))
        assertEquals(CollageTemplate.EIGHT_SIDE_STACKS, CollageTemplate.resolve(8, CollageTemplate.FOUR_GRID))
    }

    @Test
    fun ninePhotosFollowDocsTemplateOrder() {
        val templates = CollageTemplate.availableFor(9)
        assertEquals(
            listOf(
                CollageTemplate.NINE_MIXED,
                CollageTemplate.NINE_GRID,
                CollageTemplate.NINE_FRAME,
                CollageTemplate.NINE_DIAGONAL,
                CollageTemplate.NINE_BANDS,
                CollageTemplate.NINE_LEFT_TALL,
                CollageTemplate.NINE_CENTER,
                CollageTemplate.NINE_TOP_SPLIT,
                CollageTemplate.NINE_ROWS,
                CollageTemplate.NINE_LEFT_COLUMN,
            ),
            templates,
        )
        assertTrue(templates.all { it.painterId != 0 && it.cells.size == 9 && it.slotCount == 9 })
        assertEquals(CollageTemplate.NINE_MIXED, CollageTemplate.defaultFor(9))
        assertEquals(CollageTemplate.NINE_MIXED, CollageTemplate.resolve(9, CollageTemplate.EIGHT_SIDE_STACKS))
        assertEquals(CollageTemplate.NINE_MIXED, CollageTemplate.resolve(9, CollageTemplate.FOUR_GRID))
    }

    @Test
    fun selectedCellShowsResizeHandlesOnSharedEdges() {
        val handles = resizeHandles(CollageTemplate.TWO_COLUMNS.cells, 0)

        assertEquals(1, handles.size)
        assertEquals(ResizeAxis.Horizontal, handles[0].axis)
        assertEquals(0.5f, handles[0].x, 0.001f)
        assertEquals(0.5f, handles[0].y, 0.001f)
    }

    @Test
    fun draggingSharedDividerResizesBothCells() {
        val moved = moveResizeHandle(
            cells = CollageTemplate.TWO_COLUMNS.cells,
            cellIndex = 0,
            edgeIndex = 1,
            deltaX = 0.1f,
            deltaY = 0f,
        )

        assertEquals(0.6f, moved[0].points[1].x, 0.001f)
        assertEquals(0.6f, moved[0].points[2].x, 0.001f)
        assertEquals(0.6f, moved[1].points[0].x, 0.001f)
        assertEquals(0.6f, moved[1].points[3].x, 0.001f)
    }

    @Test
    fun draggingTopSplitOnlyMovesConnectedBottomCells() {
        val moved = moveResizeHandle(
            cells = CollageTemplate.THREE_TOP.cells,
            cellIndex = 1,
            edgeIndex = 1,
            deltaX = 0.1f,
            deltaY = 0f,
        )

        assertEquals(0.6f, moved[1].points[1].x, 0.001f)
        assertEquals(0.6f, moved[2].points[0].x, 0.001f)
        assertEquals(1f, moved[0].points[1].x, 0.001f)
        assertEquals(0f, moved[0].points[0].x, 0.001f)
    }

    @Test
    fun resizeKeepsMinimumCellSpan() {
        val moved = moveResizeHandle(
            cells = CollageTemplate.TWO_COLUMNS.cells,
            cellIndex = 0,
            edgeIndex = 1,
            deltaX = 0.8f,
            deltaY = 0f,
        )

        assertEquals(0.92f, moved[0].points[1].x, 0.001f)
        assertTrue(moved[1].points[1].x - moved[1].points[0].x >= 0.08f - 0.001f)
    }

    @Test
    fun diagonalTemplatesKeepTwoSeparateCells() {
        val cells = layoutCollage(
            canvasWidth = 1000f,
            canvasHeight = 1000f,
            cells = CollageTemplate.TWO_ROWS_DIAGONAL.cells,
            outerFraction = 0.02f,
            innerFraction = 0.02f,
        )

        assertEquals(2, cells.size)
        assertTrue(cells.all { it.width > 0f && it.height > 0f })
        assertTrue(cells[0].contains(500f, 200f))
        assertTrue(cells[1].contains(500f, 800f))
        assertFalse(cells[0].contains(500f, 800f))
        assertFalse(cells[1].contains(500f, 200f))
    }
}
