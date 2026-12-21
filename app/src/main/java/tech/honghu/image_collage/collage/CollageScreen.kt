package tech.honghu.image_collage.collage

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import tech.honghu.image_collage.R
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.min

private val EditorBlack = Color.Black
private val EditorBlue = Color(0xFF3D8BFF)
private val EditorMuted = Color(0xFFBDBDBD)
private val BackgroundChoices = listOf(
    Color.White,
    Color(0xFFF4D6E0),
    Color(0xFFF6E7C1),
    Color(0xFFD9E7F2),
    Color(0xFF1C1C1C),
    Color(0xFFE85D4C),
    Color(0xFF2F6F4E),
)

@Composable
fun CollageScreen(viewModel: CollageViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val needMoreMessage = stringResource(R.string.need_more_photos)
    val loadFailedMessage = stringResource(R.string.load_failed)
    val savedMessage = stringResource(R.string.saved)
    val saveFailedMessage = stringResource(R.string.save_failed)
    val permissionDeniedMessage = stringResource(R.string.permission_denied)
    val swapHint = stringResource(R.string.swap_hint)
    val comingSoon = stringResource(R.string.coming_soon)

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 9),
    ) { uris ->
        viewModel.onPhotosPicked(uris, needMoreMessage, loadFailedMessage)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.save(savedMessage, saveFailedMessage)
        } else {
            viewModel.showMessage(permissionDeniedMessage)
        }
    }

    fun launchPicker() {
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun saveCollage() {
        val needsLegacyPermission = Build.VERSION.SDK_INT <= 28 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        if (needsLegacyPermission) {
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            viewModel.save(savedMessage, saveFailedMessage)
        }
    }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeMessage()
    }

    Scaffold(
        containerColor = EditorBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (state.photos.isEmpty()) {
            EmptyState(
                loading = state.loading,
                onPick = { launchPicker() },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        } else {
            EditorContent(
                state = state,
                onBack = viewModel::clearCollage,
                onSave = { saveCollage() },
                onSelectTool = viewModel::selectTool,
                onSelectTemplate = viewModel::selectTemplate,
                onSelectRatio = viewModel::selectRatio,
                onOuterChange = viewModel::setOuter,
                onInnerChange = viewModel::setInner,
                onCornerChange = viewModel::setCorner,
                onBackgroundChange = viewModel::setBackground,
                onCellTapped = viewModel::onCellTapped,
                onTransformSelected = viewModel::transformSelected,
                onSwap = { viewModel.startSwap(swapHint) },
                onFit = viewModel::toggleFitInside,
                onRotate = viewModel::rotateSelected,
                onDelete = { viewModel.deleteSelected(needMoreMessage) },
                onComingSoon = { viewModel.showMessage(comingSoon) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        }
    }
}

@Composable
private fun EmptyState(
    loading: Boolean,
    onPick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.empty_title),
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.empty_body),
            color = EditorMuted,
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(28.dp))
        if (loading) {
            CircularProgressIndicator(color = EditorBlue)
        } else {
            Button(onClick = onPick) {
                Text(stringResource(R.string.pick_photos))
            }
        }
    }
}

@Composable
private fun EditorContent(
    state: CollageUiState,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onSelectTool: (EditorTool) -> Unit,
    onSelectTemplate: (CollageTemplate) -> Unit,
    onSelectRatio: (CollageRatio) -> Unit,
    onOuterChange: (Float) -> Unit,
    onInnerChange: (Float) -> Unit,
    onCornerChange: (Float) -> Unit,
    onBackgroundChange: (Color) -> Unit,
    onCellTapped: (Int) -> Unit,
    onTransformSelected: (Float, Float, Float) -> Unit,
    onSwap: () -> Unit,
    onFit: () -> Unit,
    onRotate: () -> Unit,
    onDelete: () -> Unit,
    onComingSoon: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.background(EditorBlack)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) {
                Text("←", color = Color.White, fontSize = 22.sp)
            }
            Text(
                text = stringResource(R.string.editor_title),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onSave, enabled = state.canSave) {
                Text(
                    text = stringResource(R.string.save_collage),
                    color = if (state.canSave) EditorBlue else EditorMuted,
                    fontSize = 18.sp,
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val canvasModifier = if (maxWidth / maxHeight > state.ratio.aspect) {
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(state.ratio.aspect)
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(state.ratio.aspect)
            }
            Box(
                modifier = canvasModifier,
                contentAlignment = Alignment.Center,
            ) {
                CollagePreview(
                    state = state,
                    onCellTapped = onCellTapped,
                    onTransformSelected = onTransformSelected,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (state.loading || state.saving) {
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

        if (state.selectedCell != null) {
            PhotoToolbar(
                waitingForSwap = state.waitingForSwap,
                onSwap = onSwap,
                onFit = onFit,
                onRotate = onRotate,
                onDelete = onDelete,
                onComingSoon = onComingSoon,
            )
        } else {
            ToolPanel(
                state = state,
                onSelectTemplate = onSelectTemplate,
                onSelectRatio = onSelectRatio,
                onOuterChange = onOuterChange,
                onInnerChange = onInnerChange,
                onCornerChange = onCornerChange,
                onBackgroundChange = onBackgroundChange,
            )
            BottomTools(selected = state.tool, onSelect = onSelectTool)
        }
    }
}

@Composable
private fun ToolPanel(
    state: CollageUiState,
    onSelectTemplate: (CollageTemplate) -> Unit,
    onSelectRatio: (CollageRatio) -> Unit,
    onOuterChange: (Float) -> Unit,
    onInnerChange: (Float) -> Unit,
    onCornerChange: (Float) -> Unit,
    onBackgroundChange: (Color) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .background(Color(0xFF0A0A0A)),
        contentAlignment = Alignment.CenterStart,
    ) {
        when (state.tool) {
            EditorTool.TEMPLATE -> TemplateStrip(
                photoCount = state.photos.size,
                selected = state.template,
                onSelect = onSelectTemplate,
            )
            EditorTool.BORDER -> BorderPanel(
                outer = state.outerFraction,
                inner = state.innerFraction,
                corner = state.cornerFraction,
                onOuterChange = onOuterChange,
                onInnerChange = onInnerChange,
                onCornerChange = onCornerChange,
            )
            EditorTool.RATIO -> RatioStrip(selected = state.ratio, onSelect = onSelectRatio)
            EditorTool.BACKGROUND -> BackgroundStrip(
                selected = state.background,
                onSelect = onBackgroundChange,
            )
        }
    }
}

@Composable
private fun TemplateStrip(
    photoCount: Int,
    selected: CollageTemplate,
    onSelect: (CollageTemplate) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CollageTemplate.availableFor(photoCount).forEach { template ->
            val isSelected = template == selected
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) EditorBlue else Color.White,
                    )
                    .clickable { onSelect(template) }
                    .padding(6.dp),
            ) {
                TemplateThumb(template = template, selected = isSelected)
            }
        }
    }
}

@Composable
private fun TemplateThumb(template: CollageTemplate, selected: Boolean) {
    val color = if (selected) EditorBlue else Color.White
    Canvas(modifier = Modifier.fillMaxSize()) {
        val gap = 2.dp.toPx()
        template.cells.forEach { cell ->
            val left = cell.left * size.width + if (cell.left > 0f) gap / 2f else 0f
            val top = cell.top * size.height + if (cell.top > 0f) gap / 2f else 0f
            val right = cell.right * size.width - if (cell.right < 1f) gap / 2f else 0f
            val bottom = cell.bottom * size.height - if (cell.bottom < 1f) gap / 2f else 0f
            drawRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size((right - left).coerceAtLeast(1f), (bottom - top).coerceAtLeast(1f)),
                style = Stroke(width = 2.dp.toPx()),
            )
        }
    }
}

@Composable
private fun BorderPanel(
    outer: Float,
    inner: Float,
    corner: Float,
    onOuterChange: (Float) -> Unit,
    onInnerChange: (Float) -> Unit,
    onCornerChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        BorderSlider(value = outer, onValueChange = onOuterChange, kind = BorderKind.OUTER)
        BorderSlider(value = inner, onValueChange = onInnerChange, kind = BorderKind.INNER)
        BorderSlider(value = corner, onValueChange = onCornerChange, kind = BorderKind.CORNER)
    }
}

private enum class BorderKind { OUTER, INNER, CORNER }

@Composable
private fun BorderSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    kind: BorderKind,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val stroke = Stroke(width = 2.dp.toPx())
            when (kind) {
                BorderKind.OUTER -> {
                    drawRect(Color.White, style = stroke)
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(size.width * 0.22f, size.height * 0.22f),
                        size = Size(size.width * 0.56f, size.height * 0.56f),
                        style = stroke,
                    )
                }
                BorderKind.INNER -> {
                    drawRect(Color.White, style = stroke)
                    drawLine(
                        Color.White,
                        Offset(size.width / 2f, 0f),
                        Offset(size.width / 2f, size.height),
                        strokeWidth = 2.dp.toPx(),
                    )
                }
                BorderKind.CORNER -> {
                    drawRoundRect(
                        color = Color.White,
                        style = stroke,
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                }
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..0.08f,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = EditorBlue,
                activeTrackColor = EditorBlue,
                inactiveTrackColor = Color(0xFF3A3A3A),
            ),
        )
    }
}

@Composable
private fun RatioStrip(
    selected: CollageRatio,
    onSelect: (CollageRatio) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CollageRatio.entries.forEach { ratio ->
            Text(
                text = ratio.label,
                color = if (ratio == selected) EditorBlue else Color.White,
                fontSize = 22.sp,
                fontWeight = if (ratio == selected) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.clickable { onSelect(ratio) },
            )
        }
    }
}

@Composable
private fun BackgroundStrip(
    selected: Color,
    onSelect: (Color) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BackgroundChoices.forEach { color ->
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(color)
                    .border(
                        width = if (color == selected) 2.dp else 0.dp,
                        color = EditorBlue,
                    )
                    .clickable { onSelect(color) },
            )
        }
    }
}

@Composable
private fun BottomTools(
    selected: EditorTool,
    onSelect: (EditorTool) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(EditorBlack)
            .padding(bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToolButton(EditorTool.TEMPLATE, selected, stringResource(R.string.tool_template), onSelect)
        ToolButton(EditorTool.BORDER, selected, stringResource(R.string.tool_border), onSelect)
        ToolButton(EditorTool.RATIO, selected, stringResource(R.string.tool_ratio), onSelect)
        ToolButton(EditorTool.BACKGROUND, selected, stringResource(R.string.tool_background), onSelect)
    }
}

@Composable
private fun ToolButton(
    tool: EditorTool,
    selected: EditorTool,
    label: String,
    onSelect: (EditorTool) -> Unit,
) {
    val active = tool == selected
    val color = if (active) EditorBlue else Color.White
    Column(
        modifier = Modifier
            .width(72.dp)
            .fillMaxHeight()
            .clickable { onSelect(tool) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val stroke = Stroke(width = 2.dp.toPx())
            when (tool) {
                EditorTool.TEMPLATE -> {
                    drawRect(color, style = stroke)
                    drawLine(color, Offset(size.width * 0.5f, 0f), Offset(size.width * 0.5f, size.height), 2.dp.toPx())
                    drawLine(color, Offset(0f, size.height * 0.5f), Offset(size.width * 0.5f, size.height * 0.5f), 2.dp.toPx())
                }
                EditorTool.BORDER -> {
                    drawLine(color, Offset(0f, size.height * 0.3f), Offset(size.width, size.height * 0.3f), 2.dp.toPx())
                    drawLine(color, Offset(0f, size.height * 0.7f), Offset(size.width, size.height * 0.7f), 2.dp.toPx())
                    drawCircle(color, radius = 3.dp.toPx(), center = Offset(size.width * 0.35f, size.height * 0.3f))
                    drawCircle(color, radius = 3.dp.toPx(), center = Offset(size.width * 0.7f, size.height * 0.7f))
                }
                EditorTool.RATIO -> {
                    drawRect(color, style = stroke)
                    drawRect(
                        color = color,
                        topLeft = Offset(size.width * 0.28f, size.height * 0.28f),
                        size = Size(size.width * 0.72f, size.height * 0.72f),
                        style = stroke,
                    )
                }
                EditorTool.BACKGROUND -> {
                    drawRect(color, style = stroke)
                    drawLine(color, Offset(size.width * 0.2f, size.height * 0.8f), Offset(size.width * 0.8f, size.height * 0.2f), 2.dp.toPx())
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(text = label, color = color, fontSize = 12.sp)
    }
}

@Composable
private fun PhotoToolbar(
    waitingForSwap: Boolean,
    onSwap: () -> Unit,
    onFit: () -> Unit,
    onRotate: () -> Unit,
    onDelete: () -> Unit,
    onComingSoon: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .background(EditorBlack)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PhotoToolButton(
            label = stringResource(R.string.photo_swap),
            active = waitingForSwap,
            onClick = onSwap,
            iconRes = R.mipmap.photo_swap,
        )
        PhotoToolButton(stringResource(R.string.photo_fit), false, onFit) { color ->
            drawRect(color, style = Stroke(2.dp.toPx()))
            drawLine(color, Offset(size.width * 0.2f, size.height * 0.5f), Offset(size.width * 0.8f, size.height * 0.5f), 2.dp.toPx())
        }
        PhotoToolButton(stringResource(R.string.photo_crop), false, onComingSoon) { color ->
            drawRect(
                color = color,
                topLeft = Offset(size.width * 0.2f, size.height * 0.2f),
                size = Size(size.width * 0.6f, size.height * 0.6f),
                style = Stroke(2.dp.toPx()),
            )
        }
        PhotoToolButton(stringResource(R.string.photo_filter), false, onComingSoon) { color ->
            drawCircle(color, radius = size.minDimension * 0.28f, style = Stroke(2.dp.toPx()))
        }
        PhotoToolButton(stringResource(R.string.photo_adjust), false, onComingSoon) { color ->
            drawLine(color, Offset(0f, size.height * 0.35f), Offset(size.width, size.height * 0.35f), 2.dp.toPx())
            drawLine(color, Offset(0f, size.height * 0.65f), Offset(size.width, size.height * 0.65f), 2.dp.toPx())
        }
        PhotoToolButton(stringResource(R.string.photo_mosaic), false, onComingSoon) { color ->
            drawRect(color, style = Stroke(2.dp.toPx()))
            drawLine(color, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 2.dp.toPx())
            drawLine(color, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 2.dp.toPx())
        }
        PhotoToolButton(stringResource(R.string.photo_delete), false, onDelete) { color ->
            drawRect(
                color = color,
                topLeft = Offset(size.width * 0.25f, size.height * 0.3f),
                size = Size(size.width * 0.5f, size.height * 0.55f),
                style = Stroke(2.dp.toPx()),
            )
        }
        PhotoToolButton(stringResource(R.string.photo_rotate), false, onRotate) { color ->
            drawCircle(color, radius = size.minDimension * 0.32f, style = Stroke(2.dp.toPx()))
        }
    }
}

@Composable
private fun PhotoToolButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.drawscope.DrawScope.(Color) -> Unit,
) {
    val color = if (active) EditorBlue else Color.White
    PhotoToolButtonLayout(label = label, color = color, onClick = onClick) {
        Canvas(modifier = Modifier.size(28.dp)) { icon(color) }
    }
}

@Composable
private fun PhotoToolButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    iconRes: Int,
) {
    val color = if (active) EditorBlue else Color.White
    PhotoToolButtonLayout(label = label, color = color, onClick = onClick) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = label,
            modifier = Modifier.size(28.dp),
            colorFilter = ColorFilter.tint(color),
        )
    }
}

@Composable
private fun PhotoToolButtonLayout(
    label: String,
    color: Color,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(72.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        icon()
        Spacer(Modifier.height(6.dp))
        Text(text = label, color = color, fontSize = 12.sp)
    }
}

@Composable
private fun CollagePreview(
    state: CollageUiState,
    onCellTapped: (Int) -> Unit,
    onTransformSelected: (Float, Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    Canvas(
        modifier = modifier
            .pointerInput(state.template, state.ratio, state.outerFraction, state.innerFraction, state.selectedCell) {
                detectTapGestures { offset ->
                    val cells = layoutCollage(
                        canvasWidth = size.width.toFloat(),
                        canvasHeight = size.height.toFloat(),
                        cells = state.template.cells,
                        outerFraction = state.outerFraction,
                        innerFraction = state.innerFraction,
                    )
                    val index = cells.indexOfFirst { it.contains(offset.x, offset.y) }
                    if (index >= 0) onCellTapped(index)
                }
            }
            .pointerInput(state.selectedCell, state.waitingForSwap) {
                if (state.selectedCell != null && !state.waitingForSwap) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        onTransformSelected(zoom, pan.x, pan.y)
                    }
                }
            },
    ) {
        drawRect(state.background)
        val cells = layoutCollage(
            canvasWidth = size.width,
            canvasHeight = size.height,
            cells = state.template.cells,
            outerFraction = state.outerFraction,
            innerFraction = state.innerFraction,
        )
        val shortSide = min(size.width, size.height)
        cells.forEachIndexed { index, cell ->
            val photo = state.photos.getOrNull(index) ?: return@forEachIndexed
            val destWidth = cell.width
            val destHeight = cell.height
            val radius = (state.cornerFraction * shortSide).coerceAtMost(min(destWidth, destHeight) / 2f)
            val drawPhoto = {
                drawContext.canvas.nativeCanvas.let { native ->
                    CollageRenderer.drawPhoto(
                        canvas = native,
                        photo = photo,
                        dest = RectF(cell.left, cell.top, cell.right, cell.bottom),
                        paint = paint,
                    )
                }
            }
            if (radius > 0.5f) {
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = cell.left,
                            top = cell.top,
                            right = cell.right,
                            bottom = cell.bottom,
                            cornerRadius = CornerRadius(radius, radius),
                        ),
                    )
                }
                clipPath(path) { drawPhoto() }
            } else {
                clipRect(cell.left, cell.top, cell.right, cell.bottom) { drawPhoto() }
            }
            if (state.selectedCell == index) {
                drawRect(
                    color = EditorBlue,
                    topLeft = Offset(cell.left, cell.top),
                    size = Size(cell.width, cell.height),
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
        }
    }
}
