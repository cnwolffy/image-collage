package tech.honghu.image_collage.collage

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import tech.honghu.image_collage.R

private val FilterBlack = Color.Black
private val FilterBlue = Color(0xFF3D8BFF)
private val FilterPreviewBg = Color(0xFF1C1C1C)
private val FilterStripBg = Color(0xFF111111)

@Composable
fun FilterEditorScreen(
    photo: CollagePhoto,
    selected: PhotoFilter,
    applying: Boolean,
    onSelect: (PhotoFilter) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var preview by remember(photo.bitmap) { mutableStateOf<Bitmap?>(null) }
    var thumbnails by remember(photo.bitmap) { mutableStateOf<Map<PhotoFilter, Bitmap>>(emptyMap()) }
    val latestPreview = rememberUpdatedState(preview)
    val latestThumbnails = rememberUpdatedState(thumbnails)

    BackHandler(onBack = onCancel)

    LaunchedEffect(photo.bitmap, selected, photo.mosaicStrokes, photo.mosaicBlockSize) {
        val generated = withContext(Dispatchers.Default) {
            val filtered = PhotoFilterEngine.apply(photo.bitmap, selected, maxSide = 1080)
            if (photo.mosaicStrokes.isEmpty() || photo.mosaicBlockSize <= 0) {
                filtered
            } else {
                val scale = filtered.width.toFloat() / photo.bitmap.width.toFloat().coerceAtLeast(1f)
                val baked = MosaicEngine.bake(
                    source = filtered,
                    strokes = MosaicEngine.scaledStrokes(photo.mosaicStrokes, scale),
                    blockSize = MosaicEngine.previewBlockSize(photo.mosaicBlockSize, scale),
                )
                if (baked !== filtered && !filtered.isRecycled) filtered.recycle()
                baked
            }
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

    LaunchedEffect(photo.bitmap) {
        val generated = withContext(Dispatchers.Default) {
            PhotoFilter.strip.associateWith { filter ->
                PhotoFilterEngine.thumbnail(photo.bitmap, filter, size = 120)
            }
        }
        if (!isActive) {
            generated.values.forEach { bitmap ->
                if (!bitmap.isRecycled) bitmap.recycle()
            }
            return@LaunchedEffect
        }
        val previous = thumbnails
        thumbnails = generated
        previous.values.forEach { bitmap ->
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    DisposableEffect(photo.bitmap) {
        onDispose {
            latestPreview.value?.let { bitmap ->
                if (!bitmap.isRecycled) bitmap.recycle()
            }
            latestThumbnails.value.values.forEach { bitmap ->
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FilterBlack),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onCancel, enabled = !applying) {
                Text("←", color = Color.White, fontSize = 22.sp)
            }
            Text(
                text = stringResource(R.string.beautify_title),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onConfirm, enabled = !applying) {
                Text(
                    text = stringResource(R.string.beautify_done),
                    color = if (applying) Color(0xFFBDBDBD) else FilterBlue,
                    fontSize = 18.sp,
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(FilterPreviewBg),
            contentAlignment = Alignment.Center,
        ) {
            val shown = preview ?: photo.displayBitmap
            if (!shown.isRecycled) {
                Image(
                    bitmap = shown.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(118.dp)
                .background(FilterStripBg)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PhotoFilter.strip.forEach { filter ->
                FilterThumb(
                    filter = filter,
                    bitmap = thumbnails[filter],
                    selected = filter == selected,
                    enabled = !applying,
                    onClick = { onSelect(filter) },
                )
            }
        }
    }
}

@Composable
private fun FilterThumb(
    filter: PhotoFilter,
    bitmap: Bitmap?,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(72.dp)
            .clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(Color(0xFF2A2A2A))
                .border(
                    width = if (selected) 2.dp else 0.dp,
                    color = FilterBlue,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null && !bitmap.isRecycled) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = filter.label,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = filter.label,
            color = if (selected) FilterBlue else Color.White,
            fontSize = 12.sp,
        )
    }
}
