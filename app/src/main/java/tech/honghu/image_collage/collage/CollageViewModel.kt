package tech.honghu.image_collage.collage

import android.app.Application
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class EditorTool {
    TEMPLATE,
    BORDER,
    RATIO,
    BACKGROUND,
}

enum class EditorSession {
    COLLAGE,
    PHOTO_EDIT,
}

data class CollageUiState(
    val session: EditorSession = EditorSession.COLLAGE,
    val photos: List<CollagePhoto> = emptyList(),
    val template: CollageTemplate = CollageTemplate.TWO_COLUMNS,
    val cells: List<NormCell> = CollageTemplate.TWO_COLUMNS.cells,
    val ratio: CollageRatio = CollageRatio.A4,
    val outerFraction: Float = 0.02f,
    val innerFraction: Float = 0.02f,
    val cornerFraction: Float = 0f,
    val background: Color = Color.White,
    val tool: EditorTool? = null,
    val selectedCell: Int? = null,
    val waitingForSwap: Boolean = false,
    val loading: Boolean = false,
    val saving: Boolean = false,
    val moreMenuOpen: Boolean = false,
    val editingAllPhotos: Boolean = false,
    val globalFilter: PhotoFilter = PhotoFilter.NONE,
    val globalAdjust: PhotoAdjust = PhotoAdjust.NONE,
    val filterEditing: Boolean = false,
    val pendingFilter: PhotoFilter = PhotoFilter.NONE,
    val applyingFilter: Boolean = false,
    val cropEditing: Boolean = false,
    val applyingCrop: Boolean = false,
    val mosaicEditing: Boolean = false,
    val applyingMosaic: Boolean = false,
    val adjustEditing: Boolean = false,
    val pendingAdjust: PhotoAdjust = PhotoAdjust.NONE,
    val applyingAdjust: Boolean = false,
    val texts: List<CollageText> = emptyList(),
    val selectedTextId: Long? = null,
    val textInputOpen: Boolean = false,
    val textInputValue: String = "",
    val textToolbarOpen: Boolean = false,
    val textPanel: TextPanel? = null,
    val pendingDeleteText: Boolean = false,
    val previewWidth: Float = 0f,
    val previewHeight: Float = 0f,
    val doodles: List<DoodleStroke> = emptyList(),
    val doodleEditing: Boolean = false,
    val doodleDraft: List<DoodleStroke> = emptyList(),
    val doodleRedo: List<DoodleStroke> = emptyList(),
    val doodleClearBackup: List<DoodleStroke>? = null,
    val doodleLive: DoodleStroke? = null,
    val doodleTool: DoodleTool = DoodleTool.BRUSH,
    val doodleColor: Int = DoodleGeometry.DEFAULT_COLOR,
    val doodleSizeIndex: Int = DoodleGeometry.DEFAULT_SIZE_INDEX,
    val message: String? = null,
) {
    val remainingSlots: Int
        get() = (MAX_PHOTOS - photos.size).coerceAtLeast(0)

    companion object {
        const val MAX_PHOTOS = 9
    }
    val photoEdit: Boolean
        get() = session == EditorSession.PHOTO_EDIT

    val previewAspect: Float
        get() {
            if (!photoEdit) return ratio.aspect
            val bitmap = photos.firstOrNull()?.displayBitmap ?: return 1f
            return if (bitmap.height <= 0) 1f else bitmap.width.toFloat() / bitmap.height.toFloat()
        }

    val canSave: Boolean
        get() = photos.size >= template.slotCount &&
            photos.isNotEmpty() &&
            !loading &&
            !saving &&
            !filterEditing &&
            !cropEditing &&
            !mosaicEditing &&
            !adjustEditing &&
            !textInputOpen &&
            !doodleEditing
}

class CollageViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(CollageUiState())
    val uiState: StateFlow<CollageUiState> = _uiState.asStateFlow()
    private var resizeStartCells: List<NormCell>? = null
    private var doodleBackup: List<DoodleStroke> = emptyList()
    private var nextTextId = 1L
    private var textInputBackup: CollageText? = null
    private var textInputIsNew = false

    fun showMessage(message: String) {
        _uiState.update { it.copy(message = message) }
    }

    fun startSession(session: EditorSession) {
        val previous = _uiState.value.photos
        resizeStartCells = null
        doodleBackup = emptyList()
        nextTextId = 1L
        textInputBackup = null
        textInputIsNew = false
        _uiState.value = CollageUiState(session = session)
        previous.forEach { it.recycle() }
    }

    fun onPhotosPicked(uris: List<Uri>, needMoreMessage: String, loadFailedMessage: String) {
        if (uris.isEmpty()) return
        if (_uiState.value.photoEdit) {
            onPhotoPickedForEdit(uris.first(), loadFailedMessage)
            return
        }
        if (uris.size < 2) {
            _uiState.update { it.copy(message = needMoreMessage) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, message = null) }
            val loaded = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri -> BitmapLoader.load(getApplication(), uri) }
                    .map { CollagePhoto(bitmap = it) }
            }
            if (loaded.size < 2) {
                loaded.forEach { it.recycle() }
                _uiState.update { it.copy(loading = false, message = loadFailedMessage) }
                return@launch
            }

            val previous = _uiState.value.photos
            val nextTemplate = if (previous.isEmpty()) {
                CollageTemplate.defaultFor(loaded.size)
            } else {
                CollageTemplate.resolve(loaded.size, _uiState.value.template)
            }
            resizeStartCells = null
            _uiState.update {
                it.copy(
                    photos = loaded,
                    template = nextTemplate,
                    cells = nextTemplate.cells,
                    selectedCell = null,
                    waitingForSwap = false,
                    loading = false,
                    tool = null,
                    moreMenuOpen = false,
                    texts = emptyList(),
                    selectedTextId = null,
                    textInputOpen = false,
                    textToolbarOpen = false,
                    textPanel = null,
                    doodles = emptyList(),
                    doodleEditing = false,
                    doodleDraft = emptyList(),
                    doodleRedo = emptyList(),
                    doodleClearBackup = null,
                    doodleLive = null,
                    editingAllPhotos = false,
                    globalFilter = PhotoFilter.NONE,
                    globalAdjust = PhotoAdjust.NONE,
                    filterEditing = false,
                    applyingFilter = false,
                    pendingFilter = PhotoFilter.NONE,
                    cropEditing = false,
                    applyingCrop = false,
                    mosaicEditing = false,
                    applyingMosaic = false,
                    adjustEditing = false,
                    pendingAdjust = PhotoAdjust.NONE,
                    applyingAdjust = false,
                    message = if (loaded.size < uris.size) loadFailedMessage else null,
                )
            }
            previous.forEach { photo ->
                if (loaded.none { it.bitmap === photo.bitmap }) photo.recycle()
            }
        }
    }

    fun onPhotoPickedForEdit(uri: Uri, loadFailedMessage: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, message = null) }
            val loaded = withContext(Dispatchers.IO) {
                BitmapLoader.load(getApplication(), uri)?.let { bitmap ->
                    CollagePhoto(bitmap = bitmap, fitInside = true)
                }
            }
            if (loaded == null) {
                _uiState.update { it.copy(loading = false, message = loadFailedMessage) }
                return@launch
            }
            val previous = _uiState.value.photos
            resizeStartCells = null
            _uiState.update {
                it.copy(
                    session = EditorSession.PHOTO_EDIT,
                    photos = listOf(loaded),
                    template = CollageTemplate.SINGLE,
                    cells = CollageTemplate.SINGLE.cells,
                    outerFraction = 0f,
                    innerFraction = 0f,
                    cornerFraction = 0f,
                    background = Color.Black,
                    selectedCell = 0,
                    waitingForSwap = false,
                    loading = false,
                    tool = null,
                    moreMenuOpen = false,
                    texts = emptyList(),
                    selectedTextId = null,
                    textInputOpen = false,
                    textToolbarOpen = false,
                    textPanel = null,
                    doodles = emptyList(),
                    doodleEditing = false,
                    doodleDraft = emptyList(),
                    doodleRedo = emptyList(),
                    doodleClearBackup = null,
                    doodleLive = null,
                    editingAllPhotos = false,
                    globalFilter = PhotoFilter.NONE,
                    globalAdjust = PhotoAdjust.NONE,
                    filterEditing = false,
                    applyingFilter = false,
                    pendingFilter = PhotoFilter.NONE,
                    cropEditing = false,
                    applyingCrop = false,
                    mosaicEditing = false,
                    applyingMosaic = false,
                    adjustEditing = false,
                    pendingAdjust = PhotoAdjust.NONE,
                    applyingAdjust = false,
                    message = null,
                )
            }
            previous.forEach { photo ->
                if (photo.bitmap !== loaded.bitmap) photo.recycle()
            }
        }
    }

    fun onPhotosAdded(uris: List<Uri>, fullMessage: String, loadFailedMessage: String) {
        val state = _uiState.value
        if (state.photos.isEmpty() || uris.isEmpty() || state.loading) return
        val remaining = state.remainingSlots
        if (remaining <= 0) {
            _uiState.update { it.copy(message = fullMessage, moreMenuOpen = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, message = null, moreMenuOpen = false) }
            val accepted = uris.take(remaining)
            val loaded = withContext(Dispatchers.IO) {
                accepted.mapNotNull { uri -> BitmapLoader.load(getApplication(), uri) }
                    .map { bitmap ->
                        CollagePhoto(bitmap = bitmap)
                    }
            }
            if (loaded.isEmpty()) {
                _uiState.update { it.copy(loading = false, message = loadFailedMessage) }
                return@launch
            }

            val latest = _uiState.value
            val styled = loaded.map { photo ->
                photo.withLooks(latest.globalFilter, latest.globalAdjust)
            }
            val photos = latest.photos + styled
            val nextTemplate = CollageTemplate.resolve(photos.size, latest.template)
            resizeStartCells = null
            _uiState.update {
                it.copy(
                    photos = photos,
                    template = nextTemplate,
                    cells = nextTemplate.cells,
                    selectedCell = null,
                    waitingForSwap = false,
                    loading = false,
                    message = when {
                        loaded.size < accepted.size -> loadFailedMessage
                        uris.size > remaining -> fullMessage
                        else -> null
                    },
                )
            }
        }
    }

    fun selectTemplate(template: CollageTemplate) {
        if (template !in CollageTemplate.availableFor(_uiState.value.photos.size)) return
        resizeStartCells = null
        _uiState.update {
            it.copy(
                template = template,
                cells = template.cells,
                selectedCell = null,
                waitingForSwap = false,
            )
        }
    }

    fun selectRatio(ratio: CollageRatio) {
        _uiState.update { it.copy(ratio = ratio) }
    }

    fun selectTool(tool: EditorTool) {
        _uiState.update {
            it.copy(
                tool = if (it.tool == tool) null else tool,
                selectedCell = null,
                selectedTextId = null,
                textToolbarOpen = false,
                textPanel = null,
                waitingForSwap = false,
                moreMenuOpen = false,
            )
        }
    }

    fun toggleMoreMenu() {
        _uiState.update {
            it.copy(
                moreMenuOpen = !it.moreMenuOpen,
                selectedCell = null,
                selectedTextId = null,
                textToolbarOpen = false,
                textPanel = null,
                waitingForSwap = false,
            )
        }
    }

    fun dismissMoreMenu() {
        if (!_uiState.value.moreMenuOpen) return
        _uiState.update { it.copy(moreMenuOpen = false) }
    }

    fun setOuter(fraction: Float) {
        _uiState.update { it.copy(outerFraction = fraction.coerceIn(0f, 0.08f)) }
    }

    fun setInner(fraction: Float) {
        _uiState.update { it.copy(innerFraction = fraction.coerceIn(0f, 0.08f)) }
    }

    fun setCorner(fraction: Float) {
        _uiState.update { it.copy(cornerFraction = fraction.coerceIn(0f, 0.08f)) }
    }

    fun setBackground(color: Color) {
        _uiState.update { it.copy(background = color) }
    }

    fun onCellTapped(index: Int) {
        val state = _uiState.value
        if (index !in 0 until state.template.slotCount) return
        if (dismissOpenToolPanel()) return
        if (state.waitingForSwap) {
            val selected = state.selectedCell ?: return
            if (index == selected) {
                _uiState.update { it.copy(waitingForSwap = false) }
                return
            }
            val photos = state.photos.toMutableList()
            if (selected < photos.size && index < photos.size) {
                val first = photos[selected]
                photos[selected] = photos[index]
                photos[index] = first
            }
            _uiState.update {
                it.copy(photos = photos, selectedCell = index, waitingForSwap = false)
            }
            return
        }

        _uiState.update {
            it.copy(
                selectedCell = when {
                    state.photoEdit -> 0
                    state.selectedCell == index -> null
                    else -> index
                },
                selectedTextId = null,
                textToolbarOpen = false,
                textPanel = null,
                waitingForSwap = false,
            )
        }
    }

    fun startSwap(swapHint: String) {
        if (_uiState.value.selectedCell == null) return
        _uiState.update { it.copy(waitingForSwap = true, message = swapHint) }
    }

    fun toggleFitInside() {
        updateSelected { it.copy(fitInside = !it.fitInside, userScale = 1f, offsetX = 0f, offsetY = 0f) }
    }

    fun toggleMirror() {
        updateSelected { it.copy(flipHorizontal = !it.flipHorizontal) }
    }

    fun toggleFlip() {
        updateSelected { it.copy(flipVertical = !it.flipVertical) }
    }

    fun openFilterEditor() {
        val state = _uiState.value
        val index = state.selectedCell ?: return
        val photo = state.photos.getOrNull(index) ?: return
        _uiState.update {
            it.copy(
                filterEditing = true,
                editingAllPhotos = false,
                pendingFilter = photo.filter,
                applyingFilter = false,
                waitingForSwap = false,
                moreMenuOpen = false,
            )
        }
    }

    fun openGlobalFilterEditor() {
        val state = _uiState.value
        if (state.photos.isEmpty()) return
        _uiState.update {
            it.copy(
                filterEditing = true,
                editingAllPhotos = true,
                pendingFilter = state.globalFilter,
                pendingAdjust = PhotoAdjust.NONE,
                applyingFilter = false,
                selectedCell = null,
                waitingForSwap = false,
                moreMenuOpen = false,
            )
        }
    }

    fun previewFilter(filter: PhotoFilter) {
        if (!_uiState.value.filterEditing || _uiState.value.applyingFilter) return
        _uiState.update {
            if (it.editingAllPhotos) {
                it.copy(pendingFilter = filter, pendingAdjust = PhotoAdjust.NONE)
            } else {
                it.copy(pendingFilter = filter)
            }
        }
    }

    fun cancelFilterEditor() {
        if (_uiState.value.applyingFilter) return
        _uiState.update {
            it.copy(
                filterEditing = false,
                editingAllPhotos = false,
                pendingFilter = PhotoFilter.NONE,
                applyingFilter = false,
            )
        }
    }

    fun confirmFilterEditor() {
        val state = _uiState.value
        if (!state.filterEditing || state.applyingFilter) return
        if (state.editingAllPhotos) {
            confirmGlobalFilter(state.pendingFilter)
            return
        }
        val index = state.selectedCell ?: return
        val current = state.photos.getOrNull(index) ?: return
        val filter = state.pendingFilter
        if (filter == current.filter &&
            (filter == PhotoFilter.NONE && current.adjust.isIdentity || current.filteredBitmap != null)
        ) {
            _uiState.update {
                it.copy(filterEditing = false, pendingFilter = PhotoFilter.NONE, applyingFilter = false)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(applyingFilter = true) }
            val updated = withContext(Dispatchers.IO) { current.withAppliedFilter(filter) }
            val latest = _uiState.value
            val photos = latest.photos.toMutableList()
            if (index in photos.indices && photos[index].bitmap === current.bitmap) {
                photos[index] = updated
                _uiState.update {
                    it.copy(
                        photos = photos,
                        filterEditing = false,
                        pendingFilter = PhotoFilter.NONE,
                        applyingFilter = false,
                    )
                }
            } else {
                updated.filteredBitmap?.let { filtered ->
                    if (filtered !== updated.bitmap && !filtered.isRecycled) filtered.recycle()
                }
                _uiState.update { it.copy(applyingFilter = false, filterEditing = false) }
            }
        }
    }

    private fun confirmGlobalFilter(filter: PhotoFilter) {
        val state = _uiState.value
        if (state.photos.all { it.filter == filter && it.adjust.isIdentity } &&
            state.globalFilter == filter &&
            state.globalAdjust.isIdentity
        ) {
            _uiState.update {
                it.copy(
                    filterEditing = false,
                    editingAllPhotos = false,
                    pendingFilter = PhotoFilter.NONE,
                    applyingFilter = false,
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(applyingFilter = true) }
            val snapshot = _uiState.value.photos
            val updated = withContext(Dispatchers.IO) {
                snapshot.map { photo -> photo.withLooks(filter, PhotoAdjust.NONE) }
            }
            val latest = _uiState.value
            if (latest.photos.size == snapshot.size &&
                latest.photos.indices.all { latest.photos[it].bitmap === snapshot[it].bitmap }
            ) {
                _uiState.update {
                    it.copy(
                        photos = updated,
                        globalFilter = filter,
                        globalAdjust = PhotoAdjust.NONE,
                        filterEditing = false,
                        editingAllPhotos = false,
                        pendingFilter = PhotoFilter.NONE,
                        applyingFilter = false,
                    )
                }
            } else {
                updated.forEachIndexed { index, photo ->
                    if (photo !== snapshot.getOrNull(index)) {
                        photo.filteredBitmap?.let { processed ->
                            if (processed !== photo.bitmap && !processed.isRecycled) processed.recycle()
                        }
                        photo.mosaicBitmap?.let { mosaic ->
                            if (mosaic !== photo.bitmap && mosaic !== photo.filteredBitmap && !mosaic.isRecycled) {
                                mosaic.recycle()
                            }
                        }
                    }
                }
                _uiState.update {
                    it.copy(applyingFilter = false, filterEditing = false, editingAllPhotos = false)
                }
            }
        }
    }

    fun openCropEditor() {
        val state = _uiState.value
        val index = state.selectedCell ?: return
        if (index !in state.photos.indices) return
        _uiState.update {
            it.copy(
                cropEditing = true,
                applyingCrop = false,
                waitingForSwap = false,
            )
        }
    }

    fun cancelCropEditor() {
        if (_uiState.value.applyingCrop) return
        _uiState.update { it.copy(cropEditing = false, applyingCrop = false) }
    }

    fun confirmCropEditor(rect: CropRect) {
        val state = _uiState.value
        if (!state.cropEditing || state.applyingCrop) return
        val index = state.selectedCell ?: return
        val current = state.photos.getOrNull(index) ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(applyingCrop = true) }
            val updated = withContext(Dispatchers.IO) { current.withCrop(rect) }
            val latest = _uiState.value
            val photos = latest.photos.toMutableList()
            if (index in photos.indices && photos[index].bitmap === current.bitmap) {
                photos[index] = updated
                _uiState.update {
                    it.copy(
                        photos = photos,
                        cropEditing = false,
                        applyingCrop = false,
                    )
                }
                if (updated.bitmap !== current.bitmap) current.recycle()
            } else {
                if (updated.bitmap !== current.bitmap) updated.recycle()
                _uiState.update { it.copy(applyingCrop = false, cropEditing = false) }
            }
        }
    }

    fun openMosaicEditor() {
        val state = _uiState.value
        val index = state.selectedCell ?: return
        if (index !in state.photos.indices) return
        _uiState.update {
            it.copy(
                mosaicEditing = true,
                applyingMosaic = false,
                waitingForSwap = false,
            )
        }
    }

    fun cancelMosaicEditor() {
        if (_uiState.value.applyingMosaic) return
        _uiState.update { it.copy(mosaicEditing = false, applyingMosaic = false) }
    }

    fun confirmMosaicEditor(strokes: List<MosaicStroke>, blockSize: Int) {
        val state = _uiState.value
        if (!state.mosaicEditing || state.applyingMosaic) return
        val index = state.selectedCell ?: return
        val current = state.photos.getOrNull(index) ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(applyingMosaic = true) }
            val updated = withContext(Dispatchers.IO) { current.withMosaic(strokes, blockSize) }
            val latest = _uiState.value
            val photos = latest.photos.toMutableList()
            if (index in photos.indices && photos[index].bitmap === current.bitmap) {
                photos[index] = updated
                _uiState.update {
                    it.copy(
                        photos = photos,
                        mosaicEditing = false,
                        applyingMosaic = false,
                    )
                }
            } else {
                updated.mosaicBitmap?.let { mosaic ->
                    if (mosaic !== updated.bitmap && mosaic !== updated.filteredBitmap && !mosaic.isRecycled) {
                        mosaic.recycle()
                    }
                }
                _uiState.update { it.copy(applyingMosaic = false, mosaicEditing = false) }
            }
        }
    }

    fun openAdjustEditor() {
        val state = _uiState.value
        val index = state.selectedCell ?: return
        val photo = state.photos.getOrNull(index) ?: return
        _uiState.update {
            it.copy(
                adjustEditing = true,
                editingAllPhotos = false,
                pendingAdjust = photo.adjust,
                applyingAdjust = false,
                waitingForSwap = false,
                moreMenuOpen = false,
            )
        }
    }

    fun openGlobalAdjustEditor() {
        val state = _uiState.value
        if (state.photos.isEmpty()) return
        _uiState.update {
            it.copy(
                adjustEditing = true,
                editingAllPhotos = true,
                pendingAdjust = state.globalAdjust,
                applyingAdjust = false,
                selectedCell = null,
                waitingForSwap = false,
                moreMenuOpen = false,
            )
        }
    }

    fun previewAdjust(adjust: PhotoAdjust) {
        if (!_uiState.value.adjustEditing || _uiState.value.applyingAdjust) return
        _uiState.update { it.copy(pendingAdjust = adjust) }
    }

    fun cancelAdjustEditor() {
        if (_uiState.value.applyingAdjust) return
        _uiState.update {
            it.copy(
                adjustEditing = false,
                editingAllPhotos = false,
                pendingAdjust = PhotoAdjust.NONE,
                applyingAdjust = false,
            )
        }
    }

    fun confirmAdjustEditor() {
        val state = _uiState.value
        if (!state.adjustEditing || state.applyingAdjust) return
        if (state.editingAllPhotos) {
            confirmGlobalAdjust(state.pendingAdjust)
            return
        }
        val index = state.selectedCell ?: return
        val current = state.photos.getOrNull(index) ?: return
        val adjust = state.pendingAdjust
        if (adjust == current.adjust) {
            _uiState.update {
                it.copy(adjustEditing = false, pendingAdjust = PhotoAdjust.NONE, applyingAdjust = false)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(applyingAdjust = true) }
            val updated = withContext(Dispatchers.IO) { current.withAppliedAdjust(adjust) }
            val latest = _uiState.value
            val photos = latest.photos.toMutableList()
            if (index in photos.indices && photos[index].bitmap === current.bitmap) {
                photos[index] = updated
                _uiState.update {
                    it.copy(
                        photos = photos,
                        adjustEditing = false,
                        pendingAdjust = PhotoAdjust.NONE,
                        applyingAdjust = false,
                    )
                }
            } else {
                updated.filteredBitmap?.let { processed ->
                    if (processed !== updated.bitmap && !processed.isRecycled) processed.recycle()
                }
                updated.mosaicBitmap?.let { mosaic ->
                    if (mosaic !== updated.bitmap && mosaic !== updated.filteredBitmap && !mosaic.isRecycled) {
                        mosaic.recycle()
                    }
                }
                _uiState.update { it.copy(applyingAdjust = false, adjustEditing = false) }
            }
        }
    }

    private fun confirmGlobalAdjust(adjust: PhotoAdjust) {
        val state = _uiState.value
        if (state.photos.all { it.adjust == adjust } && state.globalAdjust == adjust) {
            _uiState.update {
                it.copy(
                    adjustEditing = false,
                    editingAllPhotos = false,
                    pendingAdjust = PhotoAdjust.NONE,
                    applyingAdjust = false,
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(applyingAdjust = true) }
            val snapshot = _uiState.value.photos
            val updated = withContext(Dispatchers.IO) {
                snapshot.map { photo -> photo.withLooks(photo.filter, adjust) }
            }
            val latest = _uiState.value
            if (latest.photos.size == snapshot.size &&
                latest.photos.indices.all { latest.photos[it].bitmap === snapshot[it].bitmap }
            ) {
                _uiState.update {
                    it.copy(
                        photos = updated,
                        globalAdjust = adjust,
                        adjustEditing = false,
                        editingAllPhotos = false,
                        pendingAdjust = PhotoAdjust.NONE,
                        applyingAdjust = false,
                    )
                }
            } else {
                updated.forEachIndexed { index, photo ->
                    if (photo !== snapshot.getOrNull(index)) {
                        photo.filteredBitmap?.let { processed ->
                            if (processed !== photo.bitmap && !processed.isRecycled) processed.recycle()
                        }
                        photo.mosaicBitmap?.let { mosaic ->
                            if (mosaic !== photo.bitmap && mosaic !== photo.filteredBitmap && !mosaic.isRecycled) {
                                mosaic.recycle()
                            }
                        }
                    }
                }
                _uiState.update {
                    it.copy(applyingAdjust = false, adjustEditing = false, editingAllPhotos = false)
                }
            }
        }
    }

    fun rotateSelected() {
        val state = _uiState.value
        val index = state.selectedCell ?: return
        if (index !in state.photos.indices) return
        val photos = state.photos.toMutableList()
        val current = photos[index]
        val rotated = current.rotatedClockwise()
        photos[index] = rotated
        _uiState.update { it.copy(photos = photos) }
        if (rotated.bitmap !== current.bitmap) current.recycle()
    }

    fun deleteSelected(needMoreMessage: String) {
        val state = _uiState.value
        val index = state.selectedCell ?: return
        if (index !in state.photos.indices) return
        val photos = state.photos.toMutableList()
        val removed = photos.removeAt(index)
        removed.recycle()
        if (photos.size < 2) {
            photos.forEach { it.recycle() }
            _uiState.value = CollageUiState(session = state.session, message = needMoreMessage)
            return
        }
        val nextTemplate = CollageTemplate.resolve(photos.size, state.template)
        _uiState.update {
            it.copy(
                photos = photos,
                template = nextTemplate,
                cells = nextTemplate.cells,
                selectedCell = null,
                waitingForSwap = false,
                filterEditing = false,
                applyingFilter = false,
                cropEditing = false,
                applyingCrop = false,
                mosaicEditing = false,
                applyingMosaic = false,
                adjustEditing = false,
                applyingAdjust = false,
            )
        }
    }

    fun startResizeCellEdge() {
        resizeStartCells = _uiState.value.cells
    }

    fun resizeCellEdge(cellIndex: Int, edgeIndex: Int, deltaX: Float, deltaY: Float) {
        val state = _uiState.value
        if (state.selectedCell != cellIndex || state.waitingForSwap) return
        val origin = resizeStartCells ?: state.cells
        val next = moveResizeHandle(
            cells = origin,
            cellIndex = cellIndex,
            edgeIndex = edgeIndex,
            deltaX = deltaX,
            deltaY = deltaY,
        )
        if (next != state.cells) {
            _uiState.update { it.copy(cells = next) }
        }
    }

    fun endResizeCellEdge() {
        resizeStartCells = null
    }

    fun transformSelected(zoom: Float, panX: Float, panY: Float) {
        updateSelected { photo ->
            photo.copy(
                userScale = (photo.userScale * zoom).coerceIn(1f, 4f),
                offsetX = photo.offsetX + panX,
                offsetY = photo.offsetY + panY,
            )
        }
    }

    fun clearSelection() {
        _uiState.update {
            it.copy(
                selectedCell = if (it.photoEdit) 0 else null,
                waitingForSwap = false,
                selectedTextId = null,
                textToolbarOpen = false,
                textPanel = null,
                tool = null,
                moreMenuOpen = false,
            )
        }
    }

    private fun dismissOpenToolPanel(): Boolean {
        val state = _uiState.value
        if (state.tool == null && !state.moreMenuOpen) return false
        _uiState.update {
            it.copy(
                tool = null,
                moreMenuOpen = false,
                selectedCell = null,
                waitingForSwap = false,
                selectedTextId = null,
                textToolbarOpen = false,
                textPanel = null,
            )
        }
        return true
    }

    fun clearCollage() {
        val previous = _uiState.value.photos
        val session = _uiState.value.session
        _uiState.value = CollageUiState(session = session)
        previous.forEach { it.recycle() }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun save(savedMessage: String, failedMessage: String) {
        val state = _uiState.value
        if (!state.canSave) return

        viewModelScope.launch {
            _uiState.update { it.copy(saving = true, message = null) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val collage = CollageRenderer.render(
                        photos = state.photos,
                        template = state.template,
                        ratio = state.ratio,
                        outerFraction = state.outerFraction,
                        innerFraction = state.innerFraction,
                        cornerFraction = state.cornerFraction,
                        backgroundColor = state.background.toArgb(),
                        cells = state.cells,
                        texts = state.texts,
                        doodles = state.doodles,
                        density = getApplication<Application>().resources.displayMetrics.density,
                        scaledDensity = scaledDisplayDensity(),
                        previewWidth = state.previewWidth,
                        previewHeight = state.previewHeight,
                        aspect = state.previewAspect,
                    )
                    try {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                        val prefix = if (state.photoEdit) "edit" else "collage"
                        GallerySaver.saveJpeg(getApplication(), collage, "${prefix}_$stamp.jpg")
                    } finally {
                        collage.recycle()
                    }
                }
            }
            _uiState.update {
                it.copy(
                    saving = false,
                    message = if (result.isSuccess) savedMessage else failedMessage,
                )
            }
        }
    }

    override fun onCleared() {
        _uiState.value.photos.forEach { it.recycle() }
        super.onCleared()
    }

    fun setPreviewSize(width: Float, height: Float) {
        if (width <= 0f || height <= 0f) return
        val state = _uiState.value
        if (state.previewWidth == width && state.previewHeight == height) return
        _uiState.update { it.copy(previewWidth = width, previewHeight = height) }
    }

    fun addText() {
        val style = TextStyleStore.load(getApplication())
        val text = CollageText(
            id = nextTextId++,
            color = style.color,
            font = style.font,
            backgroundColor = style.backgroundColor,
            strokeColor = style.strokeColor,
            strokeWidth = style.strokeWidth,
            shadowEnabled = style.shadowEnabled,
            shadowColor = style.shadowColor,
            shadowOffset = style.shadowOffset,
            shadowBlur = style.shadowBlur,
        )
        textInputBackup = text
        textInputIsNew = true
        _uiState.update {
            it.copy(
                texts = it.texts + text,
                selectedTextId = text.id,
                selectedCell = null,
                moreMenuOpen = false,
                textInputOpen = true,
                textInputValue = "",
                textToolbarOpen = false,
                textPanel = null,
                waitingForSwap = false,
            )
        }
    }

    fun openTextInput() {
        val current = selectedText() ?: return
        textInputBackup = current
        textInputIsNew = false
        _uiState.update {
            it.copy(
                textInputOpen = true,
                textInputValue = current.content,
                textToolbarOpen = false,
                textPanel = null,
            )
        }
    }

    fun updateTextInput(value: String) {
        _uiState.update { it.copy(textInputValue = value) }
    }

    fun confirmTextInput() {
        val state = _uiState.value
        if (!state.textInputOpen) return
        val id = state.selectedTextId ?: return
        val content = state.textInputValue.trim()
        if (content.isEmpty()) {
            val texts = if (textInputIsNew) state.texts.filterNot { it.id == id } else state.texts
            _uiState.update {
                it.copy(
                    texts = texts,
                    selectedTextId = if (textInputIsNew) null else id,
                    textInputOpen = false,
                    textInputValue = "",
                    textToolbarOpen = !textInputIsNew,
                )
            }
            textInputBackup = null
            return
        }
        val texts = state.texts.map { text ->
            if (text.id == id) text.copy(content = content) else text
        }
        _uiState.update {
            it.copy(
                texts = texts,
                textInputOpen = false,
                textInputValue = "",
                textToolbarOpen = true,
                selectedTextId = id,
            )
        }
        texts.firstOrNull { it.id == id }?.let { TextStyleStore.save(getApplication(), it) }
        textInputBackup = null
    }

    fun cancelTextInput() {
        val state = _uiState.value
        if (!state.textInputOpen) return
        val backup = textInputBackup
        val texts = if (textInputIsNew) {
            state.texts.filterNot { it.id == state.selectedTextId }
        } else if (backup != null) {
            state.texts.map { if (it.id == backup.id) backup else it }
        } else {
            state.texts
        }
        _uiState.update {
            it.copy(
                texts = texts,
                selectedTextId = if (textInputIsNew) null else state.selectedTextId,
                textInputOpen = false,
                textInputValue = "",
                textToolbarOpen = !textInputIsNew && state.selectedTextId != null,
            )
        }
        textInputBackup = null
    }

    fun selectText(id: Long) {
        if (dismissOpenToolPanel()) return
        val already = _uiState.value.selectedTextId == id
        _uiState.update {
            it.copy(
                selectedTextId = id,
                selectedCell = null,
                waitingForSwap = false,
                textToolbarOpen = true,
                textPanel = if (already) it.textPanel else null,
            )
        }
    }

    fun closeTextToolbar() {
        _uiState.update {
            it.copy(
                textToolbarOpen = false,
                textPanel = null,
                selectedTextId = null,
            )
        }
    }

    fun setTextPanel(panel: TextPanel?) {
        _uiState.update { it.copy(textPanel = if (it.textPanel == panel) null else panel) }
    }

    fun updateSelectedText(transform: (CollageText) -> CollageText) {
        val state = _uiState.value
        val id = state.selectedTextId ?: return
        val texts = state.texts.map { text ->
            if (text.id != id) text else {
                val next = transform(text)
                val clamped = if (state.previewWidth > 1f && state.previewHeight > 1f) {
                    CollageTextRenderer.clampTransform(
                        text = next,
                        canvasWidth = state.previewWidth,
                        canvasHeight = state.previewHeight,
                        density = getApplication<Application>().resources.displayMetrics.density,
                        scaledDensity = scaledDisplayDensity(),
                    )
                } else {
                    next
                }
                TextStyleStore.save(getApplication(), clamped)
                clamped
            }
        }
        _uiState.update { it.copy(texts = texts) }
    }

    fun transformSelectedText(panX: Float, panY: Float, zoom: Float, rotationDelta: Float) {
        val state = _uiState.value
        if (state.previewWidth <= 1f || state.previewHeight <= 1f) return
        updateSelectedText { text ->
            text.copy(
                centerX = text.centerX + panX / state.previewWidth,
                centerY = text.centerY + panY / state.previewHeight,
                scale = text.scale * zoom,
                rotation = text.rotation + rotationDelta,
            )
        }
    }

    fun requestDeleteText() {
        if (_uiState.value.selectedTextId == null) return
        _uiState.update { it.copy(pendingDeleteText = true) }
    }

    fun cancelDeleteText() {
        _uiState.update { it.copy(pendingDeleteText = false) }
    }

    fun confirmDeleteText() {
        val id = _uiState.value.selectedTextId
        _uiState.update {
            it.copy(
                texts = it.texts.filterNot { text -> text.id == id },
                selectedTextId = null,
                textToolbarOpen = false,
                textPanel = null,
                pendingDeleteText = false,
            )
        }
    }

    fun openDoodleEditor() {
        val state = _uiState.value
        if (state.photos.isEmpty()) return
        doodleBackup = state.doodles
        _uiState.update {
            it.copy(
                doodleEditing = true,
                doodleDraft = state.doodles,
                doodleRedo = emptyList(),
                doodleClearBackup = null,
                doodleLive = null,
                doodleTool = DoodleTool.BRUSH,
                doodleColor = DoodleGeometry.DEFAULT_COLOR,
                doodleSizeIndex = DoodleGeometry.DEFAULT_SIZE_INDEX,
                moreMenuOpen = false,
                selectedCell = null,
                selectedTextId = null,
                textToolbarOpen = false,
                textPanel = null,
                waitingForSwap = false,
                tool = null,
            )
        }
    }

    fun cancelDoodleEditor() {
        if (!_uiState.value.doodleEditing) return
        _uiState.update {
            it.copy(
                doodles = doodleBackup,
                doodleEditing = false,
                doodleDraft = emptyList(),
                doodleRedo = emptyList(),
                doodleClearBackup = null,
                doodleLive = null,
            )
        }
    }

    fun confirmDoodleEditor() {
        val state = _uiState.value
        if (!state.doodleEditing) return
        val committed = state.doodleDraft + listOfNotNull(state.doodleLive)
        _uiState.update {
            it.copy(
                doodles = committed,
                doodleEditing = false,
                doodleDraft = emptyList(),
                doodleRedo = emptyList(),
                doodleClearBackup = null,
                doodleLive = null,
                doodleTool = DoodleTool.BRUSH,
                doodleColor = DoodleGeometry.DEFAULT_COLOR,
                doodleSizeIndex = DoodleGeometry.DEFAULT_SIZE_INDEX,
            )
        }
    }

    fun setDoodleTool(tool: DoodleTool) {
        if (!_uiState.value.doodleEditing) return
        _uiState.update {
            it.copy(
                doodleTool = tool,
                doodleSizeIndex = DoodleGeometry.sizeIndexForTool(tool, it.doodleSizeIndex),
            )
        }
    }

    fun setDoodleColor(color: Int) {
        if (!_uiState.value.doodleEditing) return
        _uiState.update { it.copy(doodleColor = color, doodleTool = DoodleTool.BRUSH) }
    }

    fun setDoodleSize(index: Int) {
        if (!_uiState.value.doodleEditing) return
        val tool = _uiState.value.doodleTool
        if (index !in DoodleGeometry.visibleSizeIndices(tool)) return
        _uiState.update { it.copy(doodleSizeIndex = index) }
    }

    fun startDoodleStroke(x: Float, y: Float) {
        val state = _uiState.value
        if (!state.doodleEditing) return
        val color = if (state.doodleTool == DoodleTool.ERASER) 0 else state.doodleColor
        _uiState.update {
            it.copy(
                doodleLive = DoodleStroke(
                    points = listOf(DoodlePoint(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))),
                    color = color,
                    widthDp = DoodleGeometry.widthDp(state.doodleSizeIndex),
                ),
                doodleRedo = emptyList(),
                doodleClearBackup = null,
            )
        }
    }

    fun appendDoodlePoint(x: Float, y: Float) {
        val live = _uiState.value.doodleLive ?: return
        val point = DoodlePoint(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
        val last = live.points.last()
        if (last.x == point.x && last.y == point.y) return
        _uiState.update { it.copy(doodleLive = live.copy(points = live.points + point)) }
    }

    fun endDoodleStroke() {
        val state = _uiState.value
        val live = state.doodleLive ?: return
        _uiState.update {
            it.copy(
                doodleDraft = state.doodleDraft + live,
                doodleLive = null,
            )
        }
    }

    fun undoDoodle() {
        val state = _uiState.value
        if (!state.doodleEditing) return
        val backup = state.doodleClearBackup
        if (state.doodleDraft.isEmpty() && backup != null) {
            _uiState.update {
                it.copy(
                    doodleDraft = backup,
                    doodleClearBackup = null,
                    doodleLive = null,
                )
            }
            return
        }
        if (state.doodleDraft.isEmpty()) return
        _uiState.update {
            it.copy(
                doodleRedo = state.doodleRedo + state.doodleDraft.last(),
                doodleDraft = state.doodleDraft.dropLast(1),
                doodleLive = null,
            )
        }
    }

    fun redoDoodle() {
        val state = _uiState.value
        if (!state.doodleEditing || state.doodleRedo.isEmpty()) return
        _uiState.update {
            it.copy(
                doodleDraft = state.doodleDraft + state.doodleRedo.last(),
                doodleRedo = state.doodleRedo.dropLast(1),
                doodleLive = null,
            )
        }
    }

    fun clearDoodles() {
        val state = _uiState.value
        if (!state.doodleEditing || state.doodleDraft.isEmpty()) return
        _uiState.update {
            it.copy(
                doodleClearBackup = state.doodleDraft,
                doodleDraft = emptyList(),
                doodleRedo = emptyList(),
                doodleLive = null,
            )
        }
    }

    private fun displayDensity(): Float {
        return getApplication<Application>().resources.displayMetrics.density
    }

    private fun scaledDisplayDensity(): Float {
        val resources = getApplication<Application>().resources
        return resources.displayMetrics.density * resources.configuration.fontScale
    }

    private fun selectedText(): CollageText? {
        val state = _uiState.value
        val id = state.selectedTextId ?: return null
        return state.texts.firstOrNull { it.id == id }
    }

    private fun updateSelected(transform: (CollagePhoto) -> CollagePhoto) {
        val state = _uiState.value
        val index = state.selectedCell ?: return
        if (index !in state.photos.indices) return
        val photos = state.photos.toMutableList()
        photos[index] = transform(photos[index])
        _uiState.update { it.copy(photos = photos) }
    }
}
