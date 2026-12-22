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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import tech.honghu.image_collage.R
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.min
import kotlin.math.roundToInt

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
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) !=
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
        val selectedPhoto = state.selectedCell?.let { state.photos.getOrNull(it) }
        if (state.photos.isEmpty()) {
            EmptyState(
                loading = state.loading,
                onPick = { launchPicker() },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        } else if (state.cropEditing && selectedPhoto != null) {
            CropEditorScreen(
                photo = selectedPhoto,
                applying = state.applyingCrop,
                onCancel = viewModel::cancelCropEditor,
                onConfirm = viewModel::confirmCropEditor,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        } else if (state.mosaicEditing && selectedPhoto != null) {
            MosaicEditorScreen(
                photo = selectedPhoto,
                applying = state.applyingMosaic,
                onCancel = viewModel::cancelMosaicEditor,
                onConfirm = viewModel::confirmMosaicEditor,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        } else if (state.filterEditing && selectedPhoto != null) {
            FilterEditorScreen(
                photo = selectedPhoto,
                selected = state.pendingFilter,
                applying = state.applyingFilter,
                onSelect = viewModel::previewFilter,
                onCancel = viewModel::cancelFilterEditor,
                onConfirm = viewModel::confirmFilterEditor,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        } else if (state.adjustEditing && selectedPhoto != null) {
            AdjustEditorScreen(
                photo = selectedPhoto,
                adjust = state.pendingAdjust,
                applying = state.applyingAdjust,
                onAdjust = viewModel::previewAdjust,
                onCancel = viewModel::cancelAdjustEditor,
                onConfirm = viewModel::confirmAdjustEditor,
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
                onResizeStart = viewModel::startResizeCellEdge,
                onResizeCellEdge = viewModel::resizeCellEdge,
                onResizeEnd = viewModel::endResizeCellEdge,
                onSwap = { viewModel.startSwap(swapHint) },
                onFit = viewModel::toggleFitInside,
                onRotate = viewModel::rotateSelected,
                onDelete = { viewModel.deleteSelected(needMoreMessage) },
                onCrop = viewModel::openCropEditor,
                onFilter = viewModel::openFilterEditor,
                onAdjust = viewModel::openAdjustEditor,
                onMosaic = viewModel::openMosaicEditor,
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
    onResizeStart: () -> Unit,
    onResizeCellEdge: (Int, Int, Float, Float) -> Unit,
    onResizeEnd: () -> Unit,
    onSwap: () -> Unit,
    onFit: () -> Unit,
    onRotate: () -> Unit,
    onDelete: () -> Unit,
    onCrop: () -> Unit,
    onFilter: () -> Unit,
    onAdjust: () -> Unit,
    onMosaic: () -> Unit,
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
            EditorBackButton(onClick = onBack)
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
                    onResizeStart = onResizeStart,
                    onResizeCellEdge = onResizeCellEdge,
                    onResizeEnd = onResizeEnd,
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
                onCrop = onCrop,
                onFilter = onFilter,
                onAdjust = onAdjust,
                onMosaic = onMosaic,
                onComingSoon = onComingSoon,
            )
        } else {
            if (state.tool != null) {
                ToolPanel(
                    state = state,
                    onSelectTemplate = onSelectTemplate,
                    onSelectRatio = onSelectRatio,
                    onOuterChange = onOuterChange,
                    onInnerChange = onInnerChange,
                    onCornerChange = onCornerChange,
                    onBackgroundChange = onBackgroundChange,
                )
            }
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
            null -> Unit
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
                if(template.painterId>0){
                    Image(
                        painter = painterResource(template.painterId),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        colorFilter = ColorFilter.tint(if (isSelected) EditorBlue else Color.White),
                    )
                }else{
                    TemplateThumb(template = template, selected = isSelected)
                }
            }
        }
    }
}

@Composable
private fun TemplateThumb(template: CollageTemplate, selected: Boolean) {
    val color = if (selected) EditorBlue else Color.White
    Canvas(modifier = Modifier.fillMaxSize()) {
        val laidOut = layoutCollage(
            canvasWidth = size.width,
            canvasHeight = size.height,
            cells = template.cells,
            outerFraction = 0.04f,
            innerFraction = 0.08f,
        )
        laidOut.forEach { cell ->
            val path = Path().apply {
                cell.points.forEachIndexed { index, point ->
                    if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                }
                close()
            }
            drawPath(
                path = path,
                color = color,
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
        when (kind) {
            BorderKind.OUTER -> {
                Image(
                    painter = painterResource(R.mipmap.tool_border_outter),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    colorFilter = ColorFilter.tint(Color.White),
                )
            }

            BorderKind.INNER -> {
                Image(
                    painter = painterResource(R.mipmap.tool_border_inner),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    colorFilter = ColorFilter.tint(Color.White),
                )
            }

            BorderKind.CORNER -> {
                Image(
                    painter = painterResource(R.mipmap.tool_border_corner),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    colorFilter = ColorFilter.tint(Color.White),
                )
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
    selected: EditorTool?,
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
        PhotoToolButton(
            label = stringResource(R.string.tool_template),
            active = selected == EditorTool.TEMPLATE,
            onClick = { onSelect(EditorTool.TEMPLATE) },
            iconRes = if (selected == EditorTool.TEMPLATE) R.mipmap.tool_template_selected else R.mipmap.tool_template,
        )
        PhotoToolButton(
            label = stringResource(R.string.tool_border),
            active = selected == EditorTool.BORDER,
            onClick = { onSelect(EditorTool.BORDER) },
            iconRes = if (selected == EditorTool.BORDER) R.mipmap.tool_border_selected else R.mipmap.tool_border,
        )
        PhotoToolButton(
            label = stringResource(R.string.tool_ratio),
            active = selected == EditorTool.RATIO,
            onClick = { onSelect(EditorTool.RATIO) },
            iconRes = if (selected == EditorTool.RATIO) R.mipmap.tool_ratio_selected else R.mipmap.tool_ratio,
        )
        PhotoToolButton(
            label = stringResource(R.string.tool_background),
            active = selected == EditorTool.BACKGROUND,
            onClick = { onSelect(EditorTool.BACKGROUND) },
            iconRes = if (selected == EditorTool.BACKGROUND) R.mipmap.tool_background_selected else R.mipmap.tool_background,
        )
    }
}

@Composable
private fun PhotoToolbar(
    waitingForSwap: Boolean,
    onSwap: () -> Unit,
    onFit: () -> Unit,
    onRotate: () -> Unit,
    onDelete: () -> Unit,
    onCrop: () -> Unit,
    onFilter: () -> Unit,
    onAdjust: () -> Unit,
    onMosaic: () -> Unit,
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
        PhotoToolButton(stringResource(R.string.photo_fit), false, onFit, R.mipmap.photo_fit)
        PhotoToolButton(
            stringResource(R.string.photo_crop),
            false,
            onCrop,
            R.mipmap.photo_crop,
        )
        PhotoToolButton(
            stringResource(R.string.photo_filter),
            false,
            onFilter,
            R.mipmap.photo_filter
        )
        PhotoToolButton(
            stringResource(R.string.photo_adjust),
            false,
            onAdjust,
            R.mipmap.photo_adjust
        )
        PhotoToolButton(
            stringResource(R.string.photo_mosaic),
            false,
            onMosaic,
            R.mipmap.photo_mosaic
        )
        PhotoToolButton(
            stringResource(R.string.photo_delete),
            false,
            onDelete,
            R.mipmap.photo_delete
        )
        PhotoToolButton(
            stringResource(R.string.photo_rotate),
            false,
            onRotate,
            R.mipmap.photo_rotate
        )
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
    onResizeStart: () -> Unit,
    onResizeCellEdge: (Int, Int, Float, Float) -> Unit,
    onResizeEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val horizontalHandle = ImageBitmap.imageResource(R.mipmap.resize_horizontal)
    val verticalHandle = ImageBitmap.imageResource(R.mipmap.resize_vertical)
    val currentState = rememberUpdatedState(state)
    val currentOnCellTapped = rememberUpdatedState(onCellTapped)
    val currentOnTransformSelected = rememberUpdatedState(onTransformSelected)
    val currentOnResizeStart = rememberUpdatedState(onResizeStart)
    val currentOnResizeCellEdge = rememberUpdatedState(onResizeCellEdge)
    val currentOnResizeEnd = rememberUpdatedState(onResizeEnd)
    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val snapshot = currentState.value
                    val cells = layoutCollage(
                        canvasWidth = size.width.toFloat(),
                        canvasHeight = size.height.toFloat(),
                        cells = snapshot.cells,
                        outerFraction = snapshot.outerFraction,
                        innerFraction = snapshot.innerFraction,
                    )
                    val index = cells.indexOfFirst { it.contains(offset.x, offset.y) }
                    if (index >= 0) currentOnCellTapped.value(index)
                }
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val snapshot = currentState.value
                    if (snapshot.selectedCell != null && !snapshot.waitingForSwap) {
                        currentOnTransformSelected.value(zoom, pan.x, pan.y)
                    }
                }
            }
            .pointerInput(Unit) {
                val handleHitRadius = 40.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val snapshot = currentState.value
                    val selectedCell = snapshot.selectedCell
                    if (selectedCell == null || snapshot.waitingForSwap) return@awaitEachGesture
                    val laidOut = layoutCollage(
                        canvasWidth = size.width.toFloat(),
                        canvasHeight = size.height.toFloat(),
                        cells = snapshot.cells,
                        outerFraction = snapshot.outerFraction,
                        innerFraction = snapshot.innerFraction,
                    )
                    val handle = resizeHandles(snapshot.cells, selectedCell).firstOrNull { candidate ->
                        val center = handleCenter(laidOut, candidate) ?: return@firstOrNull false
                        val dx = down.position.x - center.x
                        val dy = down.position.y - center.y
                        dx * dx + dy * dy <= handleHitRadius * handleHitRadius
                    } ?: return@awaitEachGesture
                    down.consume()
                    currentOnResizeStart.value()
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (change.changedToUp() || !change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                            currentOnResizeCellEdge.value(
                                handle.cellIndex,
                                handle.edgeIndex,
                                (change.position.x - down.position.x) / size.width.toFloat(),
                                (change.position.y - down.position.y) / size.height.toFloat(),
                            )
                        }
                    } finally {
                        currentOnResizeEnd.value()
                    }
                }
            },
    ) {
        drawRect(state.background)
        val cells = layoutCollage(
            canvasWidth = size.width,
            canvasHeight = size.height,
            cells = state.cells,
            outerFraction = state.outerFraction,
            innerFraction = state.innerFraction,
        )
        val shortSide = min(size.width, size.height)
        cells.forEachIndexed { index, cell ->
            val photo = state.photos.getOrNull(index) ?: return@forEachIndexed
            val destWidth = cell.width
            val destHeight = cell.height
            val radius =
                (state.cornerFraction * shortSide).coerceAtMost(min(destWidth, destHeight) / 2f)
            val cellPath = Path().apply {
                cell.points.forEachIndexed { pointIndex, point ->
                    if (pointIndex == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                }
                close()
            }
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
            clipPath(cellPath) {
                if (cell.isAxisAlignedRect && radius > 0.5f) {
                    val roundPath = Path().apply {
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
                    clipPath(roundPath) { drawPhoto() }
                } else {
                    drawPhoto()
                }
            }
            if (state.selectedCell == index) {
                drawPath(
                    path = cellPath,
                    color = EditorBlue,
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
        }
        val selectedCell = state.selectedCell
        if (selectedCell != null && !state.waitingForSwap) {
            val handlePx = 32.dp.toPx()
            resizeHandles(state.cells, selectedCell).forEach { handle ->
                val center = handleCenter(cells, handle) ?: return@forEach
                val icon = if (handle.axis == ResizeAxis.Horizontal) horizontalHandle else verticalHandle
                drawImage(
                    image = icon,
                    dstOffset = IntOffset(
                        x = (center.x - handlePx / 2f).roundToInt(),
                        y = (center.y - handlePx / 2f).roundToInt(),
                    ),
                    dstSize = IntSize(handlePx.roundToInt(), handlePx.roundToInt()),
                )
            }
        }
    }
}

private fun handleCenter(laidOut: List<LayoutCell>, handle: ResizeHandle): LayoutPoint? {
    val cell = laidOut.getOrNull(handle.cellIndex) ?: return null
    if (handle.edgeIndex !in cell.points.indices) return null
    val start = cell.points[handle.edgeIndex]
    val end = cell.points[(handle.edgeIndex + 1) % cell.points.size]
    return LayoutPoint(
        x = (start.x + end.x) / 2f,
        y = (start.y + end.y) / 2f,
    )
}
