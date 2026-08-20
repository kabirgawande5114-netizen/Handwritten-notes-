package com.example.ui.canvas

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CanvasImage
import com.example.data.model.CanvasShape
import com.example.data.model.CanvasTextNote
import com.example.data.model.DrawingPoint
import com.example.data.model.DrawingStroke
import com.example.data.model.DrawingTool
import com.example.data.model.PaperStyle
import com.example.data.model.ShapeType
import com.example.util.SmartShapeRecognizer
import java.io.InputStream
import java.util.UUID
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HandwrittenCanvas(
    strokes: List<DrawingStroke>,
    shapes: List<CanvasShape>,
    images: List<CanvasImage>,
    textNotes: List<CanvasTextNote>,
    activeTool: DrawingTool,
    activeColor: Color,
    activeStrokeWidth: Float,
    eraserSize: Float = 28f,
    isSmartShapeMode: Boolean = false,
    isTouchGuardEnabled: Boolean,
    isShapePlacingMode: Boolean,
    placingShapeType: ShapeType?,
    placingShapeStrokeWidth: Float,
    placingShapeStrokeColor: Color,
    placingShapeIsFilled: Boolean,
    placingShapeFillColor: Color,
    paperStyle: PaperStyle,
    onStrokeCompleted: (DrawingStroke) -> Unit,
    onEraseStrokesNear: (Offset, Float) -> Unit,
    onEraserSessionStart: () -> Unit = {},
    onEraserSessionEnd: () -> Unit = {},
    onShapePlaced: (CanvasShape) -> Unit,
    onSmartShapeSnapped: ((String) -> Unit)? = null,
    onImageUpdated: (CanvasImage) -> Unit,
    onImageRemoved: (String) -> Unit,
    onTextNoteUpdated: (CanvasTextNote) -> Unit,
    onTextNoteRemoved: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val surfaceColor = MaterialTheme.colorScheme.surface
    val primaryColor = MaterialTheme.colorScheme.primary
    val isDarkTheme = isDarkColor(surfaceColor)

    val currentDrawingPoints = remember { mutableStateListOf<DrawingPoint>() }
    var shapeDragStart by remember { mutableStateOf<Offset?>(null) }
    var shapeDragCurrent by remember { mutableStateOf<Offset?>(null) }

    // Canvas panning & zooming for Read-Only / Touch Guard Mode
    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // Visual feedback for eraser touch cursor
    var eraserTouchPosition by remember { mutableStateOf<Offset?>(null) }

    // Selected image id for dragging/resizing
    var selectedImageId by remember { mutableStateOf<String?>(null) }

    // Canvas size tracker for fit-to-width operations
    var canvasSize by remember { mutableStateOf(Size(600f, 800f)) }

    val density = LocalDensity.current

    // Cache loaded ImageBitmaps
    val imageBitmapCache = remember { mutableMapOf<String, ImageBitmap?>() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .shadow(2.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(if (isDarkTheme) Color(0xFF1D1B20) else Color(0xFFFFFFFF))
            .border(
                1.dp,
                if (isDarkTheme) Color(0xFF3F3F46) else Color(0xFFCAC4D0).copy(alpha = 0.4f),
                RoundedCornerShape(28.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures {
                    selectedImageId = null
                }
            }
            .testTag("drawing_canvas_area")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = panOffset.x,
                    translationY = panOffset.y
                )
                .then(
                    if (isTouchGuardEnabled) {
                        // Touch Guard enabled: Pan & Zoom gestures only, no scribbles
                        Modifier.pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(0.6f, 3.5f)
                                panOffset += pan
                            }
                        }
                    } else if (isShapePlacingMode && placingShapeType != null) {
                        // Shape placement drag gesture
                        Modifier.pointerInput(placingShapeType, placingShapeStrokeWidth, placingShapeStrokeColor, placingShapeIsFilled, placingShapeFillColor) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    shapeDragStart = offset
                                    shapeDragCurrent = offset
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    shapeDragCurrent = change.position
                                },
                                onDragEnd = {
                                    val start = shapeDragStart
                                    val end = shapeDragCurrent
                                    if (start != null && end != null && hypot(end.x - start.x, end.y - start.y) > 10f) {
                                        val newShape = CanvasShape(
                                            id = UUID.randomUUID().toString(),
                                            shapeType = placingShapeType,
                                            startX = start.x,
                                            startY = start.y,
                                            endX = end.x,
                                            endY = end.y,
                                            strokeColorHex = placingShapeStrokeColor.value.toLong(),
                                            fillColorHex = if (placingShapeIsFilled) placingShapeFillColor.value.toLong() else null,
                                            strokeWidth = placingShapeStrokeWidth,
                                            isFilled = placingShapeIsFilled
                                        )
                                        onShapePlaced(newShape)
                                    }
                                    shapeDragStart = null
                                    shapeDragCurrent = null
                                },
                                onDragCancel = {
                                    shapeDragStart = null
                                    shapeDragCurrent = null
                                }
                            )
                        }
                    } else if (activeTool == DrawingTool.ERASER) {
                        // Eraser Tool Drag with Real-time Partial Segment Slicing, Adjustable Size & Visual Cursor
                        Modifier.pointerInput(eraserSize) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    eraserTouchPosition = offset
                                    onEraserSessionStart()
                                    onEraseStrokesNear(offset, eraserSize)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    eraserTouchPosition = change.position
                                    onEraseStrokesNear(change.position, eraserSize)
                                },
                                onDragEnd = {
                                    eraserTouchPosition = null
                                    onEraserSessionEnd()
                                },
                                onDragCancel = {
                                    eraserTouchPosition = null
                                    onEraserSessionEnd()
                                }
                            )
                        }
                    } else {
                        // Freehand Drawing Tool Drag (Pen, Brush, Calligraphy, Highlighter, Smart Shape)
                        Modifier.pointerInput(activeTool, activeColor, activeStrokeWidth, isSmartShapeMode) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    currentDrawingPoints.clear()
                                    currentDrawingPoints.add(DrawingPoint(offset.x, offset.y, 1f))
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentDrawingPoints.add(DrawingPoint(change.position.x, change.position.y, 1f))
                                },
                                onDragEnd = {
                                    if (currentDrawingPoints.isNotEmpty()) {
                                        val strokePoints = currentDrawingPoints.toList()
                                        val recognized = if (activeTool == DrawingTool.SMART_SHAPE || isSmartShapeMode) {
                                            SmartShapeRecognizer.recognize(strokePoints)
                                        } else {
                                            null
                                        }

                                        if (recognized != null) {
                                            val smartShape = CanvasShape(
                                                id = UUID.randomUUID().toString(),
                                                shapeType = recognized.shapeType,
                                                startX = recognized.startX,
                                                startY = recognized.startY,
                                                endX = recognized.endX,
                                                endY = recognized.endY,
                                                strokeColorHex = com.example.data.model.colorToHex(activeColor),
                                                fillColorHex = null,
                                                strokeWidth = activeStrokeWidth,
                                                isFilled = false
                                            )
                                            onShapePlaced(smartShape)
                                            onSmartShapeSnapped?.invoke(recognized.shapeName)
                                        } else {
                                            val strokeAlpha = if (activeTool == DrawingTool.HIGHLIGHTER) 0.38f else 1f
                                            val newStroke = DrawingStroke(
                                                id = UUID.randomUUID().toString(),
                                                points = strokePoints,
                                                colorHex = com.example.data.model.colorToHex(activeColor),
                                                strokeWidth = activeStrokeWidth,
                                                tool = activeTool,
                                                alpha = strokeAlpha
                                            )
                                            onStrokeCompleted(newStroke)
                                        }
                                        currentDrawingPoints.clear()
                                    }
                                },
                                onDragCancel = {
                                    currentDrawingPoints.clear()
                                }
                            )
                        }
                    }
                )
        ) {
            canvasSize = size

            // 1. Draw Paper Background Grid/Lines
            drawPaperBackgroundGrid(paperStyle, size.width, size.height, isDarkTheme)

            // 2. Draw Inserted Images
            for (img in images) {
                var cached = imageBitmapCache[img.uriString]
                if (cached == null && !imageBitmapCache.containsKey(img.uriString)) {
                    cached = loadImageBitmap(context, img.uriString)
                    imageBitmapCache[img.uriString] = cached
                }
                if (cached != null) {
                    val dstOffset = Offset(img.x, img.y)
                    rotate(img.rotationDegrees, dstOffset + Offset(img.width / 2, img.height / 2)) {
                        drawImage(
                            image = cached,
                            dstOffset = IntOffset(img.x.roundToInt(), img.y.roundToInt()),
                            dstSize = androidx.compose.ui.unit.IntSize(img.width.roundToInt(), img.height.roundToInt())
                        )
                    }
                }
            }

            // 3. Draw Completed Shapes
            for (shape in shapes) {
                drawCanvasShape(shape)
            }

            // 4. Draw Ghost Preview of shape being placed
            if (shapeDragStart != null && shapeDragCurrent != null && placingShapeType != null) {
                val previewShape = CanvasShape(
                    id = "preview",
                    shapeType = placingShapeType,
                    startX = shapeDragStart!!.x,
                    startY = shapeDragStart!!.y,
                    endX = shapeDragCurrent!!.x,
                    endY = shapeDragCurrent!!.y,
                    strokeColorHex = com.example.data.model.colorToHex(placingShapeStrokeColor),
                    fillColorHex = if (placingShapeIsFilled) com.example.data.model.colorToHex(placingShapeFillColor) else null,
                    strokeWidth = placingShapeStrokeWidth,
                    isFilled = placingShapeIsFilled
                )
                drawCanvasShape(previewShape, isGhost = true)
            }

            // 5. Draw Completed Strokes
            for (stroke in strokes) {
                drawStrokeItem(stroke)
            }

            // 6. Draw Live In-Progress Stroke
            if (currentDrawingPoints.isNotEmpty()) {
                val liveAlpha = if (activeTool == DrawingTool.HIGHLIGHTER) 0.38f else 1f
                val liveStroke = DrawingStroke(
                    id = "live",
                    points = currentDrawingPoints.toList(),
                    colorHex = com.example.data.model.colorToHex(activeColor),
                    strokeWidth = activeStrokeWidth,
                    tool = activeTool,
                    alpha = liveAlpha
                )
                drawStrokeItem(liveStroke)
            }

            // 7. Draw Visual Eraser Contact Cursor
            if (activeTool == DrawingTool.ERASER && eraserTouchPosition != null) {
                val ePos = eraserTouchPosition!!
                val eRadius = eraserSize
                drawCircle(
                    color = Color.Black.copy(alpha = 0.15f),
                    radius = eRadius,
                    center = ePos
                )
                drawCircle(
                    color = primaryColor,
                    radius = eRadius,
                    center = ePos,
                    style = Stroke(width = 2.5f)
                )
                drawCircle(
                    color = Color.White,
                    radius = 3.5f,
                    center = ePos
                )
            }
        }

        // Read-Only / View Mode Status Overlay Banner
        if (isTouchGuardEnabled) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "🔒 Read-Only Mode (Pinch to Zoom & Pan)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        // Overlay Interactive Controls for Images (Move, Resize, Rotate, Quick Actions)
        for (img in images) {
            val isSelected = selectedImageId == img.id
            val xDp = with(density) { img.x.toDp() }
            val yDp = with(density) { img.y.toDp() }
            val widthDp = with(density) { img.width.toDp() }
            val heightDp = with(density) { img.height.toDp() }

            // Bounding box overlay for image selection, drag, and pinch-to-resize
            Box(
                modifier = Modifier
                    .offset(x = xDp, y = yDp)
                    .size(width = widthDp, height = heightDp)
                    .then(
                        if (isSelected && !isTouchGuardEnabled) {
                            Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                        } else {
                            Modifier
                        }
                    )
                    .pointerInput(img.id, isTouchGuardEnabled, isSelected) {
                        if (!isTouchGuardEnabled) {
                            if (!isSelected) {
                                detectTapGestures(
                                    onTap = {
                                        selectedImageId = img.id
                                    }
                                )
                            } else {
                                // Pinch & Pan Gestures directly on selected image
                                detectTransformGestures { _, pan, zoom, rotation ->
                                    val newW = (img.width * zoom).coerceIn(80f, 2500f)
                                    val newH = (img.height * zoom).coerceIn(80f, 2500f)
                                    val newX = (img.x + pan.x).coerceAtLeast(0f)
                                    val newY = (img.y + pan.y).coerceAtLeast(0f)
                                    val newRot = (img.rotationDegrees + rotation) % 360f
                                    onImageUpdated(
                                        img.copy(
                                            x = newX,
                                            y = newY,
                                            width = newW,
                                            height = newH,
                                            rotationDegrees = newRot
                                        )
                                    )
                                }
                            }
                        }
                    }
            ) {
                if (isSelected && !isTouchGuardEnabled) {
                    // Floating Quick Actions Toolbar above the Image
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        tonalElevation = 6.dp,
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (-46).dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Zoom Out (-20%)
                            IconButton(
                                onClick = {
                                    val newW = (img.width * 0.8f).coerceAtLeast(80f)
                                    val newH = (img.height * 0.8f).coerceAtLeast(80f)
                                    onImageUpdated(img.copy(width = newW, height = newH))
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Smaller", modifier = Modifier.size(16.dp))
                            }

                            // Zoom In (+20%)
                            IconButton(
                                onClick = {
                                    val newW = (img.width * 1.2f).coerceAtMost(2500f)
                                    val newH = (img.height * 1.2f).coerceAtMost(2500f)
                                    onImageUpdated(img.copy(width = newW, height = newH))
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Larger", modifier = Modifier.size(16.dp))
                            }

                            // Fit Canvas Width
                            IconButton(
                                onClick = {
                                    val targetWidth = (canvasSize.width * 0.9f).coerceAtLeast(200f)
                                    val ratio = if (img.width > 0f) img.height / img.width else 1f
                                    val targetHeight = targetWidth * ratio
                                    onImageUpdated(img.copy(x = 20f, width = targetWidth, height = targetHeight))
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.FitScreen, contentDescription = "Fit Width", modifier = Modifier.size(16.dp))
                            }

                            // Rotate 90°
                            IconButton(
                                onClick = {
                                    val newRot = (img.rotationDegrees + 90f) % 360f
                                    onImageUpdated(img.copy(rotationDegrees = newRot))
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.RotateRight, contentDescription = "Rotate 90", modifier = Modifier.size(16.dp))
                            }

                            // Delete Image
                            IconButton(
                                onClick = {
                                    onImageRemoved(img.id)
                                    selectedImageId = null
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            }

                            // Done / Deselect
                            IconButton(
                                onClick = { selectedImageId = null },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "Done", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // 1. Delete Button Top-Right Handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 12.dp, y = (-12).dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error)
                            .shadow(4.dp, CircleShape)
                            .pointerInput(Unit) {
                                detectTapGestures {
                                    onImageRemoved(img.id)
                                    selectedImageId = null
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Delete Image", tint = Color.White, modifier = Modifier.size(18.dp))
                    }

                    // 2. Move / Drag Handle Top-Left
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset(x = (-12).dp, y = (-12).dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .shadow(4.dp, CircleShape)
                            .pointerInput(img.id) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val newX = (img.x + dragAmount.x).coerceAtLeast(0f)
                                    val newY = (img.y + dragAmount.y).coerceAtLeast(0f)
                                    onImageUpdated(img.copy(x = newX, y = newY))
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenWith,
                            contentDescription = "Move Image",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // 3. Free Resize Handle Bottom-Right (Drag to resize width & height)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 12.dp, y = 12.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary)
                            .shadow(4.dp, CircleShape)
                            .pointerInput(img.id) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val newW = (img.width + dragAmount.x).coerceIn(80f, 2500f)
                                    val newH = (img.height + dragAmount.y).coerceIn(80f, 2500f)
                                    onImageUpdated(img.copy(width = newW, height = newH))
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("⤡", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    // 4. Proportional Resize Handle Bottom-Left
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = (-12).dp, y = 12.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiary)
                            .shadow(4.dp, CircleShape)
                            .pointerInput(img.id) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val ratio = if (img.width > 0f) img.height / img.width else 1f
                                    val newW = (img.width - dragAmount.x).coerceIn(80f, 2500f)
                                    val newH = (newW * ratio).coerceIn(80f, 2500f)
                                    val newX = (img.x + dragAmount.x).coerceAtLeast(0f)
                                    onImageUpdated(img.copy(x = newX, width = newW, height = newH))
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("⤢", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Overlay Text Notes
        for (textNote in textNotes) {
            var noteOffset by remember(textNote.id, textNote.x, textNote.y) { mutableStateOf(Offset(textNote.x, textNote.y)) }
            Card(
                modifier = Modifier
                    .offset { IntOffset(noteOffset.x.roundToInt(), noteOffset.y.roundToInt()) }
                    .padding(4.dp)
                    .pointerInput(textNote.id) {
                        if (!isTouchGuardEnabled) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                noteOffset += dragAmount
                                onTextNoteUpdated(textNote.copy(x = noteOffset.x, y = noteOffset.y))
                            }
                        }
                    },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f)
                ),
                shape = RoundedCornerShape(8.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = textNote.text,
                        fontSize = textNote.fontSize.sp,
                        color = com.example.data.model.hexToColor(textNote.colorHex),
                        modifier = Modifier.padding(4.dp)
                    )
                    if (!isTouchGuardEnabled) {
                        IconButton(
                            onClick = { onTextNoteRemoved(textNote.id) },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Delete Text", modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        // Sleek Touch Guard / Drawing State Status Badge Overlay
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    if (isTouchGuardEnabled) {
                        Color(0xFF21005D).copy(alpha = 0.88f)
                    } else {
                        Color(0xFF1D1B20).copy(alpha = 0.80f)
                    }
                )
                .padding(horizontal = 12.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (isTouchGuardEnabled) Color(0xFFD0BCFF) else Color(0xFF4ADE80)
                        )
                )
                Text(
                    text = if (isTouchGuardEnabled) "Touch Guard Active" else "Drawing Active",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

private fun isDarkColor(color: Color): Boolean {
    val darkness = 1 - (0.299 * color.red + 0.587 * color.green + 0.114 * color.blue)
    return darkness >= 0.5
}

private fun loadImageBitmap(context: Context, uriString: String): ImageBitmap? {
    return try {
        val uri = Uri.parse(uriString)
        val stream: InputStream? = context.contentResolver.openInputStream(uri)
        val bmp = BitmapFactory.decodeStream(stream)
        stream?.close()
        bmp?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

private fun DrawScope.drawPaperBackgroundGrid(
    paperStyle: PaperStyle,
    width: Float,
    height: Float,
    isDarkTheme: Boolean
) {
    val lineCol = if (isDarkTheme) Color(0x22A1A1AA) else Color(0x2864748B)

    when (paperStyle) {
        PaperStyle.RULED -> {
            val spacing = 38.dp.toPx()
            var y = 60.dp.toPx()
            while (y < height) {
                drawLine(
                    color = lineCol,
                    start = Offset(24.dp.toPx(), y),
                    end = Offset(width - 24.dp.toPx(), y),
                    strokeWidth = 1.2f
                )
                y += spacing
            }
            // Vertical margin
            val marginCol = if (isDarkTheme) Color(0x35F87171) else Color(0x40EF4444)
            drawLine(
                color = marginCol,
                start = Offset(64.dp.toPx(), 0f),
                end = Offset(64.dp.toPx(), height),
                strokeWidth = 1.5f
            )
        }
        PaperStyle.GRID -> {
            val step = 32.dp.toPx()
            var x = 0f
            while (x < width) {
                drawLine(color = lineCol, start = Offset(x, 0f), end = Offset(x, height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < height) {
                drawLine(color = lineCol, start = Offset(0f, y), end = Offset(width, y), strokeWidth = 1f)
                y += step
            }
        }
        PaperStyle.DOTS -> {
            val dotCol = if (isDarkTheme) Color(0x30A1A1AA) else Color(0x4564748B)
            val step = 32.dp.toPx()
            var x = 20.dp.toPx()
            while (x < width) {
                var y = 20.dp.toPx()
                while (y < height) {
                    drawCircle(color = dotCol, radius = 1.5.dp.toPx(), center = Offset(x, y))
                    y += step
                }
                x += step
            }
        }
        PaperStyle.CORNELL -> {
            // Header
            drawLine(color = lineCol, start = Offset(0f, 70.dp.toPx()), end = Offset(width, 70.dp.toPx()), strokeWidth = 1.5f)
            // Left Cue Column
            drawLine(color = lineCol, start = Offset(width * 0.28f, 70.dp.toPx()), end = Offset(width * 0.28f, height - 90.dp.toPx()), strokeWidth = 1.5f)
            // Bottom Summary Area
            drawLine(color = lineCol, start = Offset(0f, height - 90.dp.toPx()), end = Offset(width, height - 90.dp.toPx()), strokeWidth = 1.5f)
        }
        PaperStyle.PLAIN -> {
            // Pure blank background
        }
    }
}

private fun DrawScope.drawCanvasShape(shape: CanvasShape, isGhost: Boolean = false) {
    val strokeColor = com.example.data.model.hexToColor(shape.strokeColorHex).copy(alpha = if (isGhost) 0.6f else 1f)
    val fillColor = shape.fillColorHex?.let { com.example.data.model.hexToColor(it).copy(alpha = if (isGhost) 0.4f else 1f) }

    val left = minOf(shape.startX, shape.endX)
    val right = maxOf(shape.startX, shape.endX)
    val top = minOf(shape.startY, shape.endY)
    val bottom = maxOf(shape.startY, shape.endY)
    val width = right - left
    val height = bottom - top

    val strokeStyle = Stroke(width = shape.strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

    when (shape.shapeType) {
        ShapeType.RECTANGLE -> {
            if (shape.isFilled && fillColor != null) {
                drawRect(color = fillColor, topLeft = Offset(left, top), size = Size(width, height), style = Fill)
            }
            drawRect(color = strokeColor, topLeft = Offset(left, top), size = Size(width, height), style = strokeStyle)
        }
        ShapeType.SQUARE -> {
            val size = minOf(width, height)
            if (shape.isFilled && fillColor != null) {
                drawRoundRect(color = fillColor, topLeft = Offset(left, top), size = Size(size, size), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f), style = Fill)
            }
            drawRoundRect(color = strokeColor, topLeft = Offset(left, top), size = Size(size, size), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f), style = strokeStyle)
        }
        ShapeType.CIRCLE -> {
            val radius = minOf(width, height) / 2f
            val center = Offset((left + right) / 2f, (top + bottom) / 2f)
            if (shape.isFilled && fillColor != null) {
                drawCircle(color = fillColor, radius = radius, center = center, style = Fill)
            }
            drawCircle(color = strokeColor, radius = radius, center = center, style = strokeStyle)
        }
        ShapeType.ELLIPSE -> {
            if (shape.isFilled && fillColor != null) {
                drawOval(color = fillColor, topLeft = Offset(left, top), size = Size(width, height), style = Fill)
            }
            drawOval(color = strokeColor, topLeft = Offset(left, top), size = Size(width, height), style = strokeStyle)
        }
        ShapeType.LINE -> {
            drawLine(color = strokeColor, start = Offset(shape.startX, shape.startY), end = Offset(shape.endX, shape.endY), strokeWidth = shape.strokeWidth, cap = StrokeCap.Round)
        }
        ShapeType.ARROW -> {
            drawArrowVector(shape.startX, shape.startY, shape.endX, shape.endY, strokeColor, shape.strokeWidth, false)
        }
        ShapeType.DOUBLE_ARROW -> {
            drawArrowVector(shape.startX, shape.startY, shape.endX, shape.endY, strokeColor, shape.strokeWidth, true)
        }
        ShapeType.TRIANGLE -> {
            val path = Path().apply {
                moveTo((left + right) / 2f, top)
                lineTo(right, bottom)
                lineTo(left, bottom)
                close()
            }
            if (shape.isFilled && fillColor != null) {
                drawPath(path = path, color = fillColor, style = Fill)
            }
            drawPath(path = path, color = strokeColor, style = strokeStyle)
        }
        ShapeType.STAR -> {
            val center = Offset((left + right) / 2f, (top + bottom) / 2f)
            val radius = minOf(width, height) / 2f
            val path = Path()
            val innerRadius = radius * 0.45f
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) radius else innerRadius
                val angle = i * Math.PI / 5 - Math.PI / 2
                val x = (center.x + r * cos(angle)).toFloat()
                val y = (center.y + r * sin(angle)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            if (shape.isFilled && fillColor != null) {
                drawPath(path = path, color = fillColor, style = Fill)
            }
            drawPath(path = path, color = strokeColor, style = strokeStyle)
        }
        ShapeType.POLYGON -> {
            val center = Offset((left + right) / 2f, (top + bottom) / 2f)
            val radius = minOf(width, height) / 2f
            val path = Path()
            for (i in 0 until 6) {
                val angle = i * 2 * Math.PI / 6 - Math.PI / 2
                val x = (center.x + radius * cos(angle)).toFloat()
                val y = (center.y + radius * sin(angle)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            if (shape.isFilled && fillColor != null) {
                drawPath(path = path, color = fillColor, style = Fill)
            }
            drawPath(path = path, color = strokeColor, style = strokeStyle)
        }
    }
}

private fun DrawScope.drawArrowVector(
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
    color: Color,
    strokeWidth: Float,
    isDoubleArrow: Boolean
) {
    drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidth, cap = StrokeCap.Round)
    val angle = Math.atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
    val headLen = strokeWidth * 3.5f + 12f
    val headAngle = Math.PI / 6

    val p1X = (x2 - headLen * cos(angle - headAngle)).toFloat()
    val p1Y = (y2 - headLen * sin(angle - headAngle)).toFloat()
    val p2X = (x2 - headLen * cos(angle + headAngle)).toFloat()
    val p2Y = (y2 - headLen * sin(angle + headAngle)).toFloat()

    drawLine(color = color, start = Offset(x2, y2), end = Offset(p1X, p1Y), strokeWidth = strokeWidth, cap = StrokeCap.Round)
    drawLine(color = color, start = Offset(x2, y2), end = Offset(p2X, p2Y), strokeWidth = strokeWidth, cap = StrokeCap.Round)

    if (isDoubleArrow) {
        val revAngle = angle + Math.PI
        val rp1X = (x1 - headLen * cos(revAngle - headAngle)).toFloat()
        val rp1Y = (y1 - headLen * sin(revAngle - headAngle)).toFloat()
        val rp2X = (x1 - headLen * cos(revAngle + headAngle)).toFloat()
        val rp2Y = (y1 - headLen * sin(revAngle + headAngle)).toFloat()

        drawLine(color = color, start = Offset(x1, y1), end = Offset(rp1X, rp1Y), strokeWidth = strokeWidth, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(x1, y1), end = Offset(rp2X, rp2Y), strokeWidth = strokeWidth, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawStrokeItem(stroke: DrawingStroke) {
    if (stroke.points.isEmpty()) return

    val baseColor = com.example.data.model.hexToColor(stroke.colorHex)
    val points = stroke.points

    when (stroke.tool) {
        DrawingTool.BRUSH -> {
            // Real Brush Physics: Dual-layer watercolor feathered wash + tapered dynamic segments
            if (points.size == 1) {
                drawCircle(
                    color = baseColor.copy(alpha = stroke.alpha * 0.8f),
                    radius = stroke.strokeWidth * 0.7f,
                    center = Offset(points[0].x, points[0].y)
                )
                return
            }

            // Layer 1: Soft feathered watercolor wash
            val washPath = Path()
            washPath.moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                val midX = (prev.x + curr.x) / 2f
                val midY = (prev.y + curr.y) / 2f
                washPath.quadraticTo(prev.x, prev.y, midX, midY)
            }
            washPath.lineTo(points.last().x, points.last().y)

            drawPath(
                path = washPath,
                color = baseColor.copy(alpha = (stroke.alpha * 0.28f).coerceIn(0f, 1f)),
                style = Stroke(width = stroke.strokeWidth * 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Layer 2: Core Tapered Bristle Stroke with speed & pressure dynamic interpolation
            for (i in 1 until points.size) {
                val p0 = points[i - 1]
                val p1 = points[i]
                val dist = hypot(p1.x - p0.x, p1.y - p0.y)

                val speedFactor = (1.2f - (dist / 60f).coerceIn(0f, 0.6f))
                val progress = i.toFloat() / points.size.toFloat()
                val taperMultiplier = if (progress < 0.15f) {
                    (progress / 0.15f).coerceIn(0.4f, 1f)
                } else if (progress > 0.85f) {
                    ((1f - progress) / 0.15f).coerceIn(0.4f, 1f)
                } else 1f

                val segWidth = stroke.strokeWidth * speedFactor * taperMultiplier * p1.pressure.coerceIn(0.6f, 1.4f)
                drawLine(
                    color = baseColor.copy(alpha = (stroke.alpha * 0.88f).coerceIn(0f, 1f)),
                    start = Offset(p0.x, p0.y),
                    end = Offset(p1.x, p1.y),
                    strokeWidth = segWidth,
                    cap = StrokeCap.Round
                )
            }
        }

        DrawingTool.CALLIGRAPHY -> {
            // Real Marker / Calligraphy Physics: 45° angled chisel ribbon geometry
            val chiselAngle = Math.PI / 4.0
            val nibRadius = stroke.strokeWidth * 1.1f
            val chiselDx = (nibRadius * cos(chiselAngle)).toFloat()
            val chiselDy = (nibRadius * sin(chiselAngle)).toFloat()
            val markerColor = baseColor.copy(alpha = (stroke.alpha * 0.92f).coerceIn(0f, 1f))

            for (i in 0 until points.size) {
                val p = points[i]
                val nibPath = Path().apply {
                    moveTo(p.x - chiselDx, p.y - chiselDy)
                    lineTo(p.x + chiselDx, p.y + chiselDy)
                    lineTo(p.x + chiselDx + 1.5f, p.y + chiselDy + 1.5f)
                    lineTo(p.x - chiselDx + 1.5f, p.y - chiselDy + 1.5f)
                    close()
                }
                drawPath(nibPath, color = markerColor, style = Fill)

                if (i > 0) {
                    val prev = points[i - 1]
                    val ribbon = Path().apply {
                        moveTo(prev.x - chiselDx, prev.y - chiselDy)
                        lineTo(prev.x + chiselDx, prev.y + chiselDy)
                        lineTo(p.x + chiselDx, p.y + chiselDy)
                        lineTo(p.x - chiselDx, p.y - chiselDy)
                        close()
                    }
                    drawPath(ribbon, color = markerColor, style = Fill)
                }
            }
        }

        DrawingTool.HIGHLIGHTER -> {
            val finalColor = baseColor.copy(alpha = 0.38f)
            val strokeStyle = Stroke(
                width = stroke.strokeWidth * 2.4f,
                cap = StrokeCap.Square,
                join = StrokeJoin.Bevel
            )

            if (points.size == 1) {
                drawCircle(
                    color = finalColor,
                    radius = (stroke.strokeWidth * 2.4f) / 2f,
                    center = Offset(points[0].x, points[0].y)
                )
            } else {
                val path = Path()
                path.moveTo(points[0].x, points[0].y)
                for (i in 1 until points.size) {
                    val prev = points[i - 1]
                    val curr = points[i]
                    val midX = (prev.x + curr.x) / 2f
                    val midY = (prev.y + curr.y) / 2f
                    path.quadraticTo(prev.x, prev.y, midX, midY)
                }
                path.lineTo(points.last().x, points.last().y)
                drawPath(path = path, color = finalColor, style = strokeStyle)
            }
        }

        DrawingTool.PEN -> {
            val finalColor = baseColor.copy(alpha = stroke.alpha)
            val strokeStyle = Stroke(
                width = stroke.strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )

            if (points.size == 1) {
                drawCircle(
                    color = finalColor,
                    radius = stroke.strokeWidth / 2f,
                    center = Offset(points[0].x, points[0].y)
                )
            } else {
                val path = Path()
                path.moveTo(points[0].x, points[0].y)
                for (i in 1 until points.size) {
                    val prev = points[i - 1]
                    val curr = points[i]
                    val midX = (prev.x + curr.x) / 2f
                    val midY = (prev.y + curr.y) / 2f
                    path.quadraticTo(prev.x, prev.y, midX, midY)
                }
                path.lineTo(points.last().x, points.last().y)
                drawPath(path = path, color = finalColor, style = strokeStyle)
            }
        }

        DrawingTool.ERASER -> {}
    }
}
