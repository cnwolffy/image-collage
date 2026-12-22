package tech.honghu.image_collage.collage

import android.graphics.Matrix
import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import tech.honghu.image_collage.R
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

private val CropBlack = Color.Black
private val CropBlue = Color(0xFF3D8BFF)
private val CropPreviewBg = Color(0xFF1C1C1C)
private val CropStripBg = Color(0xFF111111)
private val CropDim = Color(0x7D323232)
private const val FocusFillFraction = 0.6f
private const val FocusAnimationMs = 300
private const val MinUserScale = 1f
private const val MaxUserScale = 6f

@Composable
fun CropEditorScreen(
    photo: CollagePhoto,
    applying: Boolean,
    onCancel: () -> Unit,
    onConfirm: (CropRect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val image = photo.displayBitmap
    val imageWidth = image.width.toFloat().coerceAtLeast(1f)
    val imageHeight = image.height.toFloat().coerceAtLeast(1f)
    val flipHorizontal = photo.flipHorizontal
    val flipVertical = photo.flipVertical
    var aspect by remember(photo.bitmap) { mutableStateOf(CropAspectRatio.FREE) }
    var cropRect by remember(photo.bitmap) {
        mutableStateOf(CropGeometry.initialRect(imageWidth, imageHeight, CropAspectRatio.FREE))
    }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var userScale by remember(photo.bitmap) { mutableFloatStateOf(1f) }
    var panX by remember(photo.bitmap) { mutableFloatStateOf(0f) }
    var panY by remember(photo.bitmap) { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val latestCropRect = rememberUpdatedState(cropRect)
    val latestAspect = rememberUpdatedState(aspect)
    val latestUserScale = rememberUpdatedState(userScale)
    val latestPanX = rememberUpdatedState(panX)
    val latestPanY = rememberUpdatedState(panY)

    BackHandler(onBack = onCancel)

    fun fitScale(): Float = CropGeometry.fitScale(
        viewWidth = viewSize.width.toFloat(),
        viewHeight = viewSize.height.toFloat(),
        imageWidth = imageWidth,
        imageHeight = imageHeight,
    )

    fun displayScale(): Float = fitScale() * userScale

    fun focusCropBox() {
        if (viewSize.width <= 0 || viewSize.height <= 0) return
        val viewWidth = viewSize.width.toFloat()
        val viewHeight = viewSize.height.toFloat()
        val fitted = fitScale()
        val targetScale = min(
            viewWidth * FocusFillFraction / cropRect.width.coerceAtLeast(1f),
            viewHeight * FocusFillFraction / cropRect.height.coerceAtLeast(1f),
        )
        val targetUserScale = (targetScale / fitted).coerceIn(MinUserScale, MaxUserScale)
        val currentUserScale = userScale
        val displayCenter = PhotoFlip.mapPoint(
            x = cropRect.centerX,
            y = cropRect.centerY,
            width = imageWidth,
            height = imageHeight,
            flipHorizontal = flipHorizontal,
            flipVertical = flipVertical,
        )
        if (abs(targetUserScale - currentUserScale) / currentUserScale.coerceAtLeast(0.01f) <= 0.1f) {
            panX = (imageWidth / 2f - displayCenter.first) * fitted * currentUserScale
            panY = (imageHeight / 2f - displayCenter.second) * fitted * currentUserScale
            return
        }
        val startScale = currentUserScale
        val startPanX = panX
        val startPanY = panY
        val endPanX = (imageWidth / 2f - displayCenter.first) * fitted * targetUserScale
        val endPanY = (imageHeight / 2f - displayCenter.second) * fitted * targetUserScale
        scope.launch {
            val animation = Animatable(0f)
            animation.animateTo(1f, tween(FocusAnimationMs)) {
                val t = value
                userScale = startScale + (targetUserScale - startScale) * t
                panX = startPanX + (endPanX - startPanX) * t
                panY = startPanY + (endPanY - startPanY) * t
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CropBlack),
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
                text = stringResource(R.string.crop_title),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { onConfirm(latestCropRect.value) },
                enabled = !applying,
            ) {
                Text(
                    text = stringResource(R.string.beautify_done),
                    color = if (applying) Color(0xFFBDBDBD) else CropBlue,
                    fontSize = 18.sp,
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(CropPreviewBg)
                .onSizeChanged { viewSize = it },
        ) {
            val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(photo.bitmap, applying, flipHorizontal, flipVertical) {
                        if (applying) return@pointerInput
                        awaitEachGesture {
                                val down = awaitFirstDown()
                                val viewWidth = size.width.toFloat()
                                val viewHeight = size.height.toFloat()
                                val fitted = CropGeometry.fitScale(viewWidth, viewHeight, imageWidth, imageHeight)
                                var scale = fitted * latestUserScale.value
                                var currentPanX = latestPanX.value
                                var currentPanY = latestPanY.value
                                val (displayX, displayY) = CropGeometry.viewToImage(
                                    viewX = down.position.x,
                                    viewY = down.position.y,
                                    viewWidth = viewWidth,
                                    viewHeight = viewHeight,
                                    imageWidth = imageWidth,
                                    imageHeight = imageHeight,
                                    scale = scale,
                                    panX = currentPanX,
                                    panY = currentPanY,
                                )
                                val (imageX, imageY) = PhotoFlip.mapPoint(
                                    x = displayX,
                                    y = displayY,
                                    width = imageWidth,
                                    height = imageHeight,
                                    flipHorizontal = flipHorizontal,
                                    flipVertical = flipVertical,
                                )
                                val tolerance = CropGeometry.HIT_TOLERANCE_PX / scale.coerceAtLeast(0.0001f)
                                var handle = CropGeometry.hitTest(
                                    rect = latestCropRect.value,
                                    imageX = imageX,
                                    imageY = imageY,
                                    tolerance = tolerance,
                                )
                                var lastX = down.position.x
                                var lastY = down.position.y
                                var lastSpan = 0f
                                var draggedCrop = handle != CropHandle.NONE
                                down.consume()

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.isEmpty() || event.changes.all { it.changedToUp() || !it.pressed }) {
                                        event.changes.forEach { it.consume() }
                                        break
                                    }

                                    if (pressed.size >= 2) {
                                        handle = CropHandle.NONE
                                        draggedCrop = false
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
                                    val dxView = point.x - lastX
                                    val dyView = point.y - lastY
                                    lastX = point.x
                                    lastY = point.y
                                    scale = fitted * latestUserScale.value
                                    currentPanX = latestPanX.value
                                    currentPanY = latestPanY.value

                                    if (handle != CropHandle.NONE) {
                                        val (dxImage, dyImage) = PhotoFlip.mapDelta(
                                            dx = dxView / scale.coerceAtLeast(0.0001f),
                                            dy = dyView / scale.coerceAtLeast(0.0001f),
                                            flipHorizontal = flipHorizontal,
                                            flipVertical = flipVertical,
                                        )
                                        cropRect = if (handle == CropHandle.MOVE) {
                                            CropGeometry.move(
                                                rect = cropRect,
                                                dx = dxImage,
                                                dy = dyImage,
                                                imageWidth = imageWidth,
                                                imageHeight = imageHeight,
                                            )
                                        } else {
                                            CropGeometry.resize(
                                                rect = cropRect,
                                                handle = handle,
                                                dx = dxImage,
                                                dy = dyImage,
                                                imageWidth = imageWidth,
                                                imageHeight = imageHeight,
                                                ratio = latestAspect.value,
                                            )
                                        }
                                        val mapped = cropScreenRect(
                                            rect = cropRect,
                                            viewWidth = viewWidth,
                                            viewHeight = viewHeight,
                                            imageWidth = imageWidth,
                                            imageHeight = imageHeight,
                                            scale = scale,
                                            panX = currentPanX,
                                            panY = currentPanY,
                                            flipHorizontal = flipHorizontal,
                                            flipVertical = flipVertical,
                                        )
                                        var nextPanX = currentPanX
                                        var nextPanY = currentPanY
                                        if (mapped.left < 24f) nextPanX += 24f - mapped.left
                                        if (mapped.top < 24f) nextPanY += 24f - mapped.top
                                        if (mapped.right > viewWidth - 24f) nextPanX -= mapped.right - (viewWidth - 24f)
                                        if (mapped.bottom > viewHeight - 24f) nextPanY -= mapped.bottom - (viewHeight - 24f)
                                        panX = nextPanX
                                        panY = nextPanY
                                    } else {
                                        panX = currentPanX + dxView
                                        panY = currentPanY + dyView
                                    }
                                    pressed.forEach { it.consume() }
                                }

                                if (draggedCrop) focusCropBox()
                        }
                    },
            ) {
                if (image.isRecycled || viewSize.width == 0) return@Canvas
                val scale = displayScale()
                val originX = (size.width - imageWidth * scale) / 2f + panX
                val originY = (size.height - imageHeight * scale) / 2f + panY
                val matrix = Matrix().apply {
                    setScale(
                        if (flipHorizontal) -1f else 1f,
                        if (flipVertical) -1f else 1f,
                        imageWidth / 2f,
                        imageHeight / 2f,
                    )
                    postScale(scale, scale)
                    postTranslate(originX, originY)
                }
                val nativeCanvas = drawContext.canvas.nativeCanvas
                nativeCanvas.save()
                nativeCanvas.clipRect(0f, 0f, size.width, size.height)
                nativeCanvas.drawBitmap(image, matrix, paint)
                nativeCanvas.restore()

                val cropOnScreen = cropScreenRect(
                    rect = cropRect,
                    viewWidth = size.width,
                    viewHeight = size.height,
                    imageWidth = imageWidth,
                    imageHeight = imageHeight,
                    scale = scale,
                    panX = panX,
                    panY = panY,
                    flipHorizontal = flipHorizontal,
                    flipVertical = flipVertical,
                )
                val dimPath = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRect(Rect(0f, 0f, size.width, size.height))
                    addRect(cropOnScreen)
                }
                drawPath(dimPath, CropDim)
                drawRect(
                    color = Color.White,
                    topLeft = Offset(cropOnScreen.left, cropOnScreen.top),
                    size = Size(cropOnScreen.width, cropOnScreen.height),
                    style = Stroke(width = 3.dp.toPx()),
                )
                cropHandles(cropOnScreen).forEach { handle ->
                    drawCircle(color = Color.White, radius = 8.dp.toPx(), center = handle)
                    drawCircle(color = CropBlue, radius = 5.dp.toPx(), center = handle)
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
                .background(CropStripBg)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CropAspectRatio.strip.forEach { ratio ->
                val selected = ratio == aspect
                Text(
                    text = ratio.label,
                    color = if (selected) CropBlue else Color.White,
                    fontSize = 18.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.clickable(enabled = !applying) {
                        aspect = ratio
                        cropRect = CropGeometry.initialRect(imageWidth, imageHeight, ratio)
                        userScale = 1f
                        panX = 0f
                        panY = 0f
                    },
                )
            }
        }
    }

    LaunchedEffect(viewSize, photo.bitmap) {
        userScale = 1f
        panX = 0f
        panY = 0f
    }
}

private fun cropScreenRect(
    rect: CropRect,
    viewWidth: Float,
    viewHeight: Float,
    imageWidth: Float,
    imageHeight: Float,
    scale: Float,
    panX: Float,
    panY: Float,
    flipHorizontal: Boolean,
    flipVertical: Boolean,
): Rect {
    val displayRect = PhotoFlip.mapRect(
        rect = rect,
        width = imageWidth,
        height = imageHeight,
        flipHorizontal = flipHorizontal,
        flipVertical = flipVertical,
    )
    val topLeft = CropGeometry.imageToView(
        imageX = displayRect.left,
        imageY = displayRect.top,
        viewWidth = viewWidth,
        viewHeight = viewHeight,
        imageWidth = imageWidth,
        imageHeight = imageHeight,
        scale = scale,
        panX = panX,
        panY = panY,
    )
    val bottomRight = CropGeometry.imageToView(
        imageX = displayRect.right,
        imageY = displayRect.bottom,
        viewWidth = viewWidth,
        viewHeight = viewHeight,
        imageWidth = imageWidth,
        imageHeight = imageHeight,
        scale = scale,
        panX = panX,
        panY = panY,
    )
    return Rect(topLeft.first, topLeft.second, bottomRight.first, bottomRight.second)
}

private fun cropHandles(rect: Rect): List<Offset> = listOf(
    Offset(rect.left, rect.top),
    Offset(rect.right, rect.top),
    Offset(rect.left, rect.bottom),
    Offset(rect.right, rect.bottom),
    Offset(rect.center.x, rect.top),
    Offset(rect.center.x, rect.bottom),
    Offset(rect.left, rect.center.y),
    Offset(rect.right, rect.center.y),
)
