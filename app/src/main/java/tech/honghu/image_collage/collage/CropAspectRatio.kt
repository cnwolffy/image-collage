package tech.honghu.image_collage.collage

enum class CropAspectRatio(
    val label: String,
    val widthRatio: Float,
    val heightRatio: Float,
) {
    FREE("自由", 0f, 0f),
    RATIO_1_1("1:1", 1f, 1f),
    RATIO_2_3("2:3", 2f, 3f),
    RATIO_3_2("3:2", 3f, 2f),
    RATIO_3_4("3:4", 3f, 4f),
    RATIO_3_5("3:5", 3f, 5f),
    RATIO_4_3("4:3", 4f, 3f),
    RATIO_5_3("5:3", 5f, 3f),
    RATIO_5_7("5:7", 5f, 7f),
    RATIO_7_5("7:5", 7f, 5f),
    RATIO_9_16("9:16", 9f, 16f),
    RATIO_16_9("16:9", 16f, 9f);

    val isFree: Boolean
        get() = this == FREE

    val aspect: Float
        get() = if (isFree || heightRatio == 0f) 1f else widthRatio / heightRatio

    companion object {
        val strip: List<CropAspectRatio> = entries
    }
}
