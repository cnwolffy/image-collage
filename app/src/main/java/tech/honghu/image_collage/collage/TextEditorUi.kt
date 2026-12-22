package tech.honghu.image_collage.collage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign as ComposeTextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tech.honghu.image_collage.R

private val TextBlue = Color(0xFF3D8BFF)
private val TextMuted = Color(0xFFBDBDBD)
private val TextPanelBg = Color(0xFF111111)

@Composable
fun TextInputScreen(
    value: String,
    onValueChange: (String) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.mipmap.cancel),
                contentDescription = stringResource(R.string.text_delete_cancel),
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onCancel)
                    .padding(12.dp),
                colorFilter = ColorFilter.tint(Color.White),
            )
            Spacer(Modifier.weight(1f))
            Image(
                painter = painterResource(R.mipmap.confirm),
                contentDescription = stringResource(R.string.beautify_done),
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onConfirm)
                    .padding(12.dp),
                colorFilter = ColorFilter.tint(Color.White),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = 28.sp,
                    textAlign = ComposeTextAlign.Center,
                ),
                cursorBrush = SolidColor(TextBlue),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                        if (value.isEmpty()) {
                            Text(
                                text = stringResource(R.string.text_hint),
                                color = TextMuted,
                                fontSize = 28.sp,
                            )
                        }
                        inner()
                    }
                },
            )
        }
    }
}

@Composable
fun TextStyleToolbar(
    text: CollageText,
    panel: TextPanel?,
    onEdit: () -> Unit,
    onPanel: (TextPanel) -> Unit,
    onDone: () -> Unit,
    onColor: (Int) -> Unit,
    onFont: (TextFont) -> Unit,
    onStrokeColor: (Int?) -> Unit,
    onStrokeWidth: (Float) -> Unit,
    onShadowColor: (Int?) -> Unit,
    onShadowOffset: (Float) -> Unit,
    onShadowBlur: (Float) -> Unit,
    onBackground: (Int?) -> Unit,
    onAlign: (TextAlign) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black),
    ) {
        when (panel) {
            TextPanel.COLOR -> ColorStrip(selected = text.color, allowNone = false, onSelect = { color ->
                if (color != null) onColor(color)
            })
            TextPanel.FONT -> FontStrip(selected = text.font, onSelect = onFont)
            TextPanel.STROKE -> {
                StyleSliderRow(
                    iconRes = R.mipmap.text_stroke,
                    value = text.strokeWidth,
                    range = 0f..5f,
                    onChange = onStrokeWidth,
                )
                ColorStrip(
                    selected = text.strokeColor,
                    allowNone = true,
                    onSelect = onStrokeColor,
                )
            }
            TextPanel.SHADOW -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TextPanelBg)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StyleSlider(
                        value = text.shadowOffset,
                        range = -10f..10f,
                        onChange = onShadowOffset,
                        modifier = Modifier.weight(1f),
                        iconRes = R.mipmap.text_shadow,
                    )
                    StyleSlider(
                        value = text.shadowBlur,
                        range = 0f..5f,
                        onChange = onShadowBlur,
                        modifier = Modifier.weight(1f),
                        iconRes = R.mipmap.text_blur,
                    )
                }
                ColorStrip(
                    selected = if (text.shadowEnabled) text.shadowColor else null,
                    allowNone = true,
                    onSelect = onShadowColor,
                )
            }
            TextPanel.BACKGROUND -> ColorStrip(
                selected = text.backgroundColor,
                allowNone = true,
                onSelect = onBackground,
            )
            TextPanel.ALIGN -> AlignStrip(selected = text.align, onSelect = onAlign)
            TextPanel.CONFIRM -> onDone()

            null -> Unit
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StyleIcon(R.mipmap.text_edit, panel == null, onEdit)
            StyleIcon(R.mipmap.text_color, panel == TextPanel.COLOR) { onPanel(TextPanel.COLOR) }
            StyleIcon(R.mipmap.text_font, panel == TextPanel.FONT) { onPanel(TextPanel.FONT) }
            StyleIcon(R.mipmap.text_stroke, panel == TextPanel.STROKE) { onPanel(TextPanel.STROKE) }
            StyleIcon(R.mipmap.text_shadow, panel == TextPanel.SHADOW) { onPanel(TextPanel.SHADOW) }
            StyleIcon(R.mipmap.text_background, panel == TextPanel.BACKGROUND) { onPanel(TextPanel.BACKGROUND) }
            StyleIcon(R.mipmap.text_align, panel == TextPanel.ALIGN) { onPanel(TextPanel.ALIGN) }
            Spacer(Modifier.weight(1f))
            StyleIcon(R.mipmap.confirm, panel == TextPanel.CONFIRM) { onPanel(TextPanel.CONFIRM) }
        }
    }
}

@Composable
fun DeleteTextDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.text_delete_title)) },
        text = { Text(stringResource(R.string.text_delete_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.text_delete_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.text_delete_cancel)) }
        },
    )
}

@Composable
private fun StyleIcon(iconRes: Int, active: Boolean, onClick: () -> Unit) {
    Image(
        painter = painterResource(iconRes),
        contentDescription = null,
        modifier = Modifier
            .size(44.dp)
            .clickable(onClick = onClick)
            .padding(8.dp),
        colorFilter = ColorFilter.tint(if (active) TextBlue else Color.White),
    )
}

@Composable
private fun ColorStrip(
    selected: Int?,
    allowNone: Boolean,
    onSelect: (Int?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(TextPanelBg)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (allowNone) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .border(2.dp, if (selected == null) TextBlue else Color.White, RoundedCornerShape(4.dp))
                    .clickable { onSelect(null) },
                contentAlignment = Alignment.Center,
            ) {
                Text(text = stringResource(R.string.text_no_color), color = Color.White, fontSize = 12.sp)
            }
        }
        TextPalette.colors.forEach { color ->
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(color), RoundedCornerShape(4.dp))
                    .border(
                        width = if (selected == color) 3.dp else 1.dp,
                        color = if (selected == color) TextBlue else Color(0x55FFFFFF),
                        shape = RoundedCornerShape(4.dp),
                    )
                    .clickable { onSelect(color) },
            )
        }
    }
}

@Composable
private fun FontStrip(selected: TextFont, onSelect: (TextFont) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(TextPanelBg)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextFont.entries.forEach { font ->
            val family = when (font) {
                TextFont.SERIF -> FontFamily.Serif
                TextFont.MONO -> FontFamily.Monospace
                else -> FontFamily.SansSerif
            }
            Text(
                text = font.label,
                color = if (font == selected) TextBlue else Color.White,
                fontSize = 20.sp,
                fontFamily = family,
                modifier = Modifier.clickable { onSelect(font) },
            )
        }
    }
}

@Composable
private fun AlignStrip(selected: TextAlign, onSelect: (TextAlign) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(TextPanelBg),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlignButton(TextAlign.LEFT, selected, R.mipmap.text_align_left, R.mipmap.text_align_left_selected, onSelect)
        AlignButton(TextAlign.CENTER, selected, R.mipmap.text_align_center, R.mipmap.text_align_center_selected, onSelect)
        AlignButton(TextAlign.RIGHT, selected, R.mipmap.text_align_right, R.mipmap.text_align_right_selected, onSelect)
    }
}

@Composable
private fun AlignButton(
    align: TextAlign,
    selected: TextAlign,
    icon: Int,
    selectedIcon: Int,
    onSelect: (TextAlign) -> Unit,
) {
    Image(
        painter = painterResource(if (align == selected) selectedIcon else icon),
        contentDescription = null,
        modifier = Modifier
            .size(36.dp)
            .clickable { onSelect(align) },
        colorFilter = ColorFilter.tint(if (align == selected) TextBlue else Color.White),
    )
}

@Composable
private fun StyleSliderRow(
    iconRes: Int,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    StyleSlider(
        value = value,
        range = range,
        onChange = onChange,
        modifier = Modifier
            .fillMaxWidth()
            .background(TextPanelBg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        iconRes = iconRes,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StyleSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int? = null,
) {
    val colors = SliderDefaults.colors(
        thumbColor = TextBlue,
        activeTrackColor = TextBlue,
        inactiveTrackColor = Color(0xFF4A4A4A),
        activeTickColor = Color.Transparent,
        inactiveTickColor = Color.Transparent,
    )
    Row(
        modifier = modifier.height(40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.width(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (iconRes != null) {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    colorFilter = ColorFilter.tint(Color.White),
                )
            }
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.weight(1f),
            colors = colors,
            thumb = {
                Image(
                    painter = painterResource(R.mipmap.slider),
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                )
            },
            track = { sliderState ->
                ThinSliderTrack(sliderState)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThinSliderTrack(sliderState: SliderState) {
    val range = sliderState.valueRange
    val span = (range.endInclusive - range.start).coerceAtLeast(0.0001f)
    val fraction = ((sliderState.value - range.start) / span).coerceIn(0f, 1f)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.dp),
    ) {
        val y = size.height / 2f
        drawLine(
            color = Color(0xFF4A4A4A),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = size.height,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = TextBlue,
            start = Offset(0f, y),
            end = Offset(size.width * fraction, y),
            strokeWidth = size.height,
            cap = StrokeCap.Round,
        )
    }
}
