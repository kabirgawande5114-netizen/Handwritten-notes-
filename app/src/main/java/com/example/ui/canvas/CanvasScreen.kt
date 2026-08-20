package com.example.ui.canvas

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DrawingTool
import com.example.data.model.NoteCanvasData
import com.example.data.model.PaperStyle
import com.example.data.model.ShapeType
import com.example.ui.components.ColorPickerSheet
import com.example.ui.components.DrawingToolbar
import com.example.ui.components.GeminiOcrBottomSheet
import com.example.ui.components.PaperStylePickerSheet
import com.example.ui.components.ShapePickerWindow
import com.example.ui.viewmodel.NoteViewModel
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CanvasScreen(
    viewModel: NoteViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val activeNote by viewModel.activeNote.collectAsState()
    val canvasData by viewModel.activeCanvasData.collectAsState()
    val activeTool by viewModel.activeTool.collectAsState()
    val activeColor by viewModel.activeColor.collectAsState()
    val activeStrokeWidth by viewModel.activeStrokeWidth.collectAsState()
    val isTouchGuardEnabled by viewModel.isTouchGuardEnabled.collectAsState()
    val paperStyle by viewModel.paperStyle.collectAsState()
    val canUndo by viewModel.canUndo.collectAsState()
    val canRedo by viewModel.canRedo.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val currentPageIndex by viewModel.currentPageIndex.collectAsState()
    val totalPagesCount by viewModel.totalPagesCount.collectAsState()

    // Shapes placement state
    val isShapePlacingMode by viewModel.isShapePlacingMode.collectAsState()
    val placingShapeType by viewModel.placingShapeType.collectAsState()
    val placingShapeStrokeWidth by viewModel.placingShapeStrokeWidth.collectAsState()
    val placingShapeStrokeColor by viewModel.placingShapeStrokeColor.collectAsState()
    val placingShapeIsFilled by viewModel.placingShapeIsFilled.collectAsState()
    val placingShapeFillColor by viewModel.placingShapeFillColor.collectAsState()

    // Dialogs / Sheets state
    var showColorPicker by remember { mutableStateOf(false) }
    var showShapePicker by remember { mutableStateOf(false) }
    var showPaperStylePicker by remember { mutableStateOf(false) }
    var showOcrBottomSheet by remember { mutableStateOf(false) }
    var showPdfOptionsDialog by remember { mutableStateOf(false) }
    var showPdfExportSuccessDialog by remember { mutableStateOf<Uri?>(null) }

    // Title editing state
    var isEditingTitle by remember { mutableStateOf(false) }
    var titleText by remember(activeNote?.title) { mutableStateOf(activeNote?.title ?: "Untitled Note") }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    // Photo picker launcher
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            // Take persistable permission if possible
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}
            viewModel.addImage(uri.toString())
            Toast.makeText(context, "Image added to canvas", Toast.LENGTH_SHORT).show()
        }
    }

    // OCR State
    val isOcrLoading by viewModel.isOcrLoading.collectAsState()
    val ocrResult by viewModel.ocrResult.collectAsState()
    val ocrErrorMessage by viewModel.ocrErrorMessage.collectAsState()

    // Export PDF State
    val isExportingPdf by viewModel.isExportingPdf.collectAsState()
    val exportedPdfUri by viewModel.exportedPdfUri.collectAsState()
    val pdfExportError by viewModel.pdfExportError.collectAsState()

    LaunchedEffect(exportedPdfUri) {
        if (exportedPdfUri != null) {
            showPdfExportSuccessDialog = exportedPdfUri
            viewModel.clearExportPdfState()
        }
    }

    LaunchedEffect(pdfExportError) {
        if (pdfExportError != null) {
            snackbarHostState.showSnackbar("PDF Export Failed: $pdfExportError")
            viewModel.clearExportPdfState()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("canvas_screen"),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    if (isEditingTitle) {
                        BasicTextField(
                            value = titleText,
                            onValueChange = { titleText = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                viewModel.updateNoteTitle(titleText.ifBlank { "Untitled Note" })
                                isEditingTitle = false
                                focusManager.clearFocus()
                            }),
                            modifier = Modifier
                                .fillMaxWidth(0.9f)
                                .focusRequester(focusRequester)
                                .testTag("note_title_input")
                        )
                        LaunchedEffect(Unit) {
                            focusRequester.requestFocus()
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .clickable { isEditingTitle = true }
                                .testTag("note_title_container")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit title",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = "Auto-saved",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    Box(
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { viewModel.openHome() }
                            .testTag("canvas_back_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Notes",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                actions = {
                    if (isEditingTitle) {
                        IconButton(
                            onClick = {
                                viewModel.updateNoteTitle(titleText.ifBlank { "Untitled Note" })
                                isEditingTitle = false
                                focusManager.clearFocus()
                            }
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Save Title", tint = MaterialTheme.colorScheme.primary)
                        }
                    }

                    // Drawing vs Read-Only Mode Toggle Button
                    FilledTonalButton(
                        onClick = { viewModel.toggleTouchGuard() },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (isTouchGuardEnabled) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                            contentColor = if (isTouchGuardEnabled) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .padding(end = 4.dp)
                            .testTag("drawing_readonly_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isTouchGuardEnabled) Icons.Default.Lock else Icons.Default.Draw,
                            contentDescription = if (isTouchGuardEnabled) "Read-Only Mode Active" else "Drawing Mode Active",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isTouchGuardEnabled) "Read-Only" else "Draw",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Export / Print PDF Button
                    IconButton(
                        onClick = { showPdfOptionsDialog = true },
                        modifier = Modifier.size(36.dp).testTag("canvas_top_pdf_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "Export or Print PDF",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Smart AI OCR Sparkle Pill
                    Box(
                        modifier = Modifier
                            .padding(end = 2.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFD0BCFF))
                            .clickable {
                                showOcrBottomSheet = true
                                val bmp = renderCanvasToBitmap(canvasData, paperStyle, 1000, 1400)
                                viewModel.performGeminiOcr(bmp)
                            }
                            .testTag("canvas_top_ocr_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI OCR",
                            tint = Color(0xFF381E72),
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // Paper template style switcher
                    IconButton(
                        onClick = { showPaperStylePicker = true },
                        modifier = Modifier.size(34.dp).testTag("paper_style_btn")
                    ) {
                        Icon(Icons.Default.MenuBook, contentDescription = "Paper Style", modifier = Modifier.size(19.dp))
                    }

                    // Theme toggle button
                    IconButton(
                        onClick = { viewModel.toggleDarkMode() },
                        modifier = Modifier.size(34.dp).testTag("canvas_toggle_theme_btn")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme == true) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle Theme",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Sleek Multi-Page Pagination Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Page Navigation Controls
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { viewModel.goToPreviousPage() },
                            enabled = currentPageIndex > 0,
                            modifier = Modifier.size(32.dp).testTag("prev_page_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous Page",
                                tint = if (currentPageIndex > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = "Page ${currentPageIndex + 1} of $totalPagesCount",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        IconButton(
                            onClick = { viewModel.goToNextPage() },
                            enabled = currentPageIndex < totalPagesCount - 1,
                            modifier = Modifier.size(32.dp).testTag("next_page_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Next Page",
                                tint = if (currentPageIndex < totalPagesCount - 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Add Continuation Page & Page Management Actions
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (totalPagesCount > 1) {
                            IconButton(
                                onClick = { viewModel.deleteCurrentPage() },
                                modifier = Modifier.size(32.dp).testTag("delete_page_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Delete Current Page",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = {
                                viewModel.addNewPage()
                                Toast.makeText(context, "Added Page ${totalPagesCount + 1}", Toast.LENGTH_SHORT).show()
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(32.dp).testTag("add_next_page_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Page",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "+ Next Page",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                // Main Drawing Canvas
                HandwrittenCanvas(
                    strokes = canvasData.strokes,
                    shapes = canvasData.shapes,
                    images = canvasData.images,
                    textNotes = canvasData.textNotes,
                    activeTool = activeTool,
                    activeColor = activeColor,
                    activeStrokeWidth = activeStrokeWidth,
                    isTouchGuardEnabled = isTouchGuardEnabled,
                    isShapePlacingMode = isShapePlacingMode,
                    placingShapeType = placingShapeType,
                    placingShapeStrokeWidth = placingShapeStrokeWidth,
                    placingShapeStrokeColor = placingShapeStrokeColor,
                    placingShapeIsFilled = placingShapeIsFilled,
                    placingShapeFillColor = placingShapeFillColor,
                    paperStyle = paperStyle,
                    onStrokeCompleted = { stroke -> viewModel.addStroke(stroke) },
                    onEraseStrokesNear = { point, radius -> viewModel.eraseStrokesNear(point, radius) },
                    onEraserSessionStart = { viewModel.startEraserSession() },
                    onEraserSessionEnd = { viewModel.endEraserSession() },
                    onShapePlaced = { shape -> viewModel.addShape(shape) },
                    onImageUpdated = { img -> viewModel.updateImage(img) },
                    onImageRemoved = { imgId -> viewModel.removeImage(imgId) },
                    onTextNoteUpdated = { txt -> viewModel.updateTextNote(txt) },
                    onTextNoteRemoved = { txtId -> viewModel.removeTextNote(txtId) },
                    modifier = Modifier.fillMaxSize()
                )

                // Shape Placement Guide Banner
                if (isShapePlacingMode && placingShapeType != null) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "📐 Drag on canvas to place ${placingShapeType!!.name.replace("_", " ")}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(
                                onClick = { viewModel.setActiveTool(DrawingTool.PEN) },
                                modifier = Modifier.width(64.dp).height(28.dp)
                            ) {
                                Text("Cancel", fontSize = 11.sp)
                            }
                        }
                    }
                }

                // Exporting PDF Spinner Overlay
                if (isExportingPdf) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.4f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 8.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(24.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(16.dp))
                                Text("Rendering High-Res Vector PDF...", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Floating Bottom Multi-Tool Suite
                DrawingToolbar(
                    activeTool = activeTool,
                    activeColor = activeColor,
                    activeStrokeWidth = activeStrokeWidth,
                    isTouchGuardEnabled = isTouchGuardEnabled,
                    canUndo = canUndo,
                    canRedo = canRedo,
                    onToolSelected = { tool -> viewModel.setActiveTool(tool) },
                    onColorSelected = { color -> viewModel.setActiveColor(color) },
                    onColorPickerClicked = { showColorPicker = true },
                    onThicknessChanged = { width -> viewModel.setActiveStrokeWidth(width) },
                    onTouchGuardToggled = { viewModel.toggleTouchGuard() },
                    onShapePickerClicked = { showShapePicker = true },
                    onAddImageClicked = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onUndoClicked = { viewModel.undo() },
                    onRedoClicked = { viewModel.redo() },
                    onOcrClicked = {
                        showOcrBottomSheet = true
                        // Render canvas to Bitmap for Gemini OCR
                        val bmp = renderCanvasToBitmap(canvasData, paperStyle, 1000, 1400)
                        viewModel.performGeminiOcr(bmp)
                    },
                    onExportPdfClicked = {
                        showPdfOptionsDialog = true
                    },
                    onPaperStylePickerClicked = { showPaperStylePicker = true },
                    onAddNewPageClicked = { viewModel.addNewPage() },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }

    // PDF Export & Print Options Dialog
    if (showPdfOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showPdfOptionsDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = "PDF Export & Print",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Choose how you would like to export \"${activeNote?.title ?: "Note"}\":",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Option 1: Standard Android System Print
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showPdfOptionsDialog = false
                                com.example.data.export.PdfExporter.printCanvasWithAndroidPrintApi(
                                    context = context,
                                    noteTitle = activeNote?.title ?: "Handwritten_Note",
                                    canvasData = canvasData,
                                    paperStyle = paperStyle
                                )
                            }
                            .testTag("android_print_api_option")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Print,
                                    contentDescription = "Print",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Android System Print / PDF",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "Save as PDF, customize paper size, or print via Android Print Spooler.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Option 2: Share / Save Vector PDF
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showPdfOptionsDialog = false
                                viewModel.exportCurrentNoteToPdf(context)
                            }
                            .testTag("direct_pdf_share_option")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share",
                                    tint = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Export & Share PDF Document",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "Export multi-page vector PDF and share directly with any app.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPdfOptionsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Color Picker Bottom Sheet
    if (showColorPicker) {
        ColorPickerSheet(
            selectedColor = activeColor,
            onColorSelected = { color ->
                viewModel.setActiveColor(color)
            },
            onDismissRequest = { showColorPicker = false }
        )
    }

    // Smart Shapes Window / Sheet
    if (showShapePicker) {
        ShapePickerWindow(
            currentShapeType = placingShapeType,
            strokeColor = activeColor,
            fillColor = placingShapeFillColor,
            isFilled = placingShapeIsFilled,
            strokeWidth = activeStrokeWidth,
            onShapeConfigured = { type, strokeW, strokeCol, isFilled, fillCol ->
                viewModel.configureShapePlacement(type, strokeW, strokeCol, isFilled, fillCol)
            },
            onDismissRequest = { showShapePicker = false }
        )
    }

    // Paper Style Picker Sheet
    if (showPaperStylePicker) {
        PaperStylePickerSheet(
            currentStyle = paperStyle,
            onStyleSelected = { style -> viewModel.updatePaperStyle(style) },
            onDismissRequest = { showPaperStylePicker = false }
        )
    }

    // Gemini OCR Bottom Sheet
    if (showOcrBottomSheet) {
        GeminiOcrBottomSheet(
            isLoading = isOcrLoading,
            result = ocrResult,
            errorMessage = ocrErrorMessage,
            onRetry = {
                val bmp = renderCanvasToBitmap(canvasData, paperStyle, 1000, 1400)
                viewModel.performGeminiOcr(bmp)
            },
            onInsertAsTextNote = { text ->
                viewModel.addTextNote(text)
                Toast.makeText(context, "Added OCR text box to note!", Toast.LENGTH_SHORT).show()
            },
            onDismissRequest = {
                showOcrBottomSheet = false
                viewModel.clearOcrState()
            }
        )
    }

    // PDF Export Success Dialog with Share / Open Action
    if (showPdfExportSuccessDialog != null) {
        val pdfUri = showPdfExportSuccessDialog!!
        AlertDialog(
            onDismissRequest = { showPdfExportSuccessDialog = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = { Text("PDF Exported Successfully!") },
            text = {
                Column {
                    Text("Your note was saved in high quality to your device's Downloads / HandwrittenNotes folder.")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("File: ${activeNote?.title ?: "Note"}.pdf", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, pdfUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Handwritten Note PDF"))
                        showPdfExportSuccessDialog = null
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share / View PDF")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPdfExportSuccessDialog = null }) {
                    Text("Done")
                }
            }
        )
    }
}

/**
 * Render canvas content into a Bitmap for Gemini OCR processing
 */
private fun renderCanvasToBitmap(
    canvasData: NoteCanvasData,
    paperStyle: PaperStyle,
    width: Int,
    height: Int
): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)

    // Render strokes
    for (stroke in canvasData.strokes) {
        if (stroke.points.isEmpty()) continue
        val paint = Paint().apply {
            color = stroke.colorHex.toInt()
            strokeWidth = stroke.strokeWidth * (if (stroke.tool == DrawingTool.HIGHLIGHTER) 2.2f else 1f)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            isAntiAlias = true
        }

        if (stroke.points.size == 1) {
            val pt = stroke.points[0]
            canvas.drawCircle(pt.x, pt.y, stroke.strokeWidth / 2f, paint.apply { style = Paint.Style.FILL })
        } else {
            val path = Path()
            path.moveTo(stroke.points[0].x, stroke.points[0].y)
            for (i in 1 until stroke.points.size) {
                val prev = stroke.points[i - 1]
                val curr = stroke.points[i]
                val midX = (prev.x + curr.x) / 2f
                val midY = (prev.y + curr.y) / 2f
                path.quadTo(prev.x, prev.y, midX, midY)
            }
            val last = stroke.points.last()
            path.lineTo(last.x, last.y)
            canvas.drawPath(path, paint)
        }
    }

    // Render shapes
    for (shape in canvasData.shapes) {
        val strokePaint = Paint().apply {
            color = shape.strokeColorHex.toInt()
            strokeWidth = shape.strokeWidth
            style = Paint.Style.STROKE
            isAntiAlias = true
        }
        val left = minOf(shape.startX, shape.endX)
        val right = maxOf(shape.startX, shape.endX)
        val top = minOf(shape.startY, shape.endY)
        val bottom = maxOf(shape.startY, shape.endY)
        val rect = RectF(left, top, right, bottom)

        when (shape.shapeType) {
            ShapeType.RECTANGLE, ShapeType.SQUARE -> canvas.drawRect(rect, strokePaint)
            ShapeType.CIRCLE, ShapeType.ELLIPSE -> canvas.drawOval(rect, strokePaint)
            ShapeType.LINE -> canvas.drawLine(shape.startX, shape.startY, shape.endX, shape.endY, strokePaint)
            ShapeType.ARROW, ShapeType.DOUBLE_ARROW -> canvas.drawLine(shape.startX, shape.startY, shape.endX, shape.endY, strokePaint)
            ShapeType.TRIANGLE -> {
                val path = Path().apply {
                    moveTo((left + right) / 2f, top)
                    lineTo(right, bottom)
                    lineTo(left, bottom)
                    close()
                }
                canvas.drawPath(path, strokePaint)
            }
            ShapeType.STAR, ShapeType.POLYGON -> {
                canvas.drawRect(rect, strokePaint)
            }
        }
    }

    return bitmap
}
