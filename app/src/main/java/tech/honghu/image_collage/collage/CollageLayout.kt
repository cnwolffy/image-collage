package tech.honghu.image_collage.collage

data class NormRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

data class LayoutRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top

    fun contains(x: Float, y: Float): Boolean =
        x in left..right && y in top..bottom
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
    val slotCount: Int,
    val cells: List<NormRect>,
) {
    TWO_COLUMNS(
        slotCount = 2,
        cells = listOf(
            NormRect(0f, 0f, 0.5f, 1f),
            NormRect(0.5f, 0f, 1f, 1f),
        ),
    ),
    TWO_ROWS(
        slotCount = 2,
        cells = listOf(
            NormRect(0f, 0f, 1f, 0.5f),
            NormRect(0f, 0.5f, 1f, 1f),
        ),
    ),
    THREE_LEFT(
        slotCount = 3,
        cells = listOf(
            NormRect(0f, 0f, 0.5f, 1f),
            NormRect(0.5f, 0f, 1f, 0.5f),
            NormRect(0.5f, 0.5f, 1f, 1f),
        ),
    ),
    THREE_RIGHT(
        slotCount = 3,
        cells = listOf(
            NormRect(0f, 0f, 0.5f, 0.5f),
            NormRect(0f, 0.5f, 0.5f, 1f),
            NormRect(0.5f, 0f, 1f, 1f),
        ),
    ),
    THREE_TOP(
        slotCount = 3,
        cells = listOf(
            NormRect(0f, 0f, 1f, 0.5f),
            NormRect(0f, 0.5f, 0.5f, 1f),
            NormRect(0.5f, 0.5f, 1f, 1f),
        ),
    ),
    THREE_ROWS(
        slotCount = 3,
        cells = listOf(
            NormRect(0f, 0f, 1f, 1f / 3f),
            NormRect(0f, 1f / 3f, 1f, 2f / 3f),
            NormRect(0f, 2f / 3f, 1f, 1f),
        ),
    ),
    THREE_COLUMNS(
        slotCount = 3,
        cells = listOf(
            NormRect(0f, 0f, 1f / 3f, 1f),
            NormRect(1f / 3f, 0f, 2f / 3f, 1f),
            NormRect(2f / 3f, 0f, 1f, 1f),
        ),
    ),
    FOUR_GRID(
        slotCount = 4,
        cells = listOf(
            NormRect(0f, 0f, 0.5f, 0.5f),
            NormRect(0.5f, 0f, 1f, 0.5f),
            NormRect(0f, 0.5f, 0.5f, 1f),
            NormRect(0.5f, 0.5f, 1f, 1f),
        ),
    ),
    FOUR_LEFT(
        slotCount = 4,
        cells = listOf(
            NormRect(0f, 0f, 0.5f, 1f),
            NormRect(0.5f, 0f, 1f, 1f / 3f),
            NormRect(0.5f, 1f / 3f, 1f, 2f / 3f),
            NormRect(0.5f, 2f / 3f, 1f, 1f),
        ),
    ),
    FOUR_ROWS(
        slotCount = 4,
        cells = listOf(
            NormRect(0f, 0f, 1f, 0.25f),
            NormRect(0f, 0.25f, 1f, 0.5f),
            NormRect(0f, 0.5f, 1f, 0.75f),
            NormRect(0f, 0.75f, 1f, 1f),
        ),
    );

    companion object {
        fun defaultFor(photoCount: Int): CollageTemplate = when {
            photoCount >= 4 -> FOUR_GRID
            photoCount == 3 -> THREE_LEFT
            else -> TWO_COLUMNS
        }

        fun availableFor(photoCount: Int): List<CollageTemplate> =
            entries.filter { photoCount >= it.slotCount }
    }
}

fun layoutCollage(
    canvasWidth: Float,
    canvasHeight: Float,
    cells: List<NormRect>,
    outerFraction: Float,
    innerFraction: Float,
): List<LayoutRect> {
    val shortSide = minOf(canvasWidth, canvasHeight)
    val outer = (outerFraction.coerceIn(0f, 0.12f) * shortSide).coerceAtMost(shortSide * 0.18f)
    val inner = (innerFraction.coerceIn(0f, 0.12f) * shortSide).coerceAtMost(shortSide * 0.18f)
    return cells.map { cell ->
        val left = cell.left * canvasWidth + if (cell.left <= 0.001f) outer else inner / 2f
        val top = cell.top * canvasHeight + if (cell.top <= 0.001f) outer else inner / 2f
        val right = cell.right * canvasWidth - if (cell.right >= 0.999f) outer else inner / 2f
        val bottom = cell.bottom * canvasHeight - if (cell.bottom >= 0.999f) outer else inner / 2f
        LayoutRect(
            left = left,
            top = top,
            right = right.coerceAtLeast(left + 1f),
            bottom = bottom.coerceAtLeast(top + 1f),
        )
    }
}
