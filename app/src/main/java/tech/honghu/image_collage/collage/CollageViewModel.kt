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
    val tool: EditorTool = EditorTool.TEMPLATE,
    val selectedCell: Int? = null,
    val waitingForSwap: Boolean = false,
    val loading: Boolean = false,
    val saving: Boolean = false,
    val message: String? = null,
) {
    val canSave: Boolean
        get() = photos.size >= template.slotCount && !loading && !saving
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
                    message = if (loaded.size < uris.size) loadFailedMessage else null,
                )
            }
            previous.forEach { photo ->
                if (loaded.none { it.bitmap === photo.bitmap }) photo.recycle()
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
        _uiState.update { it.copy(tool = tool, selectedCell = null, waitingForSwap = false) }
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
