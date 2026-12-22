package tech.honghu.image_collage.collage

import android.content.Context
import android.graphics.Color

data class SavedTextStyle(
    val color: Int = Color.BLACK,
    val font: TextFont = TextFont.DEFAULT,
    val backgroundColor: Int? = null,
    val strokeColor: Int? = Color.WHITE,
    val strokeWidth: Float = 0f,
    val shadowEnabled: Boolean = false,
    val shadowColor: Int = Color.BLACK,
    val shadowOffset: Float = 0f,
    val shadowBlur: Float = 0f,
)

object TextStyleStore {
    private const val PREFS = "collage_text_style"

    fun load(context: Context): SavedTextStyle {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val fontName = prefs.getString("font", TextFont.DEFAULT.name) ?: TextFont.DEFAULT.name
        val background = prefs.getInt("background", Int.MIN_VALUE)
        val stroke = prefs.getInt("strokeColor", Color.WHITE)
        return SavedTextStyle(
            color = prefs.getInt("color", Color.BLACK),
            font = TextFont.entries.firstOrNull { it.name == fontName } ?: TextFont.DEFAULT,
            backgroundColor = if (background == Int.MIN_VALUE) null else background,
            strokeColor = if (stroke == Int.MIN_VALUE) null else stroke,
            strokeWidth = prefs.getFloat("strokeWidth", 0f),
            shadowEnabled = prefs.getBoolean("shadowEnabled", false),
            shadowColor = prefs.getInt("shadowColor", Color.BLACK),
            shadowOffset = prefs.getFloat("shadowOffset", 0f),
            shadowBlur = prefs.getFloat("shadowBlur", 0f),
        )
    }

    fun save(context: Context, text: CollageText) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("color", text.color)
            .putString("font", text.font.name)
            .putInt("background", text.backgroundColor ?: Int.MIN_VALUE)
            .putInt("strokeColor", text.strokeColor ?: Int.MIN_VALUE)
            .putFloat("strokeWidth", text.strokeWidth)
            .putBoolean("shadowEnabled", text.shadowEnabled)
            .putInt("shadowColor", text.shadowColor)
            .putFloat("shadowOffset", text.shadowOffset)
            .putFloat("shadowBlur", text.shadowBlur)
            .apply()
    }
}
