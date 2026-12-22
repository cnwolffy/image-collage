package tech.honghu.image_collage.collage

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tech.honghu.image_collage.R

private val AlbumBlue = Color(0xFF3D8BFF)
private val AlbumMuted = Color(0xFFBDBDBD)

object PhotoAlbumPermission {
    fun name(): String {
        return if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    fun granted(context: Context): Boolean {
        if (ContextCompat.checkSelfPermission(context, name()) == PackageManager.PERMISSION_GRANTED) {
            return true
        }
        return Build.VERSION.SDK_INT >= 34 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            ) == PackageManager.PERMISSION_GRANTED
    }
}

object PhotoAlbumLoader {
    fun listImages(context: Context): List<Uri> {
        val uris = mutableListOf<Uri>()
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(MediaStore.Images.Media._ID)
        val sort = "${MediaStore.Images.Media.DATE_MODIFIED} DESC"
        context.contentResolver.query(collection, projection, null, null, sort)?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            while (cursor.moveToNext()) {
                uris += ContentUris.withAppendedId(collection, cursor.getLong(idIndex))
            }
        }
        return uris
    }

    fun thumbnail(context: Context, uri: Uri, sizePx: Int): Bitmap? {
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                context.contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), null)
            } else {
                decodeSampled(context, uri, sizePx)
            }
        } catch (_: Exception) {
            decodeSampled(context, uri, sizePx)
        }
    }

    private fun decodeSampled(context: Context, uri: Uri, sizePx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        } ?: return null
        val longest = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (longest / sample > sizePx * 2) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, options)
        }
    }
}

@Composable
fun PhotoAlbumScreen(
    maxSelect: Int,
    minSelect: Int,
    onCancel: () -> Unit,
    onConfirm: (List<Uri>) -> Unit,
    onPickFromFiles: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var loading by remember { mutableStateOf(true) }
    var photos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var selected by remember { mutableStateOf<List<Uri>>(emptyList()) }

    LaunchedEffect(Unit) {
        photos = withContext(Dispatchers.IO) { PhotoAlbumLoader.listImages(context) }
        loading = false
    }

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
            TextButton(onClick = onCancel) {
                Text(text = stringResource(R.string.text_delete_cancel), color = Color.White, fontSize = 16.sp)
            }
            Text(
                text = stringResource(R.string.pick_photos),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { onConfirm(selected) },
                enabled = selected.size >= minSelect,
            ) {
                Text(
                    text = stringResource(R.string.album_done, selected.size, maxSelect),
                    color = if (selected.size >= minSelect) AlbumBlue else AlbumMuted,
                    fontSize = 16.sp,
                )
            }
        }
        TextButton(
            onClick = onPickFromFiles,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.album_pick_files),
                color = AlbumBlue,
                fontSize = 16.sp,
            )
        }
        when {
            loading -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AlbumBlue)
                }
            }
            photos.isEmpty() -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(text = stringResource(R.string.album_empty), color = AlbumMuted, fontSize = 16.sp)
                }
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(photos, key = { it.toString() }) { uri ->
                        val index = selected.indexOf(uri)
                        AlbumPhotoCell(
                            uri = uri,
                            selectedIndex = if (index >= 0) index + 1 else 0,
                            onClick = {
                                selected = when {
                                    index >= 0 -> selected - uri
                                    selected.size >= maxSelect -> selected
                                    else -> selected + uri
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumPhotoCell(
    uri: Uri,
    selectedIndex: Int,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    var thumbnail by remember(uri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(uri) {
        thumbnail = withContext(Dispatchers.IO) {
            PhotoAlbumLoader.thumbnail(context, uri, 256)
        }
    }
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(Color(0xFF1C1C1C))
            .clickable(onClick = onClick),
    ) {
        thumbnail?.let { bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(24.dp)
                .background(
                    color = if (selectedIndex > 0) AlbumBlue else Color(0x66000000),
                    shape = CircleShape,
                )
                .border(1.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selectedIndex > 0) {
                Text(text = selectedIndex.toString(), color = Color.White, fontSize = 12.sp)
            }
        }
    }
}
