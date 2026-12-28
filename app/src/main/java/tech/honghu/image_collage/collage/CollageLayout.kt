package tech.honghu.image_collage.collage

import tech.honghu.image_collage.R
import kotlin.math.abs
import kotlin.math.hypot

data class NormPoint(
    val x: Float,
    val y: Float,
)

data class NormCell(
    val points: List<NormPoint>,
) {
    companion object {
        fun rect(left: Float, top: Float, right: Float, bottom: Float): NormCell = NormCell(
            listOf(
                NormPoint(left, top),
                NormPoint(right, top),
                NormPoint(right, bottom),
                NormPoint(left, bottom),
            ),
        )

        fun polygon(vararg points: Pair<Float, Float>): NormCell =
            NormCell(points.map { NormPoint(it.first, it.second) })
    }
}

data class LayoutPoint(
    val x: Float,
    val y: Float,
)

data class LayoutCell(
    val points: List<LayoutPoint>,
) {
    val left: Float get() = points.minOf { it.x }
    val top: Float get() = points.minOf { it.y }
    val right: Float get() = points.maxOf { it.x }
    val bottom: Float get() = points.maxOf { it.y }
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val isAxisAlignedRect: Boolean
        get() {
            if (points.size != 4) return false
            val uniqueX = points.map { (it.x * 10f).toInt() }.toSet()
            val uniqueY = points.map { (it.y * 10f).toInt() }.toSet()
            return uniqueX.size == 2 && uniqueY.size == 2
        }

    fun contains(x: Float, y: Float): Boolean {
        if (points.size < 3) return false
        var inside = false
        var j = points.lastIndex
        for (i in points.indices) {
            val pi = points[i]
            val pj = points[j]
            val intersect = ((pi.y > y) != (pj.y > y)) &&
                (x < (pj.x - pi.x) * (y - pi.y) / ((pj.y - pi.y).takeIf { abs(it) > 0.0001f } ?: 0.0001f) + pi.x)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }
}

enum class CollageRatio(
    val label: String,
    val width: Float,
    val height: Float,
) {
    A4("A4", 210f, 297f),
    RATIO_1_1("1:1", 1f, 1f),
    RATIO_3_4("3:4", 3f, 4f),
    RATIO_4_3("4:3", 4f, 3f),
    RATIO_4_5("4:5", 4f, 5f),
    RATIO_5_4("5:4", 5f, 4f),
    RATIO_9_16("9:16", 9f, 16f),
    RATIO_16_9("16:9", 16f, 9f),
    RATIO_2_3("2:3", 2f, 3f),
    RATIO_3_2("3:2", 3f, 2f);

    val aspect: Float get() = width / height
}

enum class CollageTemplate(
    val label: String,
    val slotCount: Int,
    val cells: List<NormCell>,
    var painterId: Int
) {
    SINGLE(
        label = "单图",
        slotCount = 1,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f, 1f),
        ),
        painterId = 0,
    ),
    TWO_COLUMNS(
        label = "左右均分",
        slotCount = 2,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.5f, 1f),
            NormCell.rect(0.5f, 0f, 1f, 1f),
        ),
        painterId =  R.mipmap.two_columns
    ),
    TWO_ROWS(
        label = "上下均分",
        slotCount = 2,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f, 0.5f),
            NormCell.rect(0f, 0.5f, 1f, 1f),
        ),
        painterId =  R.mipmap.two_rows
    ),
    TWO_COLUMNS_WIDE_LEFT(
        label = "左宽右窄",
        slotCount = 2,
        cells = listOf(
            NormCell.rect(0f, 0f, 2f / 3f, 1f),
            NormCell.rect(2f / 3f, 0f, 1f, 1f),
        ),
        painterId =  R.mipmap.two_columns_wide_left
    ),
    TWO_ROWS_TALL_TOP(
        label = "上高下矮",
        slotCount = 2,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f, 2f / 3f),
            NormCell.rect(0f, 2f / 3f, 1f, 1f),
        ),
        painterId =  R.mipmap.two_rows_tall_top
    ),
    TWO_COLUMNS_WIDE_RIGHT(
        label = "左窄右宽",
        slotCount = 2,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f / 3f, 1f),
            NormCell.rect(1f / 3f, 0f, 1f, 1f),
        ),
        painterId =  R.mipmap.two_columns_wide_right
    ),
    TWO_ROWS_DIAGONAL(
        label = "横向斜切",
        slotCount = 2,
        cells = listOf(
            NormCell.polygon(0f to 0f, 1f to 0f, 1f to 0.42f, 0f to 0.58f),
            NormCell.polygon(0f to 0.58f, 1f to 0.42f, 1f to 1f, 0f to 1f),
        ),
        painterId =  R.mipmap.two_rows_diagonal
    ),
    TWO_COLUMNS_DIAGONAL(
        label = "纵向斜切",
        slotCount = 2,
        cells = listOf(
            NormCell.polygon(0f to 0f, 0.42f to 0f, 0.58f to 1f, 0f to 1f),
            NormCell.polygon(0.42f to 0f, 1f to 0f, 1f to 1f, 0.58f to 1f),
        ),
        painterId =  R.mipmap.two_columns_diagonal
    ),
    TWO_ROWS_TALL_BOTTOM(
        label = "上矮下高",
        slotCount = 2,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f, 1f / 3f),
            NormCell.rect(0f, 1f / 3f, 1f, 1f),
        ),
        painterId =  R.mipmap.two_rows_tall_bottom
    ),
    TWO_COLUMNS_WIDER_LEFT(
        label = "左宽右窄 3:1",
        slotCount = 2,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.75f, 1f),
            NormCell.rect(0.75f, 0f, 1f, 1f),
        ),
        painterId =  R.mipmap.two_columns_wider_left
    ),
    TWO_ROWS_TALLER_TOP(
        label = "上高下矮 3:1",
        slotCount = 2,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f, 0.75f),
            NormCell.rect(0f, 0.75f, 1f, 1f),
        ),
        painterId =  R.mipmap.two_rows_taller_top
    ),
    TWO_COLUMNS_WIDER_RIGHT(
        label = "左窄右宽 1:3",
        slotCount = 2,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.25f, 1f),
            NormCell.rect(0.25f, 0f, 1f, 1f),
        ),
        painterId =  R.mipmap.two_columns_wider_right
    ),
    TWO_ROWS_TALLER_BOTTOM(
        label = "上矮下高 1:3",
        slotCount = 2,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f, 0.25f),
            NormCell.rect(0f, 0.25f, 1f, 1f),
        ),
        painterId =  R.mipmap.two_rows_taller_bottom
    ),




    THREE_LEFT(
        label = "左双右大",
        slotCount = 3,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.5f, 0.5f),
            NormCell.rect(0f, 0.5f, 0.5f, 1f),
            NormCell.rect(0.5f, 0f, 1f, 1f),
        ),
        painterId = R.mipmap.three_left
    ),
    THREE_RIGHT(
        label = "左大右双",
        slotCount = 3,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.5f, 1f),
            NormCell.rect(0.5f, 0f, 1f, 0.5f),
            NormCell.rect(0.5f, 0.5f, 1f, 1f),
        ),
        painterId = R.mipmap.three_right
    ),
    THREE_TOP(
        label = "上大下双",
        slotCount = 3,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f, 0.5f),
            NormCell.rect(0f, 0.5f, 0.5f, 1f),
            NormCell.rect(0.5f, 0.5f, 1f, 1f),
        ),
        painterId = R.mipmap.three_top
    ),
    THREE_ROWS(
        label = "三行均分",
        slotCount = 3,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f, 1f / 3f),
            NormCell.rect(0f, 1f / 3f, 1f, 2f / 3f),
            NormCell.rect(0f, 2f / 3f, 1f, 1f),
        ),
        painterId = R.mipmap.three_rows
    ),
    THREE_COLUMNS(
        label = "三列均分",
        slotCount = 3,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f / 3f, 1f),
            NormCell.rect(1f / 3f, 0f, 2f / 3f, 1f),
            NormCell.rect(2f / 3f, 0f, 1f, 1f),
        ),
        painterId = R.mipmap.three_columns
    ),
    THREE_ROWS_THIN_TOP(
        label = "上窄三行",
        slotCount = 3,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f, 0.23f),
            NormCell.rect(0f, 0.23f, 1f, 0.61f),
            NormCell.rect(0f, 0.61f, 1f, 1f),
        ),
        painterId = R.mipmap.three_rows_thin_top
    ),
    THREE_LEFT_SMALL_TOP(
        label = "左上小右大",
        slotCount = 3,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.5f, 0.29f),
            NormCell.rect(0f, 0.29f, 0.5f, 1f),
            NormCell.rect(0.5f, 0f, 1f, 1f),
        ),
        painterId = R.mipmap.three_left_small_top
    ),
    THREE_Y_SPLIT(
        label = "三向斜切",
        slotCount = 3,
        cells = listOf(
            NormCell.polygon(0f to 0f, 0.41f to 0f, 0.51f to 0.53f, 0f to 0.72f),
            NormCell.polygon(0.41f to 0f, 1f to 0f, 1f to 0.60f, 0.51f to 0.53f),
            NormCell.polygon(0f to 0.72f, 0.51f to 0.53f, 1f to 0.60f, 1f to 1f, 0f to 1f),
        ),
        painterId = R.mipmap.three_y_split
    ),
    THREE_ROWS_DIAGONAL(
        label = "斜升三行",
        slotCount = 3,
        cells = listOf(
            NormCell.polygon(0f to 0f, 1f to 0f, 1f to 0.26f, 0f to 0.36f),
            NormCell.polygon(0f to 0.36f, 1f to 0.26f, 1f to 0.62f, 0f to 0.73f),
            NormCell.polygon(0f to 0.73f, 1f to 0.62f, 1f to 1f, 0f to 1f),
        ),
        painterId = R.mipmap.three_rows_diagonal
    ),
    THREE_TOP_DIAGONAL(
        label = "上斜下双",
        slotCount = 3,
        cells = listOf(
            NormCell.polygon(0f to 0f, 1f to 0f, 1f to 0.45f, 0f to 0.56f),
            NormCell.polygon(0f to 0.56f, 0.5f to 0.50f, 0.5f to 1f, 0f to 1f),
            NormCell.polygon(0.5f to 0.50f, 1f to 0.45f, 1f to 1f, 0.5f to 1f),
        ),
        painterId = R.mipmap.three_top_diagonal
    ),
    THREE_ROWS_DIAGONAL_REVERSE(
        label = "斜降三行",
        slotCount = 3,
        cells = listOf(
            NormCell.polygon(0f to 0f, 1f to 0f, 1f to 0.37f, 0f to 0.26f),
            NormCell.polygon(0f to 0.26f, 1f to 0.37f, 1f to 0.62f, 0f to 0.73f),
            NormCell.polygon(0f to 0.73f, 1f to 0.62f, 1f to 1f, 0f to 1f),
        ),
        painterId = R.mipmap.three_rows_diagonal_reverse
    ),
    FOUR_GRID(
        label = "四宫格",
        slotCount = 4,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.5f, 0.5f),
            NormCell.rect(0.5f, 0f, 1f, 0.5f),
            NormCell.rect(0f, 0.5f, 0.5f, 1f),
            NormCell.rect(0.5f, 0.5f, 1f, 1f),
        ),
        painterId = R.mipmap.four_grid
    ),
    FOUR_COLUMNS(
        label = "四列均分",
        slotCount = 4,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.25f, 1f),
            NormCell.rect(0.25f, 0f, 0.5f, 1f),
            NormCell.rect(0.5f, 0f, 0.75f, 1f),
            NormCell.rect(0.75f, 0f, 1f, 1f),
        ),
        painterId = R.mipmap.four_columns
    ),
    FOUR_ROWS(
        label = "四行均分",
        slotCount = 4,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f, 0.25f),
            NormCell.rect(0f, 0.25f, 1f, 0.5f),
            NormCell.rect(0f, 0.5f, 1f, 0.75f),
            NormCell.rect(0f, 0.75f, 1f, 1f),
        ),
        painterId = R.mipmap.four_rows
    ),
    FOUR_OFFSET_GRID(
        label = "错位四宫格",
        slotCount = 4,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.63f, 0.5f),
            NormCell.rect(0.63f, 0f, 1f, 0.5f),
            NormCell.rect(0f, 0.5f, 0.37f, 1f),
            NormCell.rect(0.37f, 0.5f, 1f, 1f),
        ),
        painterId = R.mipmap.four_offset_grid
    ),
    FOUR_OFFSET_COLUMNS(
        label = "错位双列",
        slotCount = 4,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.5f, 0.63f),
            NormCell.rect(0f, 0.63f, 0.5f, 1f),
            NormCell.rect(0.5f, 0f, 1f, 0.37f),
            NormCell.rect(0.5f, 0.37f, 1f, 1f),
        ),
        painterId = R.mipmap.four_offset_columns
    ),
    FOUR_TOP_THREE(
        label = "上三下一",
        slotCount = 4,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f / 3f, 0.39f),
            NormCell.rect(1f / 3f, 0f, 2f / 3f, 0.39f),
            NormCell.rect(2f / 3f, 0f, 1f, 0.39f),
            NormCell.rect(0f, 0.39f, 1f, 1f),
        ),
        painterId = R.mipmap.four_top_three
    ),
    FOUR_BOTTOM_THREE(
        label = "上一下三",
        slotCount = 4,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f, 0.61f),
            NormCell.rect(0f, 0.61f, 1f / 3f, 1f),
            NormCell.rect(1f / 3f, 0.61f, 2f / 3f, 1f),
            NormCell.rect(2f / 3f, 0.61f, 1f, 1f),
        ),
        painterId = R.mipmap.four_bottom_three
    ),
    FOUR_LEFT(
        label = "左大右三",
        slotCount = 4,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.5f, 1f),
            NormCell.rect(0.5f, 0f, 1f, 1f / 3f),
            NormCell.rect(0.5f, 1f / 3f, 1f, 2f / 3f),
            NormCell.rect(0.5f, 2f / 3f, 1f, 1f),
        ),
        painterId = R.mipmap.four_left
    ),
    FOUR_RIGHT(
        label = "左三右大",
        slotCount = 4,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.5f, 1f / 3f),
            NormCell.rect(0f, 1f / 3f, 0.5f, 2f / 3f),
            NormCell.rect(0f, 2f / 3f, 0.5f, 1f),
            NormCell.rect(0.5f, 0f, 1f, 1f),
        ),
        painterId = R.mipmap.four_right
    ),
    FOUR_TOP_SPLIT(
        label = "上一下二右大",
        slotCount = 4,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f, 0.38f),
            NormCell.rect(0f, 0.38f, 0.39f, 0.69f),
            NormCell.rect(0f, 0.69f, 0.39f, 1f),
            NormCell.rect(0.39f, 0.38f, 1f, 1f),
        ),
        painterId = R.mipmap.four_top_split
    ),
    FOUR_BOTTOM_BAR(
        label = "上二右双下一",
        slotCount = 4,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.61f, 0.63f),
            NormCell.rect(0.61f, 0f, 1f, 0.31f),
            NormCell.rect(0.61f, 0.31f, 1f, 0.63f),
            NormCell.rect(0f, 0.63f, 1f, 1f),
        ),
        painterId = R.mipmap.four_bottom_bar
    ),
    FOUR_GRID_DIAGONAL(
        label = "斜切四宫格",
        slotCount = 4,
        cells = listOf(
            NormCell.polygon(0f to 0f, 0.41f to 0f, 0.50f to 0.50f, 0f to 0.55f),
            NormCell.polygon(0.41f to 0f, 1f to 0f, 1f to 0.45f, 0.50f to 0.50f),
            NormCell.polygon(0f to 0.55f, 0.50f to 0.50f, 0.59f to 1f, 0f to 1f),
            NormCell.polygon(0.50f to 0.50f, 1f to 0.45f, 1f to 1f, 0.59f to 1f),
        ),
        painterId = R.mipmap.four_grid_diagonal
    ),
    FOUR_DIAGONAL_COLUMNS(
        label = "斜切双列",
        slotCount = 4,
        cells = listOf(
            NormCell.polygon(0f to 0f, 0.59f to 0f, 0.54f to 0.27f, 0f to 0.27f),
            NormCell.polygon(0.59f to 0f, 1f to 0f, 1f to 0.70f, 0.46f to 0.70f),
            NormCell.polygon(0f to 0.27f, 0.54f to 0.27f, 0.41f to 1f, 0f to 1f),
            NormCell.polygon(0.46f to 0.70f, 1f to 0.70f, 1f to 1f, 0.41f to 1f),
        ),
        painterId = R.mipmap.four_diagonal_columns
    ),
    FOUR_LARGE_CORNER(
        label = "左上大右下小",
        slotCount = 4,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.76f, 0.76f),
            NormCell.rect(0.76f, 0f, 1f, 0.76f),
            NormCell.rect(0f, 0.76f, 0.76f, 1f),
            NormCell.rect(0.76f, 0.76f, 1f, 1f),
        ),
        painterId = R.mipmap.four_large_corner
    ),
    FOUR_BANNER_MIDDLE(
        label = "上下窄中间双",
        slotCount = 4,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f, 0.24f),
            NormCell.rect(0f, 0.24f, 0.5f, 0.77f),
            NormCell.rect(0.5f, 0.24f, 1f, 0.77f),
            NormCell.rect(0f, 0.77f, 1f, 1f),
        ),
        painterId = R.mipmap.four_banner_middle
    ),
    FOUR_SMALL_CORNER(
        label = "左上小四宫格",
        slotCount = 4,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.25f, 0.25f),
            NormCell.rect(0.25f, 0f, 1f, 0.25f),
            NormCell.rect(0f, 0.25f, 0.25f, 1f),
            NormCell.rect(0.25f, 0.25f, 1f, 1f),
        ),
        painterId = R.mipmap.four_small_corner
    ),
    FOUR_LEFT_DIAGONAL(
        label = "左斜右三",
        slotCount = 4,
        cells = listOf(
            NormCell.polygon(0f to 0f, 0.59f to 0f, 0.41f to 1f, 0f to 1f),
            NormCell.polygon(0.59f to 0f, 1f to 0f, 1f to 0.34f, 0.53f to 0.34f),
            NormCell.polygon(0.53f to 0.34f, 1f to 0.34f, 1f to 0.68f, 0.47f to 0.68f),
            NormCell.polygon(0.47f to 0.68f, 1f to 0.68f, 1f to 1f, 0.41f to 1f),
        ),
        painterId = R.mipmap.four_left_diagonal
    ),
    FOUR_ROWS_DIAGONAL(
        label = "斜切四行",
        slotCount = 4,
        cells = listOf(
            NormCell.polygon(0f to 0f, 1f to 0f, 1f to 0.23f, 0f to 0.16f),
            NormCell.polygon(0f to 0.16f, 1f to 0.23f, 1f to 0.46f, 0f to 0.54f),
            NormCell.polygon(0f to 0.54f, 1f to 0.46f, 1f to 0.83f, 0f to 0.77f),
            NormCell.polygon(0f to 0.77f, 1f to 0.83f, 1f to 1f, 0f to 1f),
        ),
        painterId = R.mipmap.four_rows_diagonal
    ),
    FIVE_MIXED(
        label = "上宽右高",
        slotCount = 5,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.751f, 0.246f),
            NormCell.rect(0.751f, 0f, 1f, 0.759f),
            NormCell.rect(0f, 0.246f, 0.278f, 1f),
            NormCell.rect(0.278f, 0.246f, 0.751f, 0.759f),
            NormCell.rect(0.278f, 0.759f, 1f, 1f),
        ),
        painterId = R.mipmap.five_mixed
    ),
    FIVE_TOP_TWO(
        label = "上二下三",
        slotCount = 5,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.5f, 0.534f),
            NormCell.rect(0.5f, 0f, 1f, 0.534f),
            NormCell.rect(0f, 0.534f, 0.325f, 1f),
            NormCell.rect(0.325f, 0.534f, 0.669f, 1f),
            NormCell.rect(0.669f, 0.534f, 1f, 1f),
        ),
        painterId = R.mipmap.five_top_two
    ),
    FIVE_LEFT_TWO(
        label = "左二右三",
        slotCount = 5,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.429f, 0.505f),
            NormCell.rect(0.429f, 0f, 1f, 0.331f),
            NormCell.rect(0.429f, 0.331f, 1f, 0.675f),
            NormCell.rect(0f, 0.505f, 0.429f, 1f),
            NormCell.rect(0.429f, 0.675f, 1f, 1f),
        ),
        painterId = R.mipmap.five_left_two
    ),
    FIVE_RIGHT_FOUR(
        label = "左大右四",
        slotCount = 5,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.704f, 1f),
            NormCell.rect(0.704f, 0f, 1f, 0.241f),
            NormCell.rect(0.704f, 0.241f, 1f, 0.505f),
            NormCell.rect(0.704f, 0.505f, 1f, 0.765f),
            NormCell.rect(0.704f, 0.765f, 1f, 1f),
        ),
        painterId = R.mipmap.five_right_four
    ),
    FIVE_BOTTOM_THREE(
        label = "上二下三右齐",
        slotCount = 5,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.693f, 0.685f),
            NormCell.rect(0.693f, 0f, 1f, 0.685f),
            NormCell.rect(0f, 0.685f, 0.339f, 1f),
            NormCell.rect(0.339f, 0.685f, 0.693f, 1f),
            NormCell.rect(0.693f, 0.685f, 1f, 1f),
        ),
        painterId = R.mipmap.five_bottom_three
    ),
    FIVE_RIGHT_SPLIT(
        label = "左大右双下二",
        slotCount = 5,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.614f, 0.675f),
            NormCell.rect(0.614f, 0f, 1f, 0.331f),
            NormCell.rect(0.614f, 0.331f, 1f, 0.675f),
            NormCell.rect(0f, 0.675f, 0.333f, 1f),
            NormCell.rect(0.333f, 0.675f, 1f, 1f),
        ),
        painterId = R.mipmap.five_right_split
    ),
    FIVE_LEFT_COLUMN(
        label = "左一右四",
        slotCount = 5,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.333f, 1f),
            NormCell.rect(0.333f, 0f, 0.698f, 0.516f),
            NormCell.rect(0.698f, 0f, 1f, 0.516f),
            NormCell.rect(0.333f, 0.516f, 0.698f, 1f),
            NormCell.rect(0.698f, 0.516f, 1f, 1f),
        ),
        painterId = R.mipmap.five_left_column
    ),
    FIVE_MIDDLE_BAR(
        label = "中通上下双",
        slotCount = 5,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.495f, 0.333f),
            NormCell.rect(0.495f, 0f, 1f, 0.333f),
            NormCell.rect(0f, 0.333f, 1f, 0.698f),
            NormCell.rect(0f, 0.698f, 0.484f, 1f),
            NormCell.rect(0.484f, 0.698f, 1f, 1f),
        ),
        painterId = R.mipmap.five_middle_bar
    ),
    FIVE_LEFT_SPLIT(
        label = "左双右上双下大",
        slotCount = 5,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.325f, 0.667f),
            NormCell.rect(0.325f, 0f, 0.669f, 0.386f),
            NormCell.rect(0.669f, 0f, 1f, 0.386f),
            NormCell.rect(0.325f, 0.386f, 1f, 1f),
            NormCell.rect(0f, 0.667f, 0.325f, 1f),
        ),
        painterId = R.mipmap.five_left_split
    ),
    FIVE_BOTTOM_FULL(
        label = "上四下一",
        slotCount = 5,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.516f, 0.302f),
            NormCell.rect(0.516f, 0f, 1f, 0.302f),
            NormCell.rect(0f, 0.302f, 0.516f, 0.667f),
            NormCell.rect(0.516f, 0.302f, 1f, 0.667f),
            NormCell.rect(0f, 0.667f, 1f, 1f),
        ),
        painterId = R.mipmap.five_bottom_full
    ),
    FIVE_CENTER_BAR(
        label = "中通上左下右",
        slotCount = 5,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.315f, 0.333f),
            NormCell.rect(0.315f, 0f, 1f, 0.333f),
            NormCell.rect(0f, 0.333f, 1f, 0.698f),
            NormCell.rect(0f, 0.698f, 0.685f, 1f),
            NormCell.rect(0.685f, 0.698f, 1f, 1f),
        ),
        painterId = R.mipmap.five_center_bar
    ),
    FIVE_TOP_FULL(
        label = "上一下四",
        slotCount = 5,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f, 0.333f),
            NormCell.rect(0f, 0.333f, 0.484f, 0.698f),
            NormCell.rect(0.484f, 0.333f, 1f, 0.698f),
            NormCell.rect(0f, 0.698f, 0.484f, 1f),
            NormCell.rect(0.484f, 0.698f, 1f, 1f),
        ),
        painterId = R.mipmap.five_top_full
    ),
    FIVE_STAGGERED(
        label = "上下错位",
        slotCount = 5,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f, 0.333f),
            NormCell.rect(0f, 0.333f, 0.320f, 0.677f),
            NormCell.rect(0.320f, 0.333f, 1f, 0.677f),
            NormCell.rect(0f, 0.677f, 0.685f, 1f),
            NormCell.rect(0.685f, 0.677f, 1f, 1f),
        ),
        painterId = R.mipmap.five_staggered
    ),
    FIVE_DIAGONAL_ROWS(
        label = "斜切三列",
        slotCount = 5,
        cells = listOf(
            NormCell.polygon(0f to 0f, 1f to 0f, 1f to 0.270f, 0f to 0.344f),
            NormCell.polygon(0f to 0.344f, 0.321f to 0.320f, 0.385f to 0.718f, 0f to 0.693f),
            NormCell.polygon(0.321f to 0.320f, 0.723f to 0.290f, 0.687f to 0.737f, 0.385f to 0.718f),
            NormCell.polygon(0.723f to 0.290f, 1f to 0.270f, 1f to 0.757f, 0.687f to 0.737f),
            NormCell.polygon(0f to 0.693f, 0.385f to 0.718f, 0.687f to 0.737f, 1f to 0.757f, 1f to 1f, 0f to 1f),
        ),
        painterId = R.mipmap.five_diagonal_rows
    ),
    FIVE_DIAGONAL_SPLIT(
        label = "斜切上下",
        slotCount = 5,
        cells = listOf(
            NormCell.polygon(0f to 0f, 0.568f to 0f, 0.531f to 0.270f, 0f to 0.270f),
            NormCell.polygon(0.568f to 0f, 1f to 0f, 1f to 0.302f, 0.526f to 0.302f),
            NormCell.polygon(0f to 0.270f, 0.531f to 0.270f, 0.472f to 0.693f, 0f to 0.693f),
            NormCell.polygon(0.526f to 0.302f, 1f to 0.302f, 1f to 0.757f, 0.463f to 0.757f),
            NormCell.polygon(0f to 0.693f, 0.472f to 0.693f, 0.463f to 0.757f, 1f to 0.757f, 1f to 1f, 0f to 1f),
        ),
        painterId = R.mipmap.five_diagonal_split
    ),
    SIX_GRID(
        label = "三列两行",
        slotCount = 6,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f / 3f, 0.5f),
            NormCell.rect(1f / 3f, 0f, 2f / 3f, 0.5f),
            NormCell.rect(2f / 3f, 0f, 1f, 0.5f),
            NormCell.rect(0f, 0.5f, 1f / 3f, 1f),
            NormCell.rect(1f / 3f, 0.5f, 2f / 3f, 1f),
            NormCell.rect(2f / 3f, 0.5f, 1f, 1f),
        ),
        painterId = R.mipmap.six_grid
    ),
    SIX_MIXED(
        label = "对角双大",
        slotCount = 6,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.495f, 0.640f),
            NormCell.rect(0.495f, 0f, 0.765f, 0.365f),
            NormCell.rect(0.765f, 0f, 1f, 0.365f),
            NormCell.rect(0f, 0.640f, 0.246f, 1f),
            NormCell.rect(0.246f, 0.640f, 0.495f, 1f),
            NormCell.rect(0.495f, 0.365f, 1f, 1f),
        ),
        painterId = R.mipmap.six_mixed
    ),
    SIX_TOP_THREE(
        label = "上三左高",
        slotCount = 6,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.331f, 0.317f),
            NormCell.rect(0.331f, 0f, 0.675f, 0.317f),
            NormCell.rect(0.675f, 0f, 1f, 0.317f),
            NormCell.rect(0f, 0.317f, 0.331f, 1f),
            NormCell.rect(0.331f, 0.317f, 1f, 0.667f),
            NormCell.rect(0.331f, 0.667f, 1f, 1f),
        ),
        painterId = R.mipmap.six_top_three
    ),
    SIX_LEFT_THREE(
        label = "左三右三",
        slotCount = 6,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.317f, 0.325f),
            NormCell.rect(0.317f, 0f, 1f, 0.569f),
            NormCell.rect(0f, 0.325f, 0.317f, 0.669f),
            NormCell.rect(0f, 0.669f, 0.317f, 1f),
            NormCell.rect(0.317f, 0.569f, 0.672f, 1f),
            NormCell.rect(0.672f, 0.569f, 1f, 1f),
        ),
        painterId = R.mipmap.six_left_three
    ),
    SIX_LARGE_CORNER(
        label = "左上大下三",
        slotCount = 6,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.667f, 0.675f),
            NormCell.rect(0.667f, 0f, 1f, 0.331f),
            NormCell.rect(0.667f, 0.331f, 1f, 0.675f),
            NormCell.rect(0f, 0.675f, 0.333f, 1f),
            NormCell.rect(0.333f, 0.675f, 0.667f, 1f),
            NormCell.rect(0.667f, 0.675f, 1f, 1f),
        ),
        painterId = R.mipmap.six_large_corner
    ),
    SIX_ROWS(
        label = "两列三行",
        slotCount = 6,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.5f, 1f / 3f),
            NormCell.rect(0.5f, 0f, 1f, 1f / 3f),
            NormCell.rect(0f, 1f / 3f, 0.5f, 2f / 3f),
            NormCell.rect(0.5f, 1f / 3f, 1f, 2f / 3f),
            NormCell.rect(0f, 2f / 3f, 0.5f, 1f),
            NormCell.rect(0.5f, 2f / 3f, 1f, 1f),
        ),
        painterId = R.mipmap.six_rows
    ),
    SIX_NARROW_LEFT(
        label = "左窄三行",
        slotCount = 6,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.333f, 1f / 3f),
            NormCell.rect(0.333f, 0f, 1f, 1f / 3f),
            NormCell.rect(0f, 1f / 3f, 0.333f, 2f / 3f),
            NormCell.rect(0.333f, 1f / 3f, 1f, 2f / 3f),
            NormCell.rect(0f, 2f / 3f, 0.333f, 1f),
            NormCell.rect(0.333f, 2f / 3f, 1f, 1f),
        ),
        painterId = R.mipmap.six_narrow_left
    ),
    SIX_STAGGERED(
        label = "交错三行",
        slotCount = 6,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.683f, 1f / 3f),
            NormCell.rect(0.683f, 0f, 1f, 1f / 3f),
            NormCell.rect(0f, 1f / 3f, 0.344f, 2f / 3f),
            NormCell.rect(0.344f, 1f / 3f, 1f, 2f / 3f),
            NormCell.rect(0f, 2f / 3f, 0.688f, 1f),
            NormCell.rect(0.688f, 2f / 3f, 1f, 1f),
        ),
        painterId = R.mipmap.six_staggered
    ),
    SIX_PROGRESSIVE(
        label = "渐宽三行",
        slotCount = 6,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.339f, 1f / 3f),
            NormCell.rect(0.339f, 0f, 1f, 1f / 3f),
            NormCell.rect(0f, 1f / 3f, 0.508f, 2f / 3f),
            NormCell.rect(0.508f, 1f / 3f, 1f, 2f / 3f),
            NormCell.rect(0f, 2f / 3f, 0.683f, 1f),
            NormCell.rect(0.683f, 2f / 3f, 1f, 1f),
        ),
        painterId = R.mipmap.six_progressive
    ),
    SIX_GRID_DIAGONAL(
        label = "斜切六宫",
        slotCount = 6,
        cells = listOf(
            NormCell.polygon(0f to 0f, 0.542f to 0f, 0.511f to 0.339f, 0f to 0.299f),
            NormCell.polygon(0.542f to 0f, 1f to 0f, 1f to 0.299f, 0.511f to 0.339f),
            NormCell.polygon(0f to 0.299f, 0.511f to 0.339f, 0.537f to 0.674f, 0f to 0.717f),
            NormCell.polygon(0.511f to 0.339f, 1f to 0.299f, 1f to 0.712f, 0.537f to 0.674f),
            NormCell.polygon(0f to 0.717f, 0.537f to 0.674f, 0.511f to 1f, 0f to 1f),
            NormCell.polygon(0.537f to 0.674f, 1f to 0.712f, 1f to 1f, 0.511f to 1f),
        ),
        painterId = R.mipmap.six_grid_diagonal
    ),
    SIX_MOSAIC_DIAGONAL(
        label = "斜切拼贴",
        slotCount = 6,
        cells = listOf(
            NormCell.polygon(0f to 0f, 0.421f to 0f, 0.337f to 0.477f, 0f to 0.415f),
            NormCell.polygon(0.421f to 0f, 1f to 0f, 1f to 0.294f, 0.389f to 0.176f),
            NormCell.polygon(0f to 0.415f, 0.337f to 0.477f, 0.654f to 0.534f, 0.599f to 0.825f, 0f to 0.714f),
            NormCell.polygon(0.389f to 0.176f, 1f to 0.294f, 1f to 0.601f, 0.654f to 0.534f, 0.337f to 0.477f),
            NormCell.polygon(0f to 0.714f, 0.599f to 0.825f, 0.569f to 1f, 0f to 1f),
            NormCell.polygon(0.654f to 0.534f, 1f to 0.601f, 1f to 1f, 0.569f to 1f, 0.599f to 0.825f),
        ),
        painterId = R.mipmap.six_mosaic_diagonal
    ),
    SEVEN_LEFT_TALL(
        label = "左高右六",
        slotCount = 7,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.241f, 1f),
            NormCell.rect(0.241f, 0f, 0.495f, 0.487f),
            NormCell.rect(0.495f, 0f, 0.759f, 0.487f),
            NormCell.rect(0.759f, 0f, 1f, 0.487f),
            NormCell.rect(0.241f, 0.487f, 0.495f, 1f),
            NormCell.rect(0.495f, 0.487f, 0.759f, 1f),
            NormCell.rect(0.759f, 0.487f, 1f, 1f),
        ),
        painterId = R.mipmap.seven_left_tall
    ),
    SEVEN_MIXED(
        label = "上二中二下三",
        slotCount = 7,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.373f, 0.333f),
            NormCell.rect(0.373f, 0f, 1f, 0.333f),
            NormCell.rect(0f, 0.333f, 0.505f, 0.683f),
            NormCell.rect(0.505f, 0.333f, 1f, 0.683f),
            NormCell.rect(0f, 0.683f, 0.331f, 1f),
            NormCell.rect(0.331f, 0.683f, 0.685f, 1f),
            NormCell.rect(0.685f, 0.683f, 1f, 1f),
        ),
        painterId = R.mipmap.seven_mixed
    ),
    SEVEN_LEFT_THREE(
        label = "左三右四",
        slotCount = 7,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.333f, 0.325f),
            NormCell.rect(0.333f, 0f, 0.735f, 0.553f),
            NormCell.rect(0.735f, 0f, 1f, 0.553f),
            NormCell.rect(0f, 0.325f, 0.333f, 0.669f),
            NormCell.rect(0f, 0.669f, 0.333f, 1f),
            NormCell.rect(0.333f, 0.553f, 0.598f, 1f),
            NormCell.rect(0.598f, 0.553f, 1f, 1f),
        ),
        painterId = R.mipmap.seven_left_three
    ),
    SEVEN_BANDS(
        label = "上二中三下二",
        slotCount = 7,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.315f, 0.331f),
            NormCell.rect(0.315f, 0f, 1f, 0.331f),
            NormCell.rect(0f, 0.331f, 0.315f, 0.680f),
            NormCell.rect(0.315f, 0.331f, 0.659f, 0.680f),
            NormCell.rect(0.659f, 0.331f, 1f, 0.680f),
            NormCell.rect(0f, 0.680f, 0.659f, 1f),
            NormCell.rect(0.659f, 0.680f, 1f, 1f),
        ),
        painterId = R.mipmap.seven_bands
    ),
    SEVEN_BOTTOM_FULL(
        label = "上六下一",
        slotCount = 7,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f / 3f, 1f / 3f),
            NormCell.rect(1f / 3f, 0f, 2f / 3f, 1f / 3f),
            NormCell.rect(2f / 3f, 0f, 1f, 1f / 3f),
            NormCell.rect(0f, 1f / 3f, 1f / 3f, 2f / 3f),
            NormCell.rect(1f / 3f, 1f / 3f, 2f / 3f, 2f / 3f),
            NormCell.rect(2f / 3f, 1f / 3f, 1f, 2f / 3f),
            NormCell.rect(0f, 2f / 3f, 1f, 1f),
        ),
        painterId = R.mipmap.seven_bottom_full
    ),
    SEVEN_DIAGONAL(
        label = "斜切二三二",
        slotCount = 7,
        cells = listOf(
            NormCell.polygon(0f to 0f, 0.537f to 0f, 0.477f to 0.332f, 0f to 0.310f),
            NormCell.polygon(0.537f to 0f, 1f to 0f, 1f to 0.357f, 0.477f to 0.332f),
            NormCell.polygon(0f to 0.310f, 0.267f to 0.322f, 0.327f to 0.684f, 0f to 0.701f),
            NormCell.polygon(0.267f to 0.322f, 0.750f to 0.345f, 0.697f to 0.664f, 0.327f to 0.684f),
            NormCell.polygon(0.750f to 0.345f, 1f to 0.357f, 1f to 0.648f, 0.697f to 0.664f),
            NormCell.polygon(0f to 0.701f, 0.576f to 0.671f, 0.516f to 1f, 0f to 1f),
            NormCell.polygon(0.576f to 0.671f, 1f to 0.648f, 1f to 1f, 0.516f to 1f),
        ),
        painterId = R.mipmap.seven_diagonal
    ),
    SEVEN_RIGHT_FOUR(
        label = "左三右四叠",
        slotCount = 7,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.667f, 0.325f),
            NormCell.rect(0.667f, 0f, 1f, 0.235f),
            NormCell.rect(0.667f, 0.235f, 1f, 0.500f),
            NormCell.rect(0f, 0.325f, 0.667f, 0.669f),
            NormCell.rect(0.667f, 0.500f, 1f, 0.754f),
            NormCell.rect(0f, 0.669f, 0.667f, 1f),
            NormCell.rect(0.667f, 0.754f, 1f, 1f),
        ),
        painterId = R.mipmap.seven_right_four
    ),
    SEVEN_MIDDLE_BAR(
        label = "三通三",
        slotCount = 7,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f / 3f, 1f / 3f),
            NormCell.rect(1f / 3f, 0f, 2f / 3f, 1f / 3f),
            NormCell.rect(2f / 3f, 0f, 1f, 1f / 3f),
            NormCell.rect(0f, 1f / 3f, 1f, 2f / 3f),
            NormCell.rect(0f, 2f / 3f, 1f / 3f, 1f),
            NormCell.rect(1f / 3f, 2f / 3f, 2f / 3f, 1f),
            NormCell.rect(2f / 3f, 2f / 3f, 1f, 1f),
        ),
        painterId = R.mipmap.seven_middle_bar
    ),
    SEVEN_RIGHT_ALIGN(
        label = "右齐下三",
        slotCount = 7,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.669f, 0.333f),
            NormCell.rect(0.669f, 0f, 1f, 0.333f),
            NormCell.rect(0f, 0.333f, 0.669f, 0.667f),
            NormCell.rect(0.669f, 0.333f, 1f, 0.667f),
            NormCell.rect(0f, 0.667f, 0.325f, 1f),
            NormCell.rect(0.325f, 0.667f, 0.669f, 1f),
            NormCell.rect(0.669f, 0.667f, 1f, 1f),
        ),
        painterId = R.mipmap.seven_right_align
    ),
    EIGHT_SIDE_STACKS(
        label = "两侧三行",
        slotCount = 8,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.339f, 0.331f),
            NormCell.rect(0.339f, 0f, 0.683f, 0.495f),
            NormCell.rect(0.683f, 0f, 1f, 0.331f),
            NormCell.rect(0f, 0.331f, 0.339f, 0.680f),
            NormCell.rect(0.683f, 0.331f, 1f, 0.680f),
            NormCell.rect(0.339f, 0.495f, 0.683f, 1f),
            NormCell.rect(0f, 0.680f, 0.339f, 1f),
            NormCell.rect(0.683f, 0.680f, 1f, 1f),
        ),
        painterId = R.mipmap.eight_side_stacks
    ),
    EIGHT_MIXED(
        label = "错位八格",
        slotCount = 8,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.270f, 0.505f),
            NormCell.rect(0.270f, 0f, 0.524f, 0.505f),
            NormCell.rect(0.524f, 0f, 1f, 0.257f),
            NormCell.rect(0.524f, 0.257f, 1f, 0.505f),
            NormCell.rect(0f, 0.505f, 0.524f, 0.749f),
            NormCell.rect(0f, 0.749f, 0.524f, 1f),
            NormCell.rect(0.524f, 0.505f, 0.772f, 1f),
            NormCell.rect(0.772f, 0.505f, 1f, 1f),
        ),
        painterId = R.mipmap.eight_mixed
    ),
    EIGHT_TOP_SMALL(
        label = "上小下大",
        slotCount = 8,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.339f, 0.230f),
            NormCell.rect(0.339f, 0f, 0.683f, 0.230f),
            NormCell.rect(0.683f, 0f, 1f, 0.331f),
            NormCell.rect(0f, 0.230f, 0.339f, 0.495f),
            NormCell.rect(0.339f, 0.230f, 0.683f, 0.495f),
            NormCell.rect(0.683f, 0.331f, 1f, 0.680f),
            NormCell.rect(0f, 0.495f, 0.683f, 1f),
            NormCell.rect(0.683f, 0.680f, 1f, 1f),
        ),
        painterId = R.mipmap.eight_top_small
    ),
    EIGHT_BANDS(
        label = "三二二三",
        slotCount = 8,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f / 3f, 0.317f),
            NormCell.rect(1f / 3f, 0f, 2f / 3f, 0.317f),
            NormCell.rect(2f / 3f, 0f, 1f, 0.317f),
            NormCell.rect(0f, 0.317f, 0.495f, 0.661f),
            NormCell.rect(0.495f, 0.317f, 1f, 0.661f),
            NormCell.rect(0f, 0.661f, 1f / 3f, 1f),
            NormCell.rect(1f / 3f, 0.661f, 2f / 3f, 1f),
            NormCell.rect(2f / 3f, 0.661f, 1f, 1f),
        ),
        painterId = R.mipmap.eight_bands
    ),
    EIGHT_ROWS(
        label = "两列四行",
        slotCount = 8,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.5f, 0.25f),
            NormCell.rect(0.5f, 0f, 1f, 0.25f),
            NormCell.rect(0f, 0.25f, 0.5f, 0.5f),
            NormCell.rect(0.5f, 0.25f, 1f, 0.5f),
            NormCell.rect(0f, 0.5f, 0.5f, 0.75f),
            NormCell.rect(0.5f, 0.5f, 1f, 0.75f),
            NormCell.rect(0f, 0.75f, 0.5f, 1f),
            NormCell.rect(0.5f, 0.75f, 1f, 1f),
        ),
        painterId = R.mipmap.eight_rows
    ),
    EIGHT_MIDDLE_SPAN(
        label = "中宽八格",
        slotCount = 8,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f / 3f, 0.317f),
            NormCell.rect(1f / 3f, 0f, 2f / 3f, 0.317f),
            NormCell.rect(2f / 3f, 0f, 1f, 0.317f),
            NormCell.rect(0f, 0.317f, 2f / 3f, 0.661f),
            NormCell.rect(2f / 3f, 0.317f, 1f, 0.661f),
            NormCell.rect(0f, 0.661f, 1f / 3f, 1f),
            NormCell.rect(1f / 3f, 0.661f, 2f / 3f, 1f),
            NormCell.rect(2f / 3f, 0.661f, 1f, 1f),
        ),
        painterId = R.mipmap.eight_middle_span
    ),
    EIGHT_CENTER_PAIR(
        label = "上三下三",
        slotCount = 8,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.508f, 0.241f),
            NormCell.rect(0.508f, 0f, 0.762f, 0.241f),
            NormCell.rect(0.762f, 0f, 1f, 0.241f),
            NormCell.rect(0f, 0.241f, 0.508f, 0.743f),
            NormCell.rect(0.508f, 0.241f, 1f, 0.743f),
            NormCell.rect(0f, 0.743f, 0.249f, 1f),
            NormCell.rect(0.249f, 0.743f, 0.508f, 1f),
            NormCell.rect(0.508f, 0.743f, 1f, 1f),
        ),
        painterId = R.mipmap.eight_center_pair
    ),
    EIGHT_BARS(
        label = "双通八格",
        slotCount = 8,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.307f, 0.241f),
            NormCell.rect(0.307f, 0f, 0.646f, 0.241f),
            NormCell.rect(0.646f, 0f, 1f, 0.241f),
            NormCell.rect(0f, 0.241f, 1f, 0.495f),
            NormCell.rect(0f, 0.495f, 1f, 0.743f),
            NormCell.rect(0f, 0.743f, 0.307f, 1f),
            NormCell.rect(0.307f, 0.743f, 0.646f, 1f),
            NormCell.rect(0.646f, 0.743f, 1f, 1f),
        ),
        painterId = R.mipmap.eight_bars
    ),
    EIGHT_TOP_TWO(
        label = "上二下六",
        slotCount = 8,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.680f, 0.492f),
            NormCell.rect(0.680f, 0f, 1f, 0.492f),
            NormCell.rect(0f, 0.492f, 0.331f, 0.751f),
            NormCell.rect(0.331f, 0.492f, 0.680f, 0.751f),
            NormCell.rect(0.680f, 0.492f, 1f, 0.751f),
            NormCell.rect(0f, 0.751f, 0.331f, 1f),
            NormCell.rect(0.331f, 0.751f, 0.680f, 1f),
            NormCell.rect(0.680f, 0.751f, 1f, 1f),
        ),
        painterId = R.mipmap.eight_top_two
    ),
    EIGHT_COLUMNS_SPLIT(
        label = "四列错分",
        slotCount = 8,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.241f, 0.693f),
            NormCell.rect(0.241f, 0f, 0.495f, 0.354f),
            NormCell.rect(0.495f, 0f, 0.743f, 0.693f),
            NormCell.rect(0.743f, 0f, 1f, 0.354f),
            NormCell.rect(0.241f, 0.354f, 0.495f, 1f),
            NormCell.rect(0.743f, 0.354f, 1f, 1f),
            NormCell.rect(0f, 0.693f, 0.241f, 1f),
            NormCell.rect(0.495f, 0.693f, 0.743f, 1f),
        ),
        painterId = R.mipmap.eight_columns_split
    ),
    EIGHT_ALTERNATE(
        label = "交错四行",
        slotCount = 8,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.307f, 0.241f),
            NormCell.rect(0.307f, 0f, 1f, 0.241f),
            NormCell.rect(0f, 0.241f, 0.646f, 0.495f),
            NormCell.rect(0.646f, 0.241f, 1f, 0.495f),
            NormCell.rect(0f, 0.495f, 0.307f, 0.743f),
            NormCell.rect(0.307f, 0.495f, 1f, 0.743f),
            NormCell.rect(0f, 0.743f, 0.646f, 1f),
            NormCell.rect(0.646f, 0.743f, 1f, 1f),
        ),
        painterId = R.mipmap.eight_alternate
    ),
    EIGHT_RIGHT_STACK(
        label = "右叠下三",
        slotCount = 8,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.667f, 0.368f),
            NormCell.rect(0.667f, 0f, 1f, 0.241f),
            NormCell.rect(0.667f, 0.241f, 1f, 0.492f),
            NormCell.rect(0f, 0.368f, 0.667f, 0.743f),
            NormCell.rect(0.667f, 0.492f, 1f, 0.743f),
            NormCell.rect(0f, 0.743f, 0.317f, 1f),
            NormCell.rect(0.317f, 0.743f, 0.667f, 1f),
            NormCell.rect(0.667f, 0.743f, 1f, 1f),
        ),
        painterId = R.mipmap.eight_right_stack
    ),
    EIGHT_DIAGONAL(
        label = "斜切八宫",
        slotCount = 8,
        cells = listOf(
            NormCell.polygon(0f to 0f, 0.399f to 0f, 0.444f to 0.231f, 0f to 0.270f),
            NormCell.polygon(0.399f to 0f, 1f to 0f, 1f to 0.183f, 0.444f to 0.231f),
            NormCell.polygon(0f to 0.270f, 0.444f to 0.231f, 0.495f to 0.502f, 0f to 0.458f),
            NormCell.polygon(0.444f to 0.231f, 1f to 0.183f, 1f to 0.548f, 0.495f to 0.502f),
            NormCell.polygon(0f to 0.458f, 0.495f to 0.502f, 0.548f to 0.779f, 0f to 0.828f),
            NormCell.polygon(0.495f to 0.502f, 1f to 0.548f, 1f to 0.738f, 0.548f to 0.779f),
            NormCell.polygon(0f to 0.828f, 0.548f to 0.779f, 0.590f to 1f, 0f to 1f),
            NormCell.polygon(0.548f to 0.779f, 1f to 0.738f, 1f to 1f, 0.590f to 1f),
        ),
        painterId = R.mipmap.eight_diagonal
    ),
    NINE_MIXED(
        label = "中心大图",
        slotCount = 9,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.389f, 0.235f),
            NormCell.rect(0.389f, 0f, 0.759f, 0.235f),
            NormCell.rect(0.759f, 0f, 1f, 0.410f),
            NormCell.rect(0f, 0.235f, 0.246f, 0.606f),
            NormCell.rect(0.246f, 0.235f, 0.759f, 0.778f),
            NormCell.rect(0.759f, 0.410f, 1f, 0.778f),
            NormCell.rect(0f, 0.606f, 0.246f, 1f),
            NormCell.rect(0.246f, 0.778f, 0.648f, 1f),
            NormCell.rect(0.648f, 0.778f, 1f, 1f),
        ),
        painterId = R.mipmap.nine_mixed
    ),
    NINE_GRID(
        label = "九宫格",
        slotCount = 9,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f / 3f, 1f / 3f),
            NormCell.rect(1f / 3f, 0f, 2f / 3f, 1f / 3f),
            NormCell.rect(2f / 3f, 0f, 1f, 1f / 3f),
            NormCell.rect(0f, 1f / 3f, 1f / 3f, 2f / 3f),
            NormCell.rect(1f / 3f, 1f / 3f, 2f / 3f, 2f / 3f),
            NormCell.rect(2f / 3f, 1f / 3f, 1f, 2f / 3f),
            NormCell.rect(0f, 2f / 3f, 1f / 3f, 1f),
            NormCell.rect(1f / 3f, 2f / 3f, 2f / 3f, 1f),
            NormCell.rect(2f / 3f, 2f / 3f, 1f, 1f),
        ),
        painterId = R.mipmap.nine_grid
    ),
    NINE_FRAME(
        label = "回字九格",
        slotCount = 9,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.225f, 0.238f),
            NormCell.rect(0.225f, 0f, 0.770f, 0.238f),
            NormCell.rect(0.770f, 0f, 1f, 0.238f),
            NormCell.rect(0f, 0.238f, 0.225f, 0.762f),
            NormCell.rect(0.225f, 0.238f, 0.770f, 0.762f),
            NormCell.rect(0.770f, 0.238f, 1f, 0.762f),
            NormCell.rect(0f, 0.762f, 0.225f, 1f),
            NormCell.rect(0.225f, 0.762f, 0.770f, 1f),
            NormCell.rect(0.770f, 0.762f, 1f, 1f),
        ),
        painterId = R.mipmap.nine_frame
    ),
    NINE_DIAGONAL(
        label = "斜切九宫",
        slotCount = 9,
        cells = listOf(
            NormCell.polygon(0f to 0f, 0.262f to 0f, 0.313f to 0.354f, 0f to 0.394f),
            NormCell.polygon(0.262f to 0f, 0.608f to 0f, 0.652f to 0.311f, 0.313f to 0.354f),
            NormCell.polygon(0.608f to 0f, 1f to 0f, 1f to 0.267f, 0.652f to 0.311f),
            NormCell.polygon(0f to 0.394f, 0.313f to 0.354f, 0.360f to 0.684f, 0f to 0.728f),
            NormCell.polygon(0.313f to 0.354f, 0.652f to 0.311f, 0.698f to 0.642f, 0.360f to 0.684f),
            NormCell.polygon(0.652f to 0.311f, 1f to 0.267f, 1f to 0.606f, 0.698f to 0.642f),
            NormCell.polygon(0f to 0.728f, 0.360f to 0.684f, 0.405f to 1f, 0f to 1f),
            NormCell.polygon(0.360f to 0.684f, 0.698f to 0.642f, 0.749f to 1f, 0.405f to 1f),
            NormCell.polygon(0.698f to 0.642f, 1f to 0.606f, 1f to 1f, 0.749f to 1f),
        ),
        painterId = R.mipmap.nine_diagonal
    ),
    NINE_BANDS(
        label = "三二四",
        slotCount = 9,
        cells = listOf(
            NormCell.rect(0f, 0f, 1f / 3f, 0.331f),
            NormCell.rect(1f / 3f, 0f, 2f / 3f, 0.331f),
            NormCell.rect(2f / 3f, 0f, 1f, 0.331f),
            NormCell.rect(0f, 0.331f, 0.497f, 0.675f),
            NormCell.rect(0.497f, 0.331f, 1f, 0.675f),
            NormCell.rect(0f, 0.675f, 0.238f, 1f),
            NormCell.rect(0.238f, 0.675f, 0.497f, 1f),
            NormCell.rect(0.497f, 0.675f, 0.751f, 1f),
            NormCell.rect(0.751f, 0.675f, 1f, 1f),
        ),
        painterId = R.mipmap.nine_bands
    ),
    NINE_LEFT_TALL(
        label = "左高右六",
        slotCount = 9,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.249f, 0.675f),
            NormCell.rect(0.249f, 0f, 0.492f, 0.331f),
            NormCell.rect(0.492f, 0f, 0.757f, 0.331f),
            NormCell.rect(0.757f, 0f, 1f, 0.331f),
            NormCell.rect(0.249f, 0.331f, 0.492f, 0.675f),
            NormCell.rect(0.492f, 0.331f, 0.757f, 0.675f),
            NormCell.rect(0.757f, 0.331f, 1f, 0.675f),
            NormCell.rect(0f, 0.675f, 0.360f, 1f),
            NormCell.rect(0.360f, 0.675f, 1f, 1f),
        ),
        painterId = R.mipmap.nine_left_tall
    ),
    NINE_CENTER(
        label = "中大右三",
        slotCount = 9,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.497f, 0.235f),
            NormCell.rect(0.497f, 0f, 1f, 0.235f),
            NormCell.rect(0f, 0.235f, 0.672f, 0.759f),
            NormCell.rect(0.672f, 0.235f, 1f, 0.421f),
            NormCell.rect(0.672f, 0.421f, 1f, 0.585f),
            NormCell.rect(0.672f, 0.585f, 1f, 0.759f),
            NormCell.rect(0f, 0.759f, 0.328f, 1f),
            NormCell.rect(0.328f, 0.759f, 0.672f, 1f),
            NormCell.rect(0.672f, 0.759f, 1f, 1f),
        ),
        painterId = R.mipmap.nine_center
    ),
    NINE_TOP_SPLIT(
        label = "上大下六",
        slotCount = 9,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.667f, 0.484f),
            NormCell.rect(0.667f, 0f, 1f, 0.235f),
            NormCell.rect(0.667f, 0.235f, 1f, 0.484f),
            NormCell.rect(0f, 0.484f, 0.333f, 0.749f),
            NormCell.rect(0.333f, 0.484f, 0.667f, 0.749f),
            NormCell.rect(0.667f, 0.484f, 1f, 0.749f),
            NormCell.rect(0f, 0.749f, 0.333f, 1f),
            NormCell.rect(0.333f, 0.749f, 0.667f, 1f),
            NormCell.rect(0.667f, 0.749f, 1f, 1f),
        ),
        painterId = R.mipmap.nine_top_split
    ),
    NINE_ROWS(
        label = "上三下双",
        slotCount = 9,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.325f, 0.249f),
            NormCell.rect(0.325f, 0f, 0.669f, 0.249f),
            NormCell.rect(0.669f, 0f, 1f, 0.249f),
            NormCell.rect(0f, 0.249f, 0.516f, 0.492f),
            NormCell.rect(0.516f, 0.249f, 1f, 0.492f),
            NormCell.rect(0f, 0.492f, 0.516f, 0.757f),
            NormCell.rect(0.516f, 0.492f, 1f, 0.757f),
            NormCell.rect(0f, 0.757f, 0.516f, 1f),
            NormCell.rect(0.516f, 0.757f, 1f, 1f),
        ),
        painterId = R.mipmap.nine_rows
    ),
    NINE_LEFT_COLUMN(
        label = "左一右八",
        slotCount = 9,
        cells = listOf(
            NormCell.rect(0f, 0f, 0.201f, 1f),
            NormCell.rect(0.201f, 0f, 0.402f, 0.484f),
            NormCell.rect(0.402f, 0f, 0.614f, 0.484f),
            NormCell.rect(0.614f, 0f, 0.820f, 0.484f),
            NormCell.rect(0.820f, 0f, 1f, 0.484f),
            NormCell.rect(0.201f, 0.484f, 0.402f, 1f),
            NormCell.rect(0.402f, 0.484f, 0.614f, 1f),
            NormCell.rect(0.614f, 0.484f, 0.820f, 1f),
            NormCell.rect(0.820f, 0.484f, 1f, 1f),
        ),
        painterId = R.mipmap.nine_left_column
    );

    companion object {
        fun defaultFor(photoCount: Int): CollageTemplate = when {
            photoCount > 9 -> FOUR_GRID
            photoCount == 9 -> NINE_MIXED
            photoCount == 8 -> EIGHT_SIDE_STACKS
            photoCount == 7 -> SEVEN_LEFT_TALL
            photoCount == 6 -> SIX_GRID
            photoCount == 5 -> FIVE_MIXED
            photoCount == 4 -> FOUR_GRID
            photoCount == 3 -> THREE_LEFT
            photoCount == 1 -> SINGLE
            else -> TWO_COLUMNS
        }

        fun availableFor(photoCount: Int): List<CollageTemplate> {
            val exact = entries.filter { it.slotCount == photoCount }
            return exact.ifEmpty { entries.filter { photoCount >= it.slotCount } }
        }

        fun resolve(photoCount: Int, current: CollageTemplate): CollageTemplate =
            current.takeIf { it in availableFor(photoCount) } ?: defaultFor(photoCount)
    }
}

fun layoutCollage(
    canvasWidth: Float,
    canvasHeight: Float,
    cells: List<NormCell>,
    outerFraction: Float,
    innerFraction: Float,
): List<LayoutCell> {
    val shortSide = minOf(canvasWidth, canvasHeight)
    val outer = (outerFraction.coerceIn(0f, 0.12f) * shortSide).coerceAtMost(shortSide * 0.18f)
    val inner = (innerFraction.coerceIn(0f, 0.12f) * shortSide).coerceAtMost(shortSide * 0.18f)
    return cells.map { cell ->
        val canvasPoints = cell.points.map { point ->
            LayoutPoint(point.x * canvasWidth, point.y * canvasHeight)
        }
        LayoutCell(insetPolygon(canvasPoints, canvasWidth, canvasHeight, outer, inner))
    }
}

private fun insetPolygon(
    points: List<LayoutPoint>,
    canvasWidth: Float,
    canvasHeight: Float,
    outer: Float,
    inner: Float,
): List<LayoutPoint> {
    if (points.size < 3) return points
    val centroid = LayoutPoint(
        x = points.map { it.x }.average().toFloat(),
        y = points.map { it.y }.average().toFloat(),
    )
    val offsetLines = points.indices.map { index ->
        val start = points[index]
        val end = points[(index + 1) % points.size]
        val inset = if (edgeOnCanvasBoundary(start, end, canvasWidth, canvasHeight)) outer else inner / 2f
        offsetLine(start, end, inset, centroid)
    }
    return points.indices.map { index ->
        val previous = offsetLines[(index - 1 + offsetLines.size) % offsetLines.size]
        val current = offsetLines[index]
        intersectLines(previous, current) ?: LayoutPoint(
            x = ((previous.x2 + current.x1) / 2f).coerceIn(0f, canvasWidth),
            y = ((previous.y2 + current.y1) / 2f).coerceIn(0f, canvasHeight),
        )
    }.map { point ->
        LayoutPoint(
            x = point.x.coerceIn(0f, canvasWidth),
            y = point.y.coerceIn(0f, canvasHeight),
        )
    }.let { inset ->
        if (polygonArea(inset) < 1f) points else inset
    }
}

private data class OffsetLine(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
)

private fun edgeOnCanvasBoundary(
    start: LayoutPoint,
    end: LayoutPoint,
    canvasWidth: Float,
    canvasHeight: Float,
): Boolean {
    val epsilon = 0.75f
    val onLeft = abs(start.x) <= epsilon && abs(end.x) <= epsilon
    val onRight = abs(start.x - canvasWidth) <= epsilon && abs(end.x - canvasWidth) <= epsilon
    val onTop = abs(start.y) <= epsilon && abs(end.y) <= epsilon
    val onBottom = abs(start.y - canvasHeight) <= epsilon && abs(end.y - canvasHeight) <= epsilon
    return onLeft || onRight || onTop || onBottom
}

private fun offsetLine(
    start: LayoutPoint,
    end: LayoutPoint,
    distance: Float,
    centroid: LayoutPoint,
): OffsetLine {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val length = hypot(dx, dy).coerceAtLeast(0.0001f)
    var nx = -dy / length
    var ny = dx / length
    val midX = (start.x + end.x) / 2f
    val midY = (start.y + end.y) / 2f
    if ((centroid.x - midX) * nx + (centroid.y - midY) * ny < 0f) {
        nx = -nx
        ny = -ny
    }
    return OffsetLine(
        x1 = start.x + nx * distance,
        y1 = start.y + ny * distance,
        x2 = end.x + nx * distance,
        y2 = end.y + ny * distance,
    )
}

private fun intersectLines(first: OffsetLine, second: OffsetLine): LayoutPoint? {
    val d = (first.x1 - first.x2) * (second.y1 - second.y2) - (first.y1 - first.y2) * (second.x1 - second.x2)
    if (abs(d) < 0.0001f) return null
    val t = ((first.x1 - second.x1) * (second.y1 - second.y2) - (first.y1 - second.y1) * (second.x1 - second.x2)) / d
    return LayoutPoint(
        x = first.x1 + t * (first.x2 - first.x1),
        y = first.y1 + t * (first.y2 - first.y1),
    )
}

private fun polygonArea(points: List<LayoutPoint>): Float {
    if (points.size < 3) return 0f
    var area = 0f
    for (i in points.indices) {
        val current = points[i]
        val next = points[(i + 1) % points.size]
        area += current.x * next.y - next.x * current.y
    }
    return abs(area) / 2f
}