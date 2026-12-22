package tech.honghu.image_collage.collage

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import tech.honghu.image_collage.R

private val AdjustBlack = Color.Black
private val AdjustBlue = Color(0xFF3D8BFF)
private val AdjustPreviewBg = Color(0xFF1C1C1C)
private val AdjustMuted = Color(0xFFBDBDBD)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdjustEditorScreen(
    photo: CollagePhoto,
    adjust: PhotoAdjust,
    applying: Boolean,
    onAdjust: (PhotoAdjust) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selected by remember(photo.bitmap) { mutableStateOf(AdjustKind.BRIGHTNESS) }
    var preview by remember(photo.bitmap) { mutableStateOf<Bitmap?>(null) }
    var dragging by remember { mutableStateOf(false) }
    val latestPreview = rememberUpdatedState(preview)
    val currentValue = adjust.valueOf(selected)

    BackHandler(onBack = onCancel)

    LaunchedEffect(photo.bitmap, photo.filter, adjust, photo.mosaicStrokes, photo.mosaicBlockSize) {
        val generated = withContext(Dispatchers.Default) {
            renderAdjustPreview(photo, adjust, maxSide = 960)
        }
        if (!isActive) {
            if (!generated.isRecycled) generated.recycle()
            return@LaunchedEffect
        }
        val previous = preview
        preview = generated
        if (previous != null && previous !== generated && !previous.isRecycled) {
            previous.recycle()
        }
    }

    DisposableEffect(photo.bitmap) {
        onDispose {
            latestPreview.value?.let { bitmap ->
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AdjustBlack),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EditorBackButton(onClick = onCancel, enabled = !applying)
            Text(
                text = stringResource(R.string.adjust_title),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onConfirm, enabled = !applying) {
                Text(
                    text = stringResource(R.string.beautify_done),
                    color = if (applying) AdjustMuted else AdjustBlue,
                    fontSize = 18.sp,
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(AdjustPreviewBg),
            contentAlignment = Alignment.Center,
        ) {
            val shown = preview ?: photo.displayBitmap
            if (!shown.isRecycled) {
                Image(
                    bitmap = shown.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = if (photo.flipHorizontal) -1f else 1f
                            scaleY = if (photo.flipVertical) -1f else 1f
                        },
                    contentScale = ContentScale.Fit,
                )
            }
            if (applying) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = Color.White)
                }
            }
        }

        AdjustControls(
            adjust = adjust,
            selected = selected,
            dragging = dragging,
            applying = applying,
            onSelected = { selected = it },
            onDragging = { dragging = it },
            onAdjust = onAdjust,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdjustControls(
    adjust: PhotoAdjust,
    selected: AdjustKind,
    dragging: Boolean,
    applying: Boolean,
    onSelected: (AdjustKind) -> Unit,
    onDragging: (Boolean) -> Unit,
    onAdjust: (PhotoAdjust) -> Unit,
) {
    val currentValue = adjust.valueOf(selected)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AdjustBlack)
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (dragging) {
                Text(
                    text = currentValue.toString(),
                    color = Color.White,
                    fontSize = 16.sp,
                )
            }
        }
        Slider(
            value = currentValue.toFloat(),
            onValueChange = { value ->
                onDragging(true)
                onAdjust(adjust.withValue(selected, value.toInt()))
            },
            onValueChangeFinished = { onDragging(false) },
            valueRange = selected.min.toFloat()..selected.max.toFloat(),
            enabled = !applying,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color(0xFF5A5A5A),
                inactiveTrackColor = Color(0xFF5A5A5A),
            ),
            thumb = {
                Image(
                    painter = painterResource(R.mipmap.adjust_thumb),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                )
            },
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .background(AdjustBlack)
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AdjustKind.entries.forEach { kind ->
            AdjustToolButton(
                kind = kind,
                selected = kind == selected,
                enabled = !applying,
                onClick = { onSelected(kind) },
            )
        }
        AdjustResetButton(
            enabled = !applying,
            onClick = { onAdjust(PhotoAdjust.NONE) },
        )
    }
}

@Composable
private fun AdjustToolButton(
    kind: AdjustKind,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val icon = when (kind) {
        AdjustKind.BRIGHTNESS -> if (selected) R.mipmap.adjust_brightness_selected else R.mipmap.adjust_brightness
        AdjustKind.CONTRAST -> if (selected) R.mipmap.adjust_contrast_selected else R.mipmap.adjust_contrast
        AdjustKind.SATURATION -> if (selected) R.mipmap.adjust_saturation_selected else R.mipmap.adjust_saturation
        AdjustKind.HUE -> if (selected) R.mipmap.adjust_color_selected else R.mipmap.adjust_color
    }
    Column(
        modifier = Modifier
            .width(68.dp)
            .clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = kind.label,
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = kind.label,
            color = if (selected) AdjustBlue else Color.White,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun AdjustResetButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(68.dp)
            .clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.mipmap.adjust_reset),
            contentDescription = stringResource(R.string.adjust_reset),
            modifier = Modifier.size(28.dp),
            colorFilter = ColorFilter.tint(Color.White),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.adjust_reset),
            color = Color.White,
            fontSize = 12.sp,
        )
    }
}

internal fun renderAdjustPreview(
    photo: CollagePhoto,
    adjust: PhotoAdjust,
    maxSide: Int,
    filter: PhotoFilter = photo.filter,
): Bitmap {
    val filtered = PhotoFilterEngine.apply(photo.bitmap, filter, maxSide = maxSide)
    val processed = if (adjust.isIdentity) {
        filtered
    } else {
        PhotoAdjustEngine.apply(filtered, adjust).also { adjusted ->
            if (adjusted !== filtered && !filtered.isRecycled) filtered.recycle()
        }
    }
    if (photo.mosaicStrokes.isEmpty() || photo.mosaicBlockSize <= 0) {
        return processed
    }
    val scale = processed.width.toFloat() / photo.bitmap.width.toFloat().coerceAtLeast(1f)
    val baked = MosaicEngine.bake(
        source = processed,
        strokes = MosaicEngine.scaledStrokes(photo.mosaicStrokes, scale),
        blockSize = MosaicEngine.previewBlockSize(photo.mosaicBlockSize, scale),
    )
    if (baked !== processed && !processed.isRecycled) processed.recycle()
    return baked
}
