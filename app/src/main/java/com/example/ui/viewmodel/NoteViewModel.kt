package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GeminiOcrService
import com.example.data.ai.OcrSummaryResult
import com.example.data.db.AppDatabase
import com.example.data.db.NoteEntity
import com.example.data.export.PdfExporter
import com.example.data.model.CanvasImage
import com.example.data.model.CanvasShape
import com.example.data.model.CanvasTextNote
import com.example.data.model.DrawingPoint
import com.example.data.model.DrawingStroke
import com.example.data.model.DrawingTool
import com.example.data.model.NoteCanvasData
import com.example.data.model.NoteCanvasPage
import com.example.data.model.PaperStyle
import com.example.data.model.ShapeType
import com.example.data.repository.NoteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Stack
import java.util.UUID

enum class AppScreen {
    HOME,
    CANVAS_EDITOR
}

class NoteViewModel(
    application: Application,
    private val repository: NoteRepository
) : AndroidViewModel(application) {

    private val ocrService = GeminiOcrService()

    // Navigation & Theme
    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _isDarkTheme = MutableStateFlow<Boolean?>(null) // null = system default
    val isDarkTheme: StateFlow<Boolean?> = _isDarkTheme.asStateFlow()

    // Home Screen: Search & Filter
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val notes: StateFlow<List<NoteEntity>> = _searchQuery
        .flatMapLatest { query -> repository.searchNotes(query) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Active Note State
    private val _activeNote = MutableStateFlow<NoteEntity?>(null)
    val activeNote: StateFlow<NoteEntity?> = _activeNote.asStateFlow()

    private val _activeCanvasData = MutableStateFlow(NoteCanvasData())
    val activeCanvasData: StateFlow<NoteCanvasData> = _activeCanvasData.asStateFlow()

    // Derived active page info
    val currentPageIndex: StateFlow<Int> = _activeCanvasData
        .flatMapLatest { data -> MutableStateFlow(data.currentPageIndex) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalPagesCount: StateFlow<Int> = _activeCanvasData
        .flatMapLatest { data -> MutableStateFlow(data.getNormalizedPages().size) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1)

    // Drawing Tools State
    private val _activeTool = MutableStateFlow(DrawingTool.PEN)
    val activeTool: StateFlow<DrawingTool> = _activeTool.asStateFlow()

    private val _activeColor = MutableStateFlow(Color(0xFF0F172A))
    val activeColor: StateFlow<Color> = _activeColor.asStateFlow()

    private val _activeStrokeWidth = MutableStateFlow(6f)
    val activeStrokeWidth: StateFlow<Float> = _activeStrokeWidth.asStateFlow()

    private val _eraserSize = MutableStateFlow(28f)
    val eraserSize: StateFlow<Float> = _eraserSize.asStateFlow()

    private val _isSmartShapeMode = MutableStateFlow(false)
    val isSmartShapeMode: StateFlow<Boolean> = _isSmartShapeMode.asStateFlow()

    private val _isTouchGuardEnabled = MutableStateFlow(false)
    val isTouchGuardEnabled: StateFlow<Boolean> = _isTouchGuardEnabled.asStateFlow()

    private val _paperStyle = MutableStateFlow(PaperStyle.RULED)
    val paperStyle: StateFlow<PaperStyle> = _paperStyle.asStateFlow()

    // Smart Shapes Placing State
    private val _isShapePlacingMode = MutableStateFlow(false)
    val isShapePlacingMode: StateFlow<Boolean> = _isShapePlacingMode.asStateFlow()

    private val _placingShapeType = MutableStateFlow<ShapeType?>(null)
    val placingShapeType: StateFlow<ShapeType?> = _placingShapeType.asStateFlow()

    private val _placingShapeStrokeWidth = MutableStateFlow(5f)
    val placingShapeStrokeWidth: StateFlow<Float> = _placingShapeStrokeWidth.asStateFlow()

    private val _placingShapeStrokeColor = MutableStateFlow(Color(0xFF2563EB))
    val placingShapeStrokeColor: StateFlow<Color> = _placingShapeStrokeColor.asStateFlow()

    private val _placingShapeIsFilled = MutableStateFlow(false)
    val placingShapeIsFilled: StateFlow<Boolean> = _placingShapeIsFilled.asStateFlow()

    private val _placingShapeFillColor = MutableStateFlow(Color(0xFFBFDBFE))
    val placingShapeFillColor: StateFlow<Color> = _placingShapeFillColor.asStateFlow()

    // Undo / Redo Stacks
    private val undoStack = Stack<NoteCanvasData>()
    private val redoStack = Stack<NoteCanvasData>()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    // Gemini OCR State
    private val _isOcrLoading = MutableStateFlow(false)
    val isOcrLoading: StateFlow<Boolean> = _isOcrLoading.asStateFlow()

    private val _ocrResult = MutableStateFlow<OcrSummaryResult?>(null)
    val ocrResult: StateFlow<OcrSummaryResult?> = _ocrResult.asStateFlow()

    private val _ocrErrorMessage = MutableStateFlow<String?>(null)
    val ocrErrorMessage: StateFlow<String?> = _ocrErrorMessage.asStateFlow()

    // Export to PDF State
    private val _isExportingPdf = MutableStateFlow(false)
    val isExportingPdf: StateFlow<Boolean> = _isExportingPdf.asStateFlow()

    private val _exportedPdfUri = MutableStateFlow<Uri?>(null)
    val exportedPdfUri: StateFlow<Uri?> = _exportedPdfUri.asStateFlow()

    private val _pdfExportError = MutableStateFlow<String?>(null)
    val pdfExportError: StateFlow<String?> = _pdfExportError.asStateFlow()

    private var autoSaveJob: Job? = null

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleDarkMode() {
        _isDarkTheme.value = when (_isDarkTheme.value) {
            true -> false
            false -> true
            null -> true
        }
    }

    fun openHome() {
        saveActiveNoteImmediately()
        _currentScreen.value = AppScreen.HOME
    }

    fun createNewNote(paperStyleOption: PaperStyle = PaperStyle.RULED) {
        val newNote = NoteEntity(
            title = "Untitled Note",
            canvasDataJson = "{}",
            paperStyle = paperStyleOption.name,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            val id = repository.insertNote(newNote)
            val inserted = newNote.copy(id = id)
            loadNote(inserted)
        }
    }

    fun loadNote(note: NoteEntity) {
        _activeNote.value = note
        val initialPaperStyle = try {
            PaperStyle.valueOf(note.paperStyle)
        } catch (_: Exception) {
            PaperStyle.RULED
        }
        _paperStyle.value = initialPaperStyle

        val rawCanvasData = repository.deserializeCanvasData(note.canvasDataJson)
        val normalizedPages = rawCanvasData.getNormalizedPages(initialPaperStyle)
        val initialPageIndex = rawCanvasData.currentPageIndex.coerceIn(0, (normalizedPages.size - 1).coerceAtLeast(0))
        val activePage = normalizedPages[initialPageIndex]

        _activeCanvasData.value = rawCanvasData.copy(
            pages = normalizedPages,
            currentPageIndex = initialPageIndex,
            strokes = activePage.strokes,
            shapes = activePage.shapes,
            images = activePage.images,
            textNotes = activePage.textNotes
        )

        _paperStyle.value = try {
            PaperStyle.valueOf(activePage.paperStyle)
        } catch (_: Exception) {
            initialPaperStyle
        }

        undoStack.clear()
        redoStack.clear()
        updateUndoRedoStates()
        _isTouchGuardEnabled.value = false
        _isShapePlacingMode.value = false
        _currentScreen.value = AppScreen.CANVAS_EDITOR
    }

    fun updateNoteTitle(title: String) {
        val current = _activeNote.value ?: return
        val updated = current.copy(title = title, updatedAt = System.currentTimeMillis())
        _activeNote.value = updated
        scheduleAutoSave()
    }

    fun updatePaperStyle(style: PaperStyle) {
        _paperStyle.value = style
        val currentData = _activeCanvasData.value
        val pages = currentData.getNormalizedPages(style).toMutableList()
        val curIdx = currentData.currentPageIndex.coerceIn(0, pages.size - 1)
        pages[curIdx] = pages[curIdx].copy(paperStyle = style.name)
        _activeCanvasData.value = currentData.copy(pages = pages)
        val currentNote = _activeNote.value ?: return
        _activeNote.value = currentNote.copy(paperStyle = style.name, updatedAt = System.currentTimeMillis())
        scheduleAutoSave()
    }

    fun setActiveTool(tool: DrawingTool) {
        _activeTool.value = tool
        _isShapePlacingMode.value = false
    }

    fun setActiveColor(color: Color) {
        _activeColor.value = color
    }

    fun setActiveStrokeWidth(width: Float) {
        _activeStrokeWidth.value = width
    }

    fun setEraserSize(size: Float) {
        _eraserSize.value = size
    }

    fun toggleSmartShapeMode() {
        _isSmartShapeMode.value = !_isSmartShapeMode.value
    }

    fun setSmartShapeMode(enabled: Boolean) {
        _isSmartShapeMode.value = enabled
    }

    fun toggleTouchGuard() {
        _isTouchGuardEnabled.value = !_isTouchGuardEnabled.value
    }

    fun configureShapePlacement(
        type: ShapeType,
        strokeWidth: Float,
        strokeColor: Color,
        isFilled: Boolean,
        fillColor: Color
    ) {
        _placingShapeType.value = type
        _placingShapeStrokeWidth.value = strokeWidth
        _placingShapeStrokeColor.value = strokeColor
        _placingShapeIsFilled.value = isFilled
        _placingShapeFillColor.value = fillColor
        _isShapePlacingMode.value = true
    }

    // --- Multi-Page Continuation Navigation & Actions ---

    fun addNewPage(paperStyle: PaperStyle = _paperStyle.value) {
        pushUndoSnapshot()
        val currentData = _activeCanvasData.value
        val currentPages = currentData.getNormalizedPages(_paperStyle.value).toMutableList()
        val newPageNumber = currentPages.size + 1
        val newPage = NoteCanvasPage(
            id = UUID.randomUUID().toString(),
            pageNumber = newPageNumber,
            strokes = emptyList(),
            shapes = emptyList(),
            images = emptyList(),
            textNotes = emptyList(),
            paperStyle = paperStyle.name
        )
        currentPages.add(newPage)
        val newIdx = currentPages.size - 1

        _activeCanvasData.value = currentData.copy(
            pages = currentPages,
            currentPageIndex = newIdx,
            strokes = emptyList(),
            shapes = emptyList(),
            images = emptyList(),
            textNotes = emptyList()
        )
        _paperStyle.value = paperStyle
        scheduleAutoSave()
    }

    fun goToNextPage() {
        val currentData = _activeCanvasData.value
        val pages = currentData.getNormalizedPages(_paperStyle.value)
        if (currentData.currentPageIndex < pages.size - 1) {
            val nextIdx = currentData.currentPageIndex + 1
            val targetPage = pages[nextIdx]
            _activeCanvasData.value = currentData.copy(
                currentPageIndex = nextIdx,
                strokes = targetPage.strokes,
                shapes = targetPage.shapes,
                images = targetPage.images,
                textNotes = targetPage.textNotes
            )
            _paperStyle.value = try {
                PaperStyle.valueOf(targetPage.paperStyle)
            } catch (_: Exception) {
                _paperStyle.value
            }
        }
    }

    fun goToPreviousPage() {
        val currentData = _activeCanvasData.value
        val pages = currentData.getNormalizedPages(_paperStyle.value)
        if (currentData.currentPageIndex > 0) {
            val prevIdx = currentData.currentPageIndex - 1
            val targetPage = pages[prevIdx]
            _activeCanvasData.value = currentData.copy(
                currentPageIndex = prevIdx,
                strokes = targetPage.strokes,
                shapes = targetPage.shapes,
                images = targetPage.images,
                textNotes = targetPage.textNotes
            )
            _paperStyle.value = try {
                PaperStyle.valueOf(targetPage.paperStyle)
            } catch (_: Exception) {
                _paperStyle.value
            }
        }
    }

    fun goToPage(pageIndex: Int) {
        val currentData = _activeCanvasData.value
        val pages = currentData.getNormalizedPages(_paperStyle.value)
        val validIdx = pageIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        val targetPage = pages[validIdx]
        _activeCanvasData.value = currentData.copy(
            currentPageIndex = validIdx,
            strokes = targetPage.strokes,
            shapes = targetPage.shapes,
            images = targetPage.images,
            textNotes = targetPage.textNotes
        )
        _paperStyle.value = try {
            PaperStyle.valueOf(targetPage.paperStyle)
        } catch (_: Exception) {
            _paperStyle.value
        }
    }

    fun deleteCurrentPage() {
        val currentData = _activeCanvasData.value
        val pages = currentData.getNormalizedPages(_paperStyle.value).toMutableList()
        if (pages.size > 1) {
            pushUndoSnapshot()
            val curIdx = currentData.currentPageIndex.coerceIn(0, pages.size - 1)
            pages.removeAt(curIdx)
            val reindexed = pages.mapIndexed { index, page -> page.copy(pageNumber = index + 1) }
            val newIdx = (curIdx - 1).coerceAtLeast(0)
            val targetPage = reindexed[newIdx]
            _activeCanvasData.value = currentData.copy(
                pages = reindexed,
                currentPageIndex = newIdx,
                strokes = targetPage.strokes,
                shapes = targetPage.shapes,
                images = targetPage.images,
                textNotes = targetPage.textNotes
            )
            _paperStyle.value = try {
                PaperStyle.valueOf(targetPage.paperStyle)
            } catch (_: Exception) {
                _paperStyle.value
            }
            scheduleAutoSave()
        }
    }

    fun duplicateCurrentPage() {
        pushUndoSnapshot()
        val currentData = _activeCanvasData.value
        val pages = currentData.getNormalizedPages(_paperStyle.value).toMutableList()
        val curIdx = currentData.currentPageIndex.coerceIn(0, pages.size - 1)
        val curPage = pages[curIdx]
        val duplicatedPage = curPage.copy(
            id = UUID.randomUUID().toString(),
            pageNumber = curIdx + 2
        )
        pages.add(curIdx + 1, duplicatedPage)
        val reindexed = pages.mapIndexed { index, page -> page.copy(pageNumber = index + 1) }
        val newIdx = curIdx + 1
        _activeCanvasData.value = currentData.copy(
            pages = reindexed,
            currentPageIndex = newIdx,
            strokes = duplicatedPage.strokes,
            shapes = duplicatedPage.shapes,
            images = duplicatedPage.images,
            textNotes = duplicatedPage.textNotes
        )
        scheduleAutoSave()
    }

    // --- Drawing & Content Placement (operating on current page) ---

    private fun updateActivePageContent(
        strokeTransform: ((List<DrawingStroke>) -> List<DrawingStroke>)? = null,
        shapeTransform: ((List<CanvasShape>) -> List<CanvasShape>)? = null,
        imageTransform: ((List<CanvasImage>) -> List<CanvasImage>)? = null,
        textNoteTransform: ((List<CanvasTextNote>) -> List<CanvasTextNote>)? = null
    ) {
        val currentData = _activeCanvasData.value
        val pages = currentData.getNormalizedPages(_paperStyle.value).toMutableList()
        val curIdx = currentData.currentPageIndex.coerceIn(0, pages.size - 1)
        val curPage = pages[curIdx]

        val newStrokes = strokeTransform?.invoke(curPage.strokes) ?: curPage.strokes
        val newShapes = shapeTransform?.invoke(curPage.shapes) ?: curPage.shapes
        val newImages = imageTransform?.invoke(curPage.images) ?: curPage.images
        val newTextNotes = textNoteTransform?.invoke(curPage.textNotes) ?: curPage.textNotes

        val updatedPage = curPage.copy(
            strokes = newStrokes,
            shapes = newShapes,
            images = newImages,
            textNotes = newTextNotes
        )
        pages[curIdx] = updatedPage

        _activeCanvasData.value = currentData.copy(
            pages = pages,
            strokes = newStrokes,
            shapes = newShapes,
            images = newImages,
            textNotes = newTextNotes
        )
        scheduleAutoSave()
    }

    fun addStroke(stroke: DrawingStroke) {
        pushUndoSnapshot()
        updateActivePageContent(strokeTransform = { it + stroke })
    }

    private var isErasingSessionActive = false

    fun startEraserSession() {
        if (!isErasingSessionActive) {
            pushUndoSnapshot()
            isErasingSessionActive = true
        }
    }

    fun endEraserSession() {
        isErasingSessionActive = false
        scheduleAutoSave()
    }

    /**
     * Precision partial stroke erasing:
     * Erases ONLY the specific points and line segments touched by the eraser cursor,
     * slicing intersected strokes into separate sub-strokes without deleting the untouched sections.
     */
    fun eraseStrokesNear(point: Offset, radius: Float) {
        val current = _activeCanvasData.value
        val eraserX = point.x
        val eraserY = point.y
        var hasChanges = false

        val newStrokesList = mutableListOf<DrawingStroke>()

        for (stroke in current.strokes) {
            if (stroke.points.isEmpty()) continue

            // Quick Bounding Box Filter
            var minX = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE
            for (p in stroke.points) {
                if (p.x < minX) minX = p.x
                if (p.x > maxX) maxX = p.x
                if (p.y < minY) minY = p.y
                if (p.y > maxY) maxY = p.y
            }

            val effectiveRadius = radius + (stroke.strokeWidth / 2f) * 0.9f
            val effRSq = effectiveRadius * effectiveRadius
            val margin = effectiveRadius + 6f

            if (eraserX < minX - margin || eraserX > maxX + margin ||
                eraserY < minY - margin || eraserY > maxY + margin
            ) {
                newStrokesList.add(stroke)
                continue
            }

            // Interpolate dense intermediate points along longer segments
            val densePoints = densifyStrokePoints(stroke.points, maxSegmentDist = 3.5f)

            // Check if any point in this stroke touches the eraser contact circle
            var touched = false
            for (p in densePoints) {
                val dx = p.x - eraserX
                val dy = p.y - eraserY
                if ((dx * dx + dy * dy) <= effRSq) {
                    touched = true
                    break
                }
            }

            if (!touched) {
                newStrokesList.add(stroke)
            } else {
                hasChanges = true
                // Partition surviving points into separate contiguous sub-stroke segments
                val subStrokes = mutableListOf<MutableList<DrawingPoint>>()
                var currentSubList = mutableListOf<DrawingPoint>()

                for (p in densePoints) {
                    val dx = p.x - eraserX
                    val dy = p.y - eraserY
                    val isInsideEraser = (dx * dx + dy * dy) <= effRSq

                    if (isInsideEraser) {
                        if (currentSubList.isNotEmpty()) {
                            subStrokes.add(currentSubList)
                            currentSubList = mutableListOf()
                        }
                    } else {
                        currentSubList.add(p)
                    }
                }
                if (currentSubList.isNotEmpty()) {
                    subStrokes.add(currentSubList)
                }

                // Preserve each surviving fragment as a separate DrawingStroke
                for (subPoints in subStrokes) {
                    if (subPoints.isNotEmpty()) {
                        val simplified = simplifyDensePoints(subPoints, minDistance = 2.0f)
                        if (simplified.isNotEmpty()) {
                            newStrokesList.add(
                                DrawingStroke(
                                    id = UUID.randomUUID().toString(),
                                    points = simplified,
                                    colorHex = stroke.colorHex,
                                    strokeWidth = stroke.strokeWidth,
                                    tool = stroke.tool,
                                    alpha = stroke.alpha
                                )
                            )
                        }
                    }
                }
            }
        }

        if (hasChanges) {
            if (!isErasingSessionActive) {
                pushUndoSnapshot()
            }
            updateActivePageContent(strokeTransform = { newStrokesList })
        }
    }

    private fun densifyStrokePoints(points: List<DrawingPoint>, maxSegmentDist: Float = 3.5f): List<DrawingPoint> {
        if (points.size <= 1) return points
        val result = ArrayList<DrawingPoint>(points.size * 2)
        result.add(points[0])
        for (i in 1 until points.size) {
            val p0 = points[i - 1]
            val p1 = points[i]
            val dist = kotlin.math.hypot(p1.x - p0.x, p1.y - p0.y)
            if (dist > maxSegmentDist) {
                val steps = (dist / maxSegmentDist).toInt().coerceIn(1, 12)
                for (s in 1 until steps) {
                    val t = s.toFloat() / steps.toFloat()
                    result.add(
                        DrawingPoint(
                            x = p0.x + (p1.x - p0.x) * t,
                            y = p0.y + (p1.y - p0.y) * t,
                            pressure = p0.pressure + (p1.pressure - p0.pressure) * t
                        )
                    )
                }
            }
            result.add(p1)
        }
        return result
    }

    private fun simplifyDensePoints(points: List<DrawingPoint>, minDistance: Float = 2.0f): List<DrawingPoint> {
        if (points.size <= 2) return points
        val result = ArrayList<DrawingPoint>(points.size)
        result.add(points.first())
        var lastAdded = points.first()

        for (i in 1 until points.size - 1) {
            val curr = points[i]
            val dist = kotlin.math.hypot(curr.x - lastAdded.x, curr.y - lastAdded.y)
            if (dist >= minDistance) {
                result.add(curr)
                lastAdded = curr
            }
        }
        result.add(points.last())
        return result
    }

    fun addShape(shape: CanvasShape) {
        pushUndoSnapshot()
        updateActivePageContent(shapeTransform = { it + shape })
        _isShapePlacingMode.value = false
    }

    fun addImage(uriString: String, canvasWidth: Float = 600f, canvasHeight: Float = 800f) {
        pushUndoSnapshot()
        val newImg = CanvasImage(
            id = UUID.randomUUID().toString(),
            uriString = uriString,
            x = (canvasWidth / 2f - 120f).coerceAtLeast(40f),
            y = (canvasHeight / 2f - 120f).coerceAtLeast(60f),
            width = 240f,
            height = 240f
        )
        updateActivePageContent(imageTransform = { it + newImg })
    }

    fun updateImage(image: CanvasImage) {
        updateActivePageContent(imageTransform = { list ->
            list.map { if (it.id == image.id) image else it }
        })
    }

    fun removeImage(imageId: String) {
        pushUndoSnapshot()
        updateActivePageContent(imageTransform = { list ->
            list.filterNot { it.id == imageId }
        })
    }

    fun addTextNote(text: String) {
        pushUndoSnapshot()
        val current = _activeCanvasData.value
        val newTextNote = CanvasTextNote(
            id = UUID.randomUUID().toString(),
            text = text,
            x = 80f,
            y = 140f + (current.textNotes.size * 50f)
        )
        updateActivePageContent(textNoteTransform = { it + newTextNote })
    }

    fun updateTextNote(note: CanvasTextNote) {
        updateActivePageContent(textNoteTransform = { list ->
            list.map { if (it.id == note.id) note else it }
        })
    }

    fun removeTextNote(noteId: String) {
        pushUndoSnapshot()
        updateActivePageContent(textNoteTransform = { list ->
            list.filterNot { it.id == noteId }
        })
    }

    fun undo() {
        if (undoStack.isNotEmpty()) {
            redoStack.push(_activeCanvasData.value)
            _activeCanvasData.value = undoStack.pop()
            updateUndoRedoStates()
            scheduleAutoSave()
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            undoStack.push(_activeCanvasData.value)
            _activeCanvasData.value = redoStack.pop()
            updateUndoRedoStates()
            scheduleAutoSave()
        }
    }

    private fun pushUndoSnapshot() {
        undoStack.push(_activeCanvasData.value)
        redoStack.clear()
        updateUndoRedoStates()
    }

    private fun updateUndoRedoStates() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch(Dispatchers.IO) {
            delay(600) // 600ms debounce
            saveActiveNoteInternal()
        }
    }

    private fun saveActiveNoteImmediately() {
        autoSaveJob?.cancel()
        viewModelScope.launch(Dispatchers.IO) {
            saveActiveNoteInternal()
        }
    }

    private suspend fun saveActiveNoteInternal() {
        val note = _activeNote.value ?: return
        val json = repository.serializeCanvasData(_activeCanvasData.value)
        val updated = note.copy(
            canvasDataJson = json,
            paperStyle = _paperStyle.value.name,
            updatedAt = System.currentTimeMillis()
        )
        repository.updateNote(updated)
        _activeNote.value = updated
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            repository.deleteNoteById(noteId)
            if (_activeNote.value?.id == noteId) {
                openHome()
            }
        }
    }

    fun togglePinNote(note: NoteEntity) {
        viewModelScope.launch {
            val updated = note.copy(isPinned = !note.isPinned, updatedAt = System.currentTimeMillis())
            repository.updateNote(updated)
        }
    }

    fun duplicateNote(note: NoteEntity) {
        viewModelScope.launch {
            val dup = note.copy(
                id = 0L,
                title = "${note.title} (Copy)",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            repository.insertNote(dup)
        }
    }

    // Gemini OCR & Summarize
    fun performGeminiOcr(bitmap: Bitmap) {
        _isOcrLoading.value = true
        _ocrResult.value = null
        _ocrErrorMessage.value = null

        viewModelScope.launch {
            val result = ocrService.performOcrAndSummarize(bitmap)
            _isOcrLoading.value = false
            result.fold(
                onSuccess = { res ->
                    _ocrResult.value = res
                    // Save transcription and summary in active note entity
                    _activeNote.value = _activeNote.value?.copy(
                        ocrTranscription = res.transcription,
                        summary = res.summary,
                        updatedAt = System.currentTimeMillis()
                    )
                    scheduleAutoSave()
                },
                onFailure = { error ->
                    _ocrErrorMessage.value = error.message ?: "Failed to process handwriting with Gemini."
                }
            )
        }
    }

    fun clearOcrState() {
        _ocrResult.value = null
        _ocrErrorMessage.value = null
        _isOcrLoading.value = false
    }

    // Export PDF
    fun exportCurrentNoteToPdf(context: Context) {
        val note = _activeNote.value ?: return
        _isExportingPdf.value = true
        _exportedPdfUri.value = null
        _pdfExportError.value = null

        viewModelScope.launch {
            val result = PdfExporter.exportNoteToPdf(
                context = context,
                noteTitle = note.title,
                canvasData = _activeCanvasData.value,
                paperStyle = _paperStyle.value
            )
            _isExportingPdf.value = false
            result.fold(
                onSuccess = { uri ->
                    _exportedPdfUri.value = uri
                },
                onFailure = { err ->
                    _pdfExportError.value = err.message ?: "Failed to export PDF"
                }
            )
        }
    }

    fun clearExportPdfState() {
        _exportedPdfUri.value = null
        _pdfExportError.value = null
        _isExportingPdf.value = false
    }
}

class NoteViewModelFactory(
    private val application: Application,
    private val repository: NoteRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NoteViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return NoteViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
