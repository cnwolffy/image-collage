package tech.honghu.image_collage.collage

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import tech.honghu.image_collage.R
import kotlin.math.hypot

private val MosaicBlack = Color.Black
private val MosaicBlue = Color(0xFF3D8BFF)
private val MosaicPreviewBg = Color(0xFF1C1C1C)
private val MosaicStripBg = Color(0xFF111111)
private val MosaicMuted = Color(0xFFBDBDBD)
private const val PreviewMaxSide = 1280
private const val MinUserScale = 1f
private const val MaxUserScale = 6f

@Composable
fun MosaicEditorScreen(
    photo: CollagePhoto,
    applying: Boolean,
    onCancel: () -> Unit,
    onConfirm: (List<MosaicStroke>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val source = photo.mosaicSource
    val imageWidth = source.width.toFloat().coerceAtLeast(1f)
    val imageHeight = source.height.toFloat().coerceAtLeast(1f)
    val flipHorizontal = photo.flipHorizontal
    val flipVertical = photo.flipVertical
    val density = LocalDensity.current.density
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var userScale by remember(photo.bitmap) { mutableFloatStateOf(1f) }
    var panX by remember(photo.bitmap) { mutableFloatStateOf(0f) }
    var panY by remember(photo.bitmap) { mutableFloatStateOf(0f) }
    var tool by remember { mutableStateOf(MosaicTool.BRUSH) }
    var sizeIndex by remember { mutableIntStateOf(MosaicBrushSize.DEFAULT_INDEX) }
    var strokes by remember(photo.bitmap) { mutableStateOf(photo.mosaicStrokes) }
    var redo by remember(photo.bitmap) { mutableStateOf(emptyList<MosaicStroke>()) }
    var clearedBackup by remember(photo.bitmap) { mutableStateOf<List<MosaicStroke>?>(null) }
    var currentStroke by remember { mutableStateOf<MosaicStroke?>(null) }
    var blockSize by remember(photo.bitmap) { mutableIntStateOf(photo.mosaicBlockSize) }
    var preview by remember(photo.bitmap) { mutableStateOf<Bitmap?>(null) }
    var mosaicLayer by remember(photo.bitmap) { mutableStateOf<Bitmap?>(null) }
    var previewSource by remember(photo.bitmap) { mutableStateOf<Bitmap?>(null) }
    var cursor by remember { mutableStateOf<Offset?>(null) }
    val latestUserScale = rememberUpdatedState(userScale)
    val latestPanX = rememberUpdatedState(panX)
    val latestPanY = rememberUpdatedState(panY)
    val latestStrokes = rememberUpdatedState(strokes)
    val latestCurrent = rememberUpdatedState(currentStroke)
    val latestTool = rememberUpdatedState(tool)
    val latestSizeIndex = rememberUpdatedState(sizeIndex)
    val latestPreview = rememberUpdatedState(preview)
    val latestMosaic = rememberUpdatedState(mosaicLayer)
    val latestPreviewSource = rememberUpdatedState(previewSource)
    val brushSize = MosaicBrushSize.strip[sizeIndex]
    val brushViewWidth = MosaicGeometry.brushViewWidth(brushSize, tool == MosaicTool.ERASER, density)

    BackHandler(onBack = onCancel)

    fun fitScale(): Float = CropGeometry.fitScale(
        viewWidth = viewSize.width.toFloat(),
        viewHeight = viewSize.height.toFloat(),
        imageWidth = imageWidth,
        imageHeight = imageHeight,
    )

    fun displayScale(): Float = fitScale() * userScale

    LaunchedEffect(viewSize, photo.bitmap, source) {
        if (viewSize.width <= 0 || viewSize.height <= 0 || source.isRecycled) return@LaunchedEffect
        val fitted = CropGeometry.fitScale(
            viewWidth = viewSize.width.toFloat(),
            viewHeight = viewSize.height.toFloat(),
            imageWidth = imageWidth,
            imageHeight = imageHeight,
        )
        val nextBlock = if (photo.mosaicBlockSize > 0) {
            photo.mosaicBlockSize
        } else {
            MosaicGeometry.blockSizeForImage(
                blockViewPx = MosaicGeometry.BLOCK_VIEW_DP * density,
                displayScale = fitted,
            )
        }
        blockSize = nextBlock
        val generated = withContext(Dispatchers.Default) {
            val scale = MosaicGeometry.previewScale(source.width, source.height, PreviewMaxSide)
            val scaledSource = MosaicEngine.scaleBitmap(source, scale)
            val previewBlock = MosaicEngine.previewBlockSize(nextBlock, scale)
            val mosaic = MosaicEngine.pixelate(scaledSource, previewBlock)
            val composed = if (photo.mosaicStrokes.isEmpty()) {
                scaledSource
            } else {
                MosaicEngine.compose(
                    source = scaledSource,
                    mosaic = mosaic,
                    strokes = MosaicEngine.scaledStrokes(photo.mosaicStrokes, scale),
                )
            }
            Triple(scaledSource, mosaic, composed)
        }
        if (!isActive) {
            recyclePreviewBitmaps(generated.first, generated.second, source)
            if (generated.third !== generated.first && generated.third !== source && !generated.third.isRecycled) {
                generated.third.recycle()
            }
            return@LaunchedEffect
        }
        val previousPreview = preview
        recyclePreviewBitmaps(previewSource, mosaicLayer, source)
        previewSource = generated.first
        mosaicLayer = generated.second
        preview = generated.third
        if (previousPreview != null &&
            previousPreview !== generated.third &&
            previousPreview !== generated.first &&
            previousPreview !== source &&
            !previousPreview.isRecycled
        ) {
            previousPreview.recycle()
        }
    }

    LaunchedEffect(previewSource, mosaicLayer, strokes, currentStroke) {
        val base = previewSource ?: return@LaunchedEffect
        val mosaic = mosaicLayer ?: return@LaunchedEffect
        if (base.isRecycled || mosaic.isRecycled) return@LaunchedEffect
        val scale = base.width.toFloat() / source.width.toFloat()
        val composed = withContext(Dispatchers.Default) {
            MosaicEngine.compose(
                source = base,
                mosaic = mosaic,
                strokes = MosaicEngine.scaledStrokes(strokes, scale),
                current = currentStroke?.scaled(scale),
            )
        }
        if (!isActive) {
            if (composed !== base && !composed.isRecycled) composed.recycle()
            return@LaunchedEffect
        }
        val previous = preview
        preview = composed
        if (previous != null && previous !== composed && previous !== base && !previous.isRecycled) {
            previous.recycle()
        }
    }

    DisposableEffect(photo.bitmap) {
        onDispose {
            val shown = latestPreview.value
            val mosaic = latestMosaic.value
            val scaled = latestPreviewSource.value
            if (shown != null && shown !== scaled && shown !== source && !shown.isRecycled) {
                shown.recycle()
            }
            recyclePreviewBitmaps(scaled, mosaic, source)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MosaicBlack),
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
                text = stringResource(R.string.mosaic_title),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { onConfirm(strokes, blockSize) },
                enabled = !applying && blockSize > 0,
            ) {
                Text(
                    text = stringResource(R.string.beautify_done),
                    color = if (applying) MosaicMuted else MosaicBlue,
                    fontSize = 18.sp,
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MosaicPreviewBg)
                .onSizeChanged { viewSize = it },
        ) {
            val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(photo.bitmap, applying, viewSize, flipHorizontal, flipVertical) {
                        if (applying) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val viewWidth = size.width.toFloat()
                            val viewHeight = size.height.toFloat()
                            val fitted = CropGeometry.fitScale(viewWidth, viewHeight, imageWidth, imageHeight)
                            var scale = fitted * latestUserScale.value
                            var lastX = down.position.x
                            var lastY = down.position.y
                            var lastSpan = 0f
                            var painting = true
                            val startDisplay = CropGeometry.viewToImage(
                                viewX = down.position.x,
                                viewY = down.position.y,
                                viewWidth = viewWidth,
                                viewHeight = viewHeight,
                                imageWidth = imageWidth,
                                imageHeight = imageHeight,
                                scale = scale,
                                panX = latestPanX.value,
                                panY = latestPanY.value,
                            )
                            val startImage = PhotoFlip.mapPoint(
                                x = startDisplay.first,
                                y = startDisplay.second,
                                width = imageWidth,
                                height = imageHeight,
                                flipHorizontal = flipHorizontal,
                                flipVertical = flipVertical,
                            )
                            val imageBrush = MosaicGeometry.brushViewWidth(
                                size = MosaicBrushSize.strip[latestSizeIndex.value],
                                eraser = latestTool.value == MosaicTool.ERASER,
                                density = density,
                            ) / scale.coerceAtLeast(0.0001f)
                            currentStroke = MosaicStroke(
                                points = listOf(MosaicPoint(startImage.first, startImage.second)),
                                width = imageBrush,
                                eraser = latestTool.value == MosaicTool.ERASER,
                            )
                            cursor = down.position
                            down.consume()

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty() || event.changes.all { it.changedToUp() || !it.pressed }) {
                                    event.changes.forEach { it.consume() }
                                    break
                                }

                                if (pressed.size >= 2) {
                                    painting = false
                                    currentStroke = null
                                    cursor = null
                                    val first = pressed[0].position
                                    val second = pressed[1].position
                                    val span = hypot(first.x - second.x, first.y - second.y)
                                    val center = Offset((first.x + second.x) / 2f, (first.y + second.y) / 2f)
                                    if (lastSpan > 0f) {
                                        val zoom = (span / lastSpan).coerceIn(0.8f, 1.25f)
                                        val nextUserScale = (latestUserScale.value * zoom)
                                            .coerceIn(MinUserScale, MaxUserScale)
                                        userScale = nextUserScale
                                        scale = fitted * nextUserScale
                                        panX = latestPanX.value + (center.x - lastX)
                                        panY = latestPanY.value + (center.y - lastY)
                                    }
                                    lastSpan = span
                                    lastX = center.x
                                    lastY = center.y
                                    pressed.forEach { it.consume() }
                                    continue
                                }

                                lastSpan = 0f
                                val point = pressed.first().position
                                cursor = point
                                if (painting) {
                                    scale = fitted * latestUserScale.value
                                    val displayPoint = CropGeometry.viewToImage(
                                        viewX = point.x,
                                        viewY = point.y,
                                        viewWidth = viewWidth,
                                        viewHeight = viewHeight,
                                        imageWidth = imageWidth,
                                        imageHeight = imageHeight,
                                        scale = scale,
                                        panX = latestPanX.value,
                                        panY = latestPanY.value,
                                    )
                                    val imagePoint = PhotoFlip.mapPoint(
                                        x = displayPoint.first,
                                        y = displayPoint.second,
                                        width = imageWidth,
                                        height = imageHeight,
                                        flipHorizontal = flipHorizontal,
                                        flipVertical = flipVertical,
                                    )
                                    val stroke = currentStroke
                                    if (stroke != null) {
                                        val last = stroke.points.last()
                                        val moved = hypot(imagePoint.first - last.x, imagePoint.second - last.y)
                                        if (moved >= 1.2f) {
                                            currentStroke = stroke.copy(
                                                points = stroke.points + MosaicPoint(imagePoint.first, imagePoint.second),
                                            )
                                        }
                                    }
                                }
                                lastX = point.x
                                lastY = point.y
                                pressed.forEach { it.consume() }
                            }

                            val finished = currentStroke
                            currentStroke = null
                            cursor = null
                            if (painting && finished != null && finished.points.isNotEmpty()) {
                                strokes = latestStrokes.value + finished
                                redo = emptyList()
                                clearedBackup = null
                            }
                        }
                    },
            ) {
                val shown = preview ?: source
                if (shown.isRecycled || viewSize.width == 0) return@Canvas
                val scale = displayScale()
                val originX = (size.width - imageWidth * scale) / 2f + panX
                val originY = (size.height - imageHeight * scale) / 2f + panY
                val previewScale = shown.width / imageWidth
                val matrix = Matrix().apply {
                    setScale(
                        if (flipHorizontal) -1f else 1f,
                        if (flipVertical) -1f else 1f,
                        shown.width / 2f,
                        shown.height / 2f,
                    )
                    postScale(scale / previewScale, scale / previewScale)
                    postTranslate(originX, originY)
                }
                val nativeCanvas = drawContext.canvas.nativeCanvas
                nativeCanvas.save()
                nativeCanvas.clipRect(0f, 0f, size.width, size.height)
                nativeCanvas.drawBitmap(shown, matrix, paint)
                nativeCanvas.restore()

                val finger = cursor
                if (finger != null) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.9f),
                        radius = brushViewWidth / 2f,
                        center = finger,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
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

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MosaicStripBg)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MosaicBrushSize.strip.forEachIndexed { index, size ->
                    val selected = index == sizeIndex
                    val diameter = (10 + size.factor * 1.6f).dp
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clickable(enabled = !applying) { sizeIndex = index },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.size(diameter)) {
                            drawCircle(color = if (selected) MosaicBlue else Color.White)
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MosaicAction(
                    label = stringResource(R.string.mosaic_brush),
                    selected = tool == MosaicTool.BRUSH,
                    enabled = !applying,
                    onClick = { tool = MosaicTool.BRUSH },
                )
                MosaicAction(
                    label = stringResource(R.string.mosaic_eraser),
                    selected = tool == MosaicTool.ERASER,
                    enabled = !applying,
                    onClick = { tool = MosaicTool.ERASER },
                )
                MosaicAction(
                    label = stringResource(R.string.mosaic_undo),
                    selected = false,
                    enabled = !applying && (strokes.isNotEmpty() || clearedBackup != null),
                    onClick = {
                        val backup = clearedBackup
                        if (strokes.isEmpty() && backup != null) {
                            strokes = backup
                            clearedBackup = null
                        } else if (strokes.isNotEmpty()) {
                            redo = redo + strokes.last()
                            strokes = strokes.dropLast(1)
                        }
                    },
                )
                MosaicAction(
                    label = stringResource(R.string.mosaic_redo),
                    selected = false,
                    enabled = !applying && redo.isNotEmpty(),
                    onClick = {
                        val restored = redo.last()
                        redo = redo.dropLast(1)
                        strokes = strokes + restored
                    },
                )
                MosaicAction(
                    label = stringResource(R.string.mosaic_clear),
                    selected = false,
                    enabled = !applying && strokes.isNotEmpty(),
                    onClick = {
                        clearedBackup = strokes
                        strokes = emptyList()
                        redo = emptyList()
                    },
                )
            }
        }
    }
}

@Composable
private fun MosaicAction(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        color = when {
            !enabled -> MosaicMuted
            selected -> MosaicBlue
            else -> Color.White
        },
        fontSize = 15.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        modifier = Modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

private fun recyclePreviewBitmaps(source: Bitmap?, mosaic: Bitmap?, original: Bitmap) {
    if (mosaic != null && mosaic !== source && mosaic !== original && !mosaic.isRecycled) {
        mosaic.recycle()
    }
    if (source != null && source !== original && !source.isRecycled) {
        source.recycle()
    }
}
