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

data class CollageUiState(
    val photos: List<CollagePhoto> = emptyList(),
    val template: CollageTemplate = CollageTemplate.TWO_COLUMNS,
    val cells: List<NormCell> = CollageTemplate.TWO_COLUMNS.cells,
    val ratio: CollageRatio = CollageRatio.A4,
    val outerFraction: Float = 0.02f,
    val innerFraction: Float = 0.02f,
    val cornerFraction: Float = 0f,
    val background: Color = Color.White,
    val tool: EditorTool? = EditorTool.TEMPLATE,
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
    val message: String? = null,
) {
    val remainingSlots: Int
        get() = (MAX_PHOTOS - photos.size).coerceAtLeast(0)

    companion object {
        const val MAX_PHOTOS = 9
    }
    val canSave: Boolean
        get() = photos.size >= template.slotCount &&
            !loading &&
            !saving &&
            !filterEditing &&
            !cropEditing &&
            !mosaicEditing &&
            !adjustEditing
}

class CollageViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(CollageUiState())
    val uiState: StateFlow<CollageUiState> = _uiState.asStateFlow()
    private var resizeStartCells: List<NormCell>? = null

    fun showMessage(message: String) {
        _uiState.update { it.copy(message = message) }
    }

    fun onPhotosPicked(uris: List<Uri>, needMoreMessage: String, loadFailedMessage: String) {
        if (uris.isEmpty()) return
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
                    moreMenuOpen = false,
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
                selectedCell = if (state.selectedCell == index) null else index,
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
            _uiState.value = CollageUiState(message = needMoreMessage)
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
        _uiState.update { it.copy(selectedCell = null, waitingForSwap = false) }
    }

    fun clearCollage() {
        val previous = _uiState.value.photos
        _uiState.value = CollageUiState()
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
                    )
                    try {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                        GallerySaver.saveJpeg(getApplication(), collage, "collage_$stamp.jpg")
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

    private fun updateSelected(transform: (CollagePhoto) -> CollagePhoto) {
        val state = _uiState.value
        val index = state.selectedCell ?: return
        if (index !in state.photos.indices) return
        val photos = state.photos.toMutableList()
        photos[index] = transform(photos[index])
        _uiState.update { it.copy(photos = photos) }
    }
}
