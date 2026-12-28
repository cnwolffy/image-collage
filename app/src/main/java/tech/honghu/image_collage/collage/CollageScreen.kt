package tech.honghu.image_collage.collage

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.hypot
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
fun CollageScreen(
    session: EditorSession = EditorSession.COLLAGE,
    onExit: () -> Unit = {},
    viewModel: CollageViewModel = viewModel(),
) {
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
    val photosFullMessage = stringResource(R.string.photos_full)
    val albumPermissionDeniedMessage = stringResource(R.string.album_permission_denied)
    var addingPhotos by remember { mutableStateOf(false) }
    var albumOpen by remember { mutableStateOf(false) }
    var albumMaxSelect by remember { mutableIntStateOf(CollageUiState.MAX_PHOTOS) }
    var albumMinSelect by remember { mutableIntStateOf(2) }
    var pickerRequested by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = CollageUiState.MAX_PHOTOS),
    ) { uris ->
        if (addingPhotos) {
            viewModel.onPhotosAdded(uris, photosFullMessage, loadFailedMessage)
        } else if (uris.isEmpty() && viewModel.uiState.value.photos.isEmpty()) {
            onExit()
        } else {
            viewModel.onPhotosPicked(uris, needMoreMessage, loadFailedMessage)
        }
        addingPhotos = false
    }

    val singlePhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.onPhotosAdded(listOf(uri), photosFullMessage, loadFailedMessage)
        }
        addingPhotos = false
    }

    val editPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.onPhotoPickedForEdit(uri, loadFailedMessage)
        } else if (viewModel.uiState.value.photos.isEmpty()) {
            onExit()
        }
        addingPhotos = false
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

    val albumPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        albumOpen = true
        if (!PhotoAlbumPermission.granted(context)) {
            viewModel.showMessage(albumPermissionDeniedMessage)
        }
    }

    val latestAddingPhotos = rememberUpdatedState(addingPhotos)
    val latestAlbumMaxSelect = rememberUpdatedState(albumMaxSelect)

    fun onFilePhotosPicked(uris: List<Uri>) {
        if (uris.isEmpty()) {
            if (viewModel.uiState.value.photos.isEmpty()) onExit()
            return
        }
        val limited = uris.take(latestAlbumMaxSelect.value)
        albumOpen = false
        if (latestAddingPhotos.value) {
            viewModel.onPhotosAdded(limited, photosFullMessage, loadFailedMessage)
        } else {
            viewModel.onPhotosPicked(limited, needMoreMessage, loadFailedMessage)
        }
        addingPhotos = false
    }

    val filePhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        onFilePhotosPicked(uris)
    }

    val singleFilePhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        onFilePhotosPicked(listOfNotNull(uri))
    }

    fun openAlbumFallback(adding: Boolean, maxSelect: Int, minSelect: Int) {
        addingPhotos = adding
        albumMaxSelect = maxSelect
        albumMinSelect = minSelect
        if (PhotoAlbumPermission.granted(context)) {
            albumOpen = true
        } else {
            albumPermissionLauncher.launch(PhotoAlbumPermission.name())
        }
    }

    fun launchPicker() {
        addingPhotos = false
        pickerRequested = true
        if (session == EditorSession.PHOTO_EDIT) {
            if (ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context)) {
                editPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            } else {
                openAlbumFallback(adding = false, maxSelect = 1, minSelect = 1)
            }
            return
        }
        if (ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context)) {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } else {
            openAlbumFallback(adding = false, maxSelect = CollageUiState.MAX_PHOTOS, minSelect = 2)
        }
    }

    fun launchAddPhotos() {
        val remaining = state.remainingSlots
        if (remaining <= 0) {
            viewModel.showMessage(photosFullMessage)
            viewModel.dismissMoreMenu()
            return
        }
        addingPhotos = true
        if (ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context)) {
            val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            if (remaining == 1) {
                singlePhotoPicker.launch(request)
            } else {
                photoPicker.launch(request)
            }
        } else {
            openAlbumFallback(adding = true, maxSelect = remaining, minSelect = 1)
        }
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

    remember(session) {
        viewModel.startSession(session)
        pickerRequested = false
        session
    }

    LaunchedEffect(session, state.photos.isEmpty(), albumOpen, state.loading, pickerRequested) {
        if (state.photos.isEmpty() && !albumOpen && !state.loading && !pickerRequested) {
            launchPicker()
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
            ?: state.photos.firstOrNull().takeIf { state.photoEdit }
        if (albumOpen) {
            BackHandler {
                albumOpen = false
                addingPhotos = false
            }
            PhotoAlbumScreen(
                maxSelect = albumMaxSelect,
                minSelect = albumMinSelect,
                onCancel = {
                    albumOpen = false
                    addingPhotos = false
                    if (viewModel.uiState.value.photos.isEmpty()) {
                        onExit()
                    }
                },
                onConfirm = { uris ->
                    albumOpen = false
                    if (addingPhotos) {
                        viewModel.onPhotosAdded(uris, photosFullMessage, loadFailedMessage)
                    } else {
                        viewModel.onPhotosPicked(uris, needMoreMessage, loadFailedMessage)
                    }
                    addingPhotos = false
                },
                onPickFromFiles = {
                    if (albumMaxSelect == 1) {
                        singleFilePhotoPicker.launch(arrayOf("image/*"))
                    } else {
                        filePhotoPicker.launch(arrayOf("image/*"))
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        } else if (state.photos.isEmpty()) {
            BackHandler(onBack = onExit)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = EditorBlue)
            }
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
        } else if (state.filterEditing && !state.editingAllPhotos && selectedPhoto != null) {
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
        } else if (state.adjustEditing && !state.editingAllPhotos && selectedPhoto != null) {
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
        } else if (state.textInputOpen) {
            BackHandler(onBack = viewModel::cancelTextInput)
            TextInputScreen(
                value = state.textInputValue,
                onValueChange = viewModel::updateTextInput,
                onCancel = viewModel::cancelTextInput,
                onConfirm = viewModel::confirmTextInput,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        } else {
            BackHandler {
                when {
                    state.editingAllPhotos && state.filterEditing -> viewModel.cancelFilterEditor()
                    state.editingAllPhotos && state.adjustEditing -> viewModel.cancelAdjustEditor()
                    state.doodleEditing -> viewModel.cancelDoodleEditor()
                    state.textToolbarOpen -> viewModel.closeTextToolbar()
                    state.moreMenuOpen -> viewModel.dismissMoreMenu()
                    else -> {
                        viewModel.clearCollage()
                        onExit()
                    }
                }
            }
            EditorContent(
                state = state,
                photoEdit = state.photoEdit,
                onBack = {
                    when {
                        state.editingAllPhotos && state.filterEditing -> viewModel.cancelFilterEditor()
                        state.editingAllPhotos && state.adjustEditing -> viewModel.cancelAdjustEditor()
                        state.doodleEditing -> viewModel.cancelDoodleEditor()
                        state.textToolbarOpen -> viewModel.closeTextToolbar()
                        state.moreMenuOpen -> viewModel.dismissMoreMenu()
                        else -> {
                            viewModel.clearCollage()
                            onExit()
                        }
                    }
                },
                onSave = {
                    when {
                        state.editingAllPhotos && state.filterEditing -> viewModel.confirmFilterEditor()
                        state.editingAllPhotos && state.adjustEditing -> viewModel.confirmAdjustEditor()
                        else -> saveCollage()
                    }
                },
                onSelectTool = viewModel::selectTool,
                onToggleMore = viewModel::toggleMoreMenu,
                onGlobalFilter = viewModel::openGlobalFilterEditor,
                onGlobalAdjust = viewModel::openGlobalAdjustEditor,
                onAddPhoto = { launchAddPhotos() },
                onAddText = viewModel::addText,
                onDoodle = viewModel::openDoodleEditor,
                onDoodleCancel = viewModel::cancelDoodleEditor,
                onDoodleConfirm = viewModel::confirmDoodleEditor,
                onDoodleTool = viewModel::setDoodleTool,
                onDoodleColor = viewModel::setDoodleColor,
                onDoodleSize = viewModel::setDoodleSize,
                onDoodleStart = viewModel::startDoodleStroke,
                onDoodleMove = viewModel::appendDoodlePoint,
                onDoodleEnd = viewModel::endDoodleStroke,
                onDoodleUndo = viewModel::undoDoodle,
                onDoodleRedo = viewModel::redoDoodle,
                onDoodleClear = viewModel::clearDoodles,
                onTextEdit = viewModel::openTextInput,
                onTextPanel = viewModel::setTextPanel,
                onTextDone = viewModel::closeTextToolbar,
                onTextColor = { color -> viewModel.updateSelectedText { it.copy(color = color) } },
                onTextFont = { font -> viewModel.updateSelectedText { it.copy(font = font) } },
                onTextStrokeColor = { color ->
                    viewModel.updateSelectedText {
                        it.copy(
                            strokeColor = color,
                            strokeWidth = if (color == null) 0f else it.strokeWidth.coerceAtLeast(1f),
                        )
                    }
                },
                onTextStrokeWidth = { width -> viewModel.updateSelectedText { it.copy(strokeWidth = width) } },
                onTextShadowColor = { color ->
                    viewModel.updateSelectedText {
                        if (color == null) {
                            it.copy(shadowEnabled = false, shadowOffset = 0f, shadowBlur = 0f)
                        } else {
                            it.copy(
                                shadowEnabled = true,
                                shadowColor = color,
                                shadowBlur = if (it.shadowEnabled) it.shadowBlur.coerceAtLeast(1f) else 1f,
                                shadowOffset = if (it.shadowEnabled && it.shadowOffset != 0f) {
                                    it.shadowOffset
                                } else {
                                    4f
                                },
                            )
                        }
                    }
                },
                onTextShadowOffset = { offset ->
                    viewModel.updateSelectedText {
                        it.copy(
                            shadowEnabled = true,
                            shadowOffset = offset,
                            shadowBlur = it.shadowBlur.coerceAtLeast(1f),
                        )
                    }
                },
                onTextShadowBlur = { blur ->
                    viewModel.updateSelectedText {
                        it.copy(
                            shadowEnabled = true,
                            shadowBlur = blur,
                            shadowOffset = if (it.shadowEnabled && it.shadowOffset != 0f) it.shadowOffset else 4f,
                        )
                    }
                },
                onTextBackground = { color -> viewModel.updateSelectedText { it.copy(backgroundColor = color) } },
                onTextAlign = { align -> viewModel.updateSelectedText { it.copy(align = align) } },
                onTextSelected = viewModel::selectText,
                onTextDeselected = viewModel::closeTextToolbar,
                onTextTransform = viewModel::transformSelectedText,
                onTextDelete = viewModel::requestDeleteText,
                onTextDeleteConfirm = viewModel::confirmDeleteText,
                onTextDeleteCancel = viewModel::cancelDeleteText,
                onPreviewSize = viewModel::setPreviewSize,
                onPreviewFilter = viewModel::previewFilter,
                onPreviewAdjust = viewModel::previewAdjust,
                onSelectTemplate = viewModel::selectTemplate,
                onSelectRatio = viewModel::selectRatio,
                onOuterChange = viewModel::setOuter,
                onInnerChange = viewModel::setInner,
                onCornerChange = viewModel::setCorner,
                onBackgroundChange = viewModel::setBackground,
                onCellTapped = viewModel::onCellTapped,
                onClearSelection = viewModel::clearSelection,
                onTransformSelected = viewModel::transformSelected,
                onResizeStart = viewModel::startResizeCellEdge,
                onResizeCellEdge = viewModel::resizeCellEdge,
                onResizeEnd = viewModel::endResizeCellEdge,
                onSwap = { viewModel.startSwap(swapHint) },
                onFit = viewModel::toggleFitInside,
                onRotate = viewModel::rotateSelected,
                onMirror = viewModel::toggleMirror,
                onFlip = viewModel::toggleFlip,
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
    photoEdit: Boolean,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onSelectTool: (EditorTool) -> Unit,
    onToggleMore: () -> Unit,
    onGlobalFilter: () -> Unit,
    onGlobalAdjust: () -> Unit,
    onAddPhoto: () -> Unit,
    onAddText: () -> Unit,
    onDoodle: () -> Unit,
    onDoodleCancel: () -> Unit,
    onDoodleConfirm: () -> Unit,
    onDoodleTool: (DoodleTool) -> Unit,
    onDoodleColor: (Int) -> Unit,
    onDoodleSize: (Int) -> Unit,
    onDoodleStart: (Float, Float) -> Unit,
    onDoodleMove: (Float, Float) -> Unit,
    onDoodleEnd: () -> Unit,
    onDoodleUndo: () -> Unit,
    onDoodleRedo: () -> Unit,
    onDoodleClear: () -> Unit,
    onTextEdit: () -> Unit,
    onTextPanel: (TextPanel) -> Unit,
    onTextDone: () -> Unit,
    onTextColor: (Int) -> Unit,
    onTextFont: (TextFont) -> Unit,
    onTextStrokeColor: (Int?) -> Unit,
    onTextStrokeWidth: (Float) -> Unit,
    onTextShadowColor: (Int?) -> Unit,
    onTextShadowOffset: (Float) -> Unit,
    onTextShadowBlur: (Float) -> Unit,
    onTextBackground: (Int?) -> Unit,
    onTextAlign: (TextAlign) -> Unit,
    onTextSelected: (Long) -> Unit,
    onTextDeselected: () -> Unit,
    onTextTransform: (Float, Float, Float, Float) -> Unit,
    onTextDelete: () -> Unit,
    onTextDeleteConfirm: () -> Unit,
    onTextDeleteCancel: () -> Unit,
    onPreviewSize: (Float, Float) -> Unit,
    onPreviewFilter: (PhotoFilter) -> Unit,
    onPreviewAdjust: (PhotoAdjust) -> Unit,
    onSelectTemplate: (CollageTemplate) -> Unit,
    onSelectRatio: (CollageRatio) -> Unit,
    onOuterChange: (Float) -> Unit,
    onInnerChange: (Float) -> Unit,
    onCornerChange: (Float) -> Unit,
    onBackgroundChange: (Color) -> Unit,
    onCellTapped: (Int) -> Unit,
    onClearSelection: () -> Unit,
    onTransformSelected: (Float, Float, Float) -> Unit,
    onResizeStart: () -> Unit,
    onResizeCellEdge: (Int, Int, Float, Float) -> Unit,
    onResizeEnd: () -> Unit,
    onSwap: () -> Unit,
    onFit: () -> Unit,
    onRotate: () -> Unit,
    onMirror: () -> Unit,
    onFlip: () -> Unit,
    onDelete: () -> Unit,
    onCrop: () -> Unit,
    onFilter: () -> Unit,
    onAdjust: () -> Unit,
    onMosaic: () -> Unit,
    onComingSoon: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val globalFilterEditing = state.editingAllPhotos && state.filterEditing
    val globalAdjustEditing = state.editingAllPhotos && state.adjustEditing
    val globalEditing = globalFilterEditing || globalAdjustEditing
    val applyingGlobal = state.applyingFilter || state.applyingAdjust
    var previewBitmaps by remember { mutableStateOf<List<Bitmap>?>(null) }
    var thumbnails by remember { mutableStateOf<Map<PhotoFilter, Bitmap>>(emptyMap()) }
    var adjustKind by remember { mutableStateOf(AdjustKind.BRIGHTNESS) }
    var draggingAdjust by remember { mutableStateOf(false) }
    val draggingAdjustNow = remember { booleanArrayOf(false) }
    var liveAdjust by remember { mutableStateOf(state.pendingAdjust) }
    val latestPreviewBitmaps = rememberUpdatedState(previewBitmaps)
    val latestThumbnails = rememberUpdatedState(thumbnails)
    val previewAdjust = if (draggingAdjust) liveAdjust else state.pendingAdjust

    BackHandler(
        enabled = state.moreMenuOpen || globalEditing || state.textToolbarOpen || state.doodleEditing,
        onBack = onBack,
    )

    LaunchedEffect(state.pendingAdjust, globalAdjustEditing) {
        if (!draggingAdjust) liveAdjust = state.pendingAdjust
    }

    LaunchedEffect(
        globalEditing,
        globalFilterEditing,
        state.photos,
        state.pendingFilter,
        previewAdjust,
        draggingAdjust,
    ) {
        if (!globalEditing || (globalAdjustEditing && draggingAdjust)) {
            if (!globalEditing) {
                latestPreviewBitmaps.value?.forEach { bitmap ->
                    if (!bitmap.isRecycled) bitmap.recycle()
                }
                previewBitmaps = null
            }
            return@LaunchedEffect
        }
        val snapshot = state.photos
        val generated = withContext(Dispatchers.Default) {
            snapshot.map { photo ->
                val filter = if (globalFilterEditing) state.pendingFilter else photo.filter
                val adjust = if (globalFilterEditing) PhotoAdjust.NONE else previewAdjust
                renderAdjustPreview(photo, adjust, maxSide = 720, filter = filter)
            }
        }
        if (!isActive) {
            generated.forEach { bitmap ->
                if (!bitmap.isRecycled) bitmap.recycle()
            }
            return@LaunchedEffect
        }
        val previous = previewBitmaps
        previewBitmaps = generated
        previous?.forEach { bitmap ->
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    LaunchedEffect(globalFilterEditing, state.photos.firstOrNull()?.bitmap) {
        if (!globalFilterEditing) {
            latestThumbnails.value.values.forEach { bitmap ->
                if (!bitmap.isRecycled) bitmap.recycle()
            }
            thumbnails = emptyMap()
            return@LaunchedEffect
        }
        val source = state.photos.firstOrNull()?.bitmap ?: return@LaunchedEffect
        val generated = withContext(Dispatchers.Default) {
            PhotoFilter.strip.associateWith { filter ->
                PhotoFilterEngine.thumbnail(source, filter, size = 120)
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

    DisposableEffect(Unit) {
        onDispose {
            latestPreviewBitmaps.value?.forEach { bitmap ->
                if (!bitmap.isRecycled) bitmap.recycle()
            }
            latestThumbnails.value.values.forEach { bitmap ->
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }

    val previewPhotos = previewBitmaps?.takeIf { it.size == state.photos.size }?.let { bitmaps ->
        state.photos.mapIndexed { index, photo ->
            photo.copy(
                bitmap = bitmaps[index],
                filteredBitmap = null,
                mosaicBitmap = null,
            )
        }
    }
    val previewState = if (globalEditing && previewPhotos != null) {
        state.copy(photos = previewPhotos, selectedCell = null)
    } else if (globalEditing) {
        state.copy(selectedCell = null)
    } else {
        state
    }

    Column(modifier = modifier.background(EditorBlack)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.doodleEditing) {
                Image(
                    painter = painterResource(R.mipmap.cancel),
                    contentDescription = stringResource(R.string.text_delete_cancel),
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(onClick = onDoodleCancel)
                        .padding(12.dp),
                    colorFilter = ColorFilter.tint(Color.White),
                )
            } else {
                EditorBackButton(onClick = onBack, enabled = !applyingGlobal)
            }
            Text(
                text = stringResource(
                    when {
                        state.doodleEditing -> R.string.more_doodle
                        globalFilterEditing -> R.string.photo_filter
                        globalAdjustEditing -> R.string.adjust_title
                        photoEdit -> R.string.edit_title
                        else -> R.string.editor_title
                    },
                ),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            if (state.doodleEditing) {
                Image(
                    painter = painterResource(R.mipmap.confirm),
                    contentDescription = stringResource(R.string.beautify_done),
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(onClick = onDoodleConfirm)
                        .padding(12.dp),
                    colorFilter = ColorFilter.tint(Color.White),
                )
            } else {
                TextButton(
                    onClick = onSave,
                    enabled = if (globalEditing) !applyingGlobal else state.canSave,
                ) {
                    Text(
                        text = stringResource(
                            if (globalEditing) R.string.beautify_done else R.string.save_collage,
                        ),
                        color = if (globalEditing || state.canSave) EditorBlue else EditorMuted,
                        fontSize = 18.sp,
                    )
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clickable(
                    enabled = !globalEditing && !state.doodleEditing && (
                        state.selectedCell != null ||
                            state.selectedTextId != null ||
                            state.tool != null ||
                            state.moreMenuOpen
                        ),
                    onClick = onClearSelection,
                ),
            contentAlignment = Alignment.Center,
        ) {
            val canvasModifier = if (maxWidth / maxHeight > state.previewAspect) {
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(state.previewAspect)
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(state.previewAspect)
            }
            Box(
                modifier = canvasModifier,
                contentAlignment = Alignment.Center,
            ) {
                CollagePreview(
                    state = previewState,
                    onCellTapped = if (globalEditing || state.doodleEditing) ({}) else onCellTapped,
                    onClearSelection = if (globalEditing || state.doodleEditing) ({}) else onClearSelection,
                    onTransformSelected = if (globalEditing || state.doodleEditing) ({ _, _, _ -> }) else onTransformSelected,
                    onResizeStart = if (globalEditing || state.doodleEditing) ({}) else onResizeStart,
                    onResizeCellEdge = if (globalEditing || state.doodleEditing) ({ _, _, _, _ -> }) else onResizeCellEdge,
                    onResizeEnd = if (globalEditing || state.doodleEditing) ({}) else onResizeEnd,
                    onTextSelected = if (globalEditing || state.doodleEditing) ({}) else onTextSelected,
                    onTextDeselected = if (globalEditing || state.doodleEditing) ({}) else onTextDeselected,
                    onTextTransform = if (globalEditing || state.doodleEditing) ({ _, _, _, _ -> }) else onTextTransform,
                    onTextDelete = if (globalEditing || state.doodleEditing) ({}) else onTextDelete,
                    onDoodleStart = onDoodleStart,
                    onDoodleMove = onDoodleMove,
                    onDoodleEnd = onDoodleEnd,
                    onPreviewSize = onPreviewSize,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (state.loading || state.saving || applyingGlobal) {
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

        when {
            globalFilterEditing -> FilterStrip(
                thumbnails = thumbnails,
                selected = state.pendingFilter,
                enabled = !applyingGlobal,
                onSelect = onPreviewFilter,
            )
            globalAdjustEditing -> AdjustControls(
                adjust = liveAdjust,
                selected = adjustKind,
                dragging = draggingAdjust,
                applying = applyingGlobal,
                onSelected = { adjustKind = it },
                onDragging = { dragging ->
                    draggingAdjustNow[0] = dragging
                    draggingAdjust = dragging
                    if (!dragging) onPreviewAdjust(liveAdjust)
                },
                onAdjust = { next ->
                    liveAdjust = next
                    if (!draggingAdjustNow[0]) onPreviewAdjust(next)
                },
            )
            state.doodleEditing -> DoodleToolbar(
                tool = state.doodleTool,
                color = state.doodleColor,
                sizeIndex = state.doodleSizeIndex,
                canUndo = state.doodleDraft.isNotEmpty() || state.doodleClearBackup != null,
                canRedo = state.doodleRedo.isNotEmpty(),
                canClear = state.doodleDraft.isNotEmpty(),
                onTool = onDoodleTool,
                onColor = onDoodleColor,
                onSize = onDoodleSize,
                onUndo = onDoodleUndo,
                onRedo = onDoodleRedo,
                onClear = onDoodleClear,
            )
            state.textToolbarOpen && state.texts.any { it.id == state.selectedTextId } -> {
                val selectedText = state.texts.first { it.id == state.selectedTextId }
                TextStyleToolbar(
                    text = selectedText,
                    panel = state.textPanel,
                    onEdit = onTextEdit,
                    onPanel = onTextPanel,
                    onDone = onTextDone,
                    onColor = onTextColor,
                    onFont = onTextFont,
                    onStrokeColor = onTextStrokeColor,
                    onStrokeWidth = onTextStrokeWidth,
                    onShadowColor = onTextShadowColor,
                    onShadowOffset = onTextShadowOffset,
                    onShadowBlur = onTextShadowBlur,
                    onBackground = onTextBackground,
                    onAlign = onTextAlign,
                )
            }
            state.selectedCell != null -> Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PhotoToolbar(
                    photoEdit = photoEdit,
                    waitingForSwap = state.waitingForSwap,
                    mirrored = state.photos.getOrNull(state.selectedCell)?.flipHorizontal == true,
                    flipped = state.photos.getOrNull(state.selectedCell)?.flipVertical == true,
                    fitInside = state.photos.getOrNull(state.selectedCell)?.fitInside == true,
                    onSwap = onSwap,
                    onFit = onFit,
                    onRotate = onRotate,
                    onMirror = onMirror,
                    onFlip = onFlip,
                    onDelete = onDelete,
                    onCrop = onCrop,
                    onFilter = onFilter,
                    onAdjust = onAdjust,
                    onMosaic = onMosaic,
                    onAddText = onAddText,
                    onDoodle = onDoodle,
                    onComingSoon = onComingSoon,
                )
                Image(
                    painter = painterResource(R.mipmap.hide),
                    contentDescription = stringResource(R.string.photo_hide),
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .size(28.dp)
                        .clickable(onClick = onClearSelection),
                    colorFilter = ColorFilter.tint(Color.White),
                )
            }
            photoEdit -> PhotoToolbar(
                photoEdit = true,
                waitingForSwap = false,
                mirrored = state.photos.firstOrNull()?.flipHorizontal == true,
                flipped = state.photos.firstOrNull()?.flipVertical == true,
                fitInside = true,
                onSwap = onSwap,
                onFit = onFit,
                onRotate = onRotate,
                onMirror = onMirror,
                onFlip = onFlip,
                onDelete = onDelete,
                onCrop = onCrop,
                onFilter = onFilter,
                onAdjust = onAdjust,
                onMosaic = onMosaic,
                onAddText = onAddText,
                onDoodle = onDoodle,
                onComingSoon = onComingSoon,
            )
            else -> {
                when {
                    state.moreMenuOpen -> MoreToolsPanel(
                        onFilter = onGlobalFilter,
                        onAdjust = onGlobalAdjust,
                        onAddText = onAddText,
                        onDoodle = onDoodle,
                        onAddPhoto = onAddPhoto,
                    )
                    state.tool != null -> ToolPanel(
                        state = state,
                        onSelectTemplate = onSelectTemplate,
                        onSelectRatio = onSelectRatio,
                        onOuterChange = onOuterChange,
                        onInnerChange = onInnerChange,
                        onCornerChange = onCornerChange,
                        onBackgroundChange = onBackgroundChange,
                    )
                }
                BottomTools(
                    selected = if (state.moreMenuOpen) null else state.tool,
                    moreOpen = state.moreMenuOpen,
                    onSelect = onSelectTool,
                    onToggleMore = onToggleMore,
                )
            }
        }
        if (state.pendingDeleteText) {
            DeleteTextDialog(
                onConfirm = onTextDeleteConfirm,
                onDismiss = onTextDeleteCancel,
            )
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
            .height(if (state.tool == EditorTool.BORDER) 168.dp else 132.dp)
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

@OptIn(ExperimentalMaterial3Api::class)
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
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
            thumb = {
                Image(
                    painter = painterResource(R.mipmap.slider),
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                )
            },
            track = { sliderState ->
                BorderSliderTrack(sliderState)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BorderSliderTrack(sliderState: SliderState) {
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
            color = Color(0xFF3A3A3A),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = size.height,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = EditorBlue,
            start = Offset(0f, y),
            end = Offset(size.width * fraction, y),
            strokeWidth = size.height,
            cap = StrokeCap.Round,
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
    moreOpen: Boolean,
    onSelect: (EditorTool) -> Unit,
    onToggleMore: () -> Unit,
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
        PhotoToolButton(
            label = stringResource(R.string.tool_more),
            active = moreOpen,
            onClick = onToggleMore,
            iconRes = if (moreOpen) R.mipmap.more_selected else R.mipmap.more,
        )
    }
}

@Composable
private fun MoreToolsPanel(
    onFilter: () -> Unit,
    onAdjust: () -> Unit,
    onAddText: () -> Unit,
    onDoodle: () -> Unit,
    onAddPhoto: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp)
            .background(Color(0xFF0A0A0A)),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MoreToolItem(
            iconRes = R.mipmap.photo_filter,
            label = stringResource(R.string.photo_filter),
            onClick = onFilter,
        )
        MoreToolItem(
            iconRes = R.mipmap.photo_adjust,
            label = stringResource(R.string.photo_adjust),
            onClick = onAdjust,
        )
        MoreToolItem(
            iconRes = R.mipmap.text,
            label = stringResource(R.string.more_text),
            onClick = onAddText,
        )
        MoreToolItem(
            iconRes = R.mipmap.doodle,
            label = stringResource(R.string.more_doodle),
            onClick = onDoodle,
        )
        MoreToolItem(
            iconRes = R.mipmap.add,
            label = stringResource(R.string.more_image),
            onClick = onAddPhoto,
        )
    }
}

@Composable
private fun MoreToolItem(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = label,
            modifier = Modifier.size(32.dp),
            colorFilter = ColorFilter.tint(Color.White),
        )
        Spacer(Modifier.height(8.dp))
        Text(text = label, color = Color.White, fontSize = 14.sp)
    }
}

@Composable
private fun PhotoToolbar(
    photoEdit: Boolean,
    waitingForSwap: Boolean,
    mirrored: Boolean,
    flipped: Boolean,
    fitInside: Boolean,
    onSwap: () -> Unit,
    onFit: () -> Unit,
    onRotate: () -> Unit,
    onMirror: () -> Unit,
    onFlip: () -> Unit,
    onDelete: () -> Unit,
    onCrop: () -> Unit,
    onFilter: () -> Unit,
    onAdjust: () -> Unit,
    onMosaic: () -> Unit,
    onAddText: () -> Unit,
    onDoodle: () -> Unit,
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
        if (!photoEdit) {
            PhotoToolButton(
                label = stringResource(R.string.photo_swap),
                active = waitingForSwap,
                onClick = onSwap,
                iconRes = R.mipmap.photo_swap,
            )
            PhotoToolButton(
                label = stringResource(if (fitInside) R.string.photo_keep_ratio else R.string.photo_fit),
                active = fitInside,
                onClick = onFit,
                iconRes = if (fitInside) R.mipmap.photo_keep_ratio else R.mipmap.photo_fit,
            )
        }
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
        if (!photoEdit) {
            PhotoToolButton(
                stringResource(R.string.photo_delete),
                false,
                onDelete,
                R.mipmap.photo_delete
            )
        }
        PhotoToolButton(
            stringResource(R.string.photo_rotate),
            false,
            onRotate,
            R.mipmap.photo_rotate
        )
        PhotoToolButton(
            label = stringResource(R.string.photo_mirror),
            active = mirrored,
            onClick = onMirror,
            iconRes = R.mipmap.flip,
        )
        PhotoToolButton(
            label = stringResource(R.string.photo_flip),
            active = flipped,
            onClick = onFlip,
            iconRes = R.mipmap.flip,
            iconRotation = 90f,
        )
        if (photoEdit) {
            PhotoToolButton(
                label = stringResource(R.string.more_text),
                active = false,
                onClick = onAddText,
                iconRes = R.mipmap.text,
            )
            PhotoToolButton(
                label = stringResource(R.string.more_doodle),
                active = false,
                onClick = onDoodle,
                iconRes = R.mipmap.doodle,
            )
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
    iconRotation: Float = 0f,
) {
    val color = if (active) EditorBlue else Color.White
    PhotoToolButtonLayout(label = label, color = color, onClick = onClick) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = label,
            modifier = Modifier
                .size(28.dp)
                .graphicsLayer { rotationZ = iconRotation },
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
    onClearSelection: () -> Unit,
    onTextSelected: (Long) -> Unit,
    onTextDeselected: () -> Unit,
    onTextTransform: (Float, Float, Float, Float) -> Unit,
    onTextDelete: () -> Unit,
    onDoodleStart: (Float, Float) -> Unit,
    onDoodleMove: (Float, Float) -> Unit,
    onDoodleEnd: () -> Unit,
    onPreviewSize: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val horizontalHandle = ImageBitmap.imageResource(R.mipmap.resize_horizontal)
    val verticalHandle = ImageBitmap.imageResource(R.mipmap.resize_vertical)
    val density = LocalDensity.current
    val currentState = rememberUpdatedState(state)
    val currentOnCellTapped = rememberUpdatedState(onCellTapped)
    val currentOnTransformSelected = rememberUpdatedState(onTransformSelected)
    val currentOnResizeStart = rememberUpdatedState(onResizeStart)
    val currentOnResizeCellEdge = rememberUpdatedState(onResizeCellEdge)
    val currentOnResizeEnd = rememberUpdatedState(onResizeEnd)
    val currentOnClearSelection = rememberUpdatedState(onClearSelection)
    val currentOnTextSelected = rememberUpdatedState(onTextSelected)
    val currentOnTextDeselected = rememberUpdatedState(onTextDeselected)
    val currentOnTextTransform = rememberUpdatedState(onTextTransform)
    val currentOnTextDelete = rememberUpdatedState(onTextDelete)
    val currentOnDoodleStart = rememberUpdatedState(onDoodleStart)
    val currentOnDoodleMove = rememberUpdatedState(onDoodleMove)
    val currentOnDoodleEnd = rememberUpdatedState(onDoodleEnd)
    val currentOnPreviewSize = rememberUpdatedState(onPreviewSize)
    Canvas(
        modifier = modifier
            .onSizeChanged { size ->
                currentOnPreviewSize.value(size.width.toFloat(), size.height.toFloat())
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        if (currentState.value.selectedTextId != null) {
                            currentOnTextDeselected.value()
                        }
                    },
                    onTap = { offset ->
                        val snapshot = currentState.value
                        if (snapshot.doodleEditing) return@detectTapGestures
                        val canvasWidth = size.width.toFloat()
                        val canvasHeight = size.height.toFloat()
                        val selectedText = snapshot.texts.firstOrNull { it.id == snapshot.selectedTextId }
                        if (selectedText != null) {
                            val handles = CollageTextRenderer.handleCenters(
                                text = selectedText,
                                canvasWidth = canvasWidth,
                                canvasHeight = canvasHeight,
                                density = density.density,
                                scaledDensity = density.fontScale * density.density,
                            )
                            val hit = 28.dp.toPx()
                            if (hypot(offset.x - handles.first.first, offset.y - handles.first.second) <= hit) {
                                currentOnTextDelete.value()
                                return@detectTapGestures
                            }
                        }
                        val hitText = snapshot.texts.asReversed().firstOrNull { text ->
                            CollageTextRenderer.hitTest(
                                text = text,
                                x = offset.x,
                                y = offset.y,
                                canvasWidth = canvasWidth,
                                canvasHeight = canvasHeight,
                                density = density.density,
                                scaledDensity = density.fontScale * density.density,
                            )
                        }
                        if (hitText != null) {
                            currentOnTextSelected.value(hitText.id)
                            return@detectTapGestures
                        }
                        val cells = layoutCollage(
                            canvasWidth = canvasWidth,
                            canvasHeight = canvasHeight,
                            cells = snapshot.cells,
                            outerFraction = snapshot.outerFraction,
                            innerFraction = snapshot.innerFraction,
                        )
                        val index = cells.indexOfFirst { it.contains(offset.x, offset.y) }
                        if (index >= 0) {
                            currentOnCellTapped.value(index)
                        } else {
                            currentOnClearSelection.value()
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, rotation ->
                    val snapshot = currentState.value
                    if (snapshot.doodleEditing) return@detectTransformGestures
                    if (snapshot.selectedTextId != null) {
                        currentOnTextTransform.value(pan.x, pan.y, zoom, rotation)
                    } else if (snapshot.selectedCell != null && !snapshot.waitingForSwap) {
                        currentOnTransformSelected.value(zoom, pan.x, pan.y)
                    }
                }
            }
            .pointerInput(Unit) {
                val handleHitRadius = 28.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val snapshot = currentState.value
                    val selectedText = snapshot.texts.firstOrNull { it.id == snapshot.selectedTextId }
                        ?: return@awaitEachGesture
                    val canvasWidth = size.width.toFloat()
                    val canvasHeight = size.height.toFloat()
                    val handles = CollageTextRenderer.handleCenters(
                        text = selectedText,
                        canvasWidth = canvasWidth,
                        canvasHeight = canvasHeight,
                        density = density.density,
                        scaledDensity = density.fontScale * density.density,
                    )
                    val transform = handles.second
                    if (hypot(down.position.x - transform.first, down.position.y - transform.second) > handleHitRadius) {
                        return@awaitEachGesture
                    }
                    down.consume()
                    val cx = selectedText.centerX * canvasWidth
                    val cy = selectedText.centerY * canvasHeight
                    var lastDistance = CollageTextRenderer.distance(down.position.x, down.position.y, cx, cy)
                    var lastAngle = CollageTextRenderer.angleOf(down.position.x, down.position.y, cx, cy)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (change.changedToUp() || !change.pressed) {
                            change.consume()
                            break
                        }
                        change.consume()
                        val distance = CollageTextRenderer.distance(change.position.x, change.position.y, cx, cy)
                        val angle = CollageTextRenderer.angleOf(change.position.x, change.position.y, cx, cy)
                        val zoom = if (lastDistance > 1f) distance / lastDistance else 1f
                        currentOnTextTransform.value(0f, 0f, zoom, angle - lastAngle)
                        lastDistance = distance
                        lastAngle = angle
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
            }
            .pointerInput(state.doodleEditing) {
                if (!state.doodleEditing) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val height = size.height.toFloat().coerceAtLeast(1f)
                    currentOnDoodleStart.value(down.position.x / width, down.position.y / height)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (change.changedToUp() || !change.pressed) {
                            currentOnDoodleEnd.value()
                            change.consume()
                            break
                        }
                        currentOnDoodleMove.value(change.position.x / width, change.position.y / height)
                        change.consume()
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
        val scaledDensity = density.fontScale * density.density
        state.texts.forEach { text ->
            drawContext.canvas.nativeCanvas.let { native ->
                CollageTextRenderer.draw(
                    canvas = native,
                    text = text,
                    canvasWidth = size.width,
                    canvasHeight = size.height,
                    density = density.density,
                    scaledDensity = scaledDensity,
                )
            }
        }
        val doodleStrokes = if (state.doodleEditing) {
            state.doodleDraft + listOfNotNull(state.doodleLive)
        } else {
            state.doodles
        }
        drawContext.canvas.nativeCanvas.let { native ->
            DoodleRenderer.draw(
                canvas = native,
                strokes = doodleStrokes,
                canvasWidth = size.width,
                canvasHeight = size.height,
                density = density.density,
            )
        }
        val selectedText = state.texts.firstOrNull { it.id == state.selectedTextId }
        if (selectedText != null) {
            val metrics = CollageTextRenderer.metrics(selectedText, density.density, scaledDensity)
            val cx = selectedText.centerX * size.width
            val cy = selectedText.centerY * size.height
            drawContext.canvas.nativeCanvas.let { native ->
                native.save()
                native.translate(cx, cy)
                native.rotate(selectedText.rotation)
                val box = android.graphics.RectF(
                    -metrics.width * selectedText.scale / 2f,
                    -metrics.height * selectedText.scale / 2f,
                    metrics.width * selectedText.scale / 2f,
                    metrics.height * selectedText.scale / 2f,
                )
                val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.parseColor("#3D8BFF")
                    style = Paint.Style.STROKE
                    strokeWidth = 3.dp.toPx()
                }
                native.drawRect(box, border)
                native.restore()
            }
            val handles = CollageTextRenderer.handleCenters(
                text = selectedText,
                canvasWidth = size.width,
                canvasHeight = size.height,
                density = density.density,
                scaledDensity = scaledDensity,
            )
            val handleRadius = 14.dp.toPx()
            drawCircle(color = Color(0xCC888888), radius = handleRadius, center = androidx.compose.ui.geometry.Offset(handles.first.first, handles.first.second))
            drawCircle(color = EditorBlue, radius = handleRadius, center = androidx.compose.ui.geometry.Offset(handles.second.first, handles.second.second))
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
