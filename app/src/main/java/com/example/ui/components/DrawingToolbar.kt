package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.LineWeight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DrawingTool

data class ToolItem(
    val tool: DrawingTool,
    val label: String,
    val icon: ImageVector,
    val badge: String? = null
)

val DrawingToolsList = listOf(
    ToolItem(DrawingTool.PEN, "Pen", Icons.Default.Create),
    ToolItem(DrawingTool.BRUSH, "Brush", Icons.Default.Brush),
    ToolItem(DrawingTool.CALLIGRAPHY, "Marker", Icons.Default.Draw),
    ToolItem(DrawingTool.HIGHLIGHTER, "Highlighter", Icons.Default.Highlight),
    ToolItem(DrawingTool.SMART_SHAPE, "Smart Shape", Icons.Default.AutoAwesome, badge = "AI"),
    ToolItem(DrawingTool.ERASER, "Eraser", Icons.Default.FormatPaint)
)

private val QuickSleekColors = listOf(
    Color(0xFF0F172A), // Ink Black
    Color(0xFF6750A4), // Deep Purple
    Color(0xFFB3261E), // Crimson Red
    Color(0xFF2563EB), // Royal Blue
    Color(0xFF10B981), // Emerald Green
    Color(0xFFF59E0B), // Warm Amber
    Color(0xFFFACC15)  // Highlighter Yellow
)

private val EraserPresetSizes = listOf(
    12f to "12pt",
    24f to "24pt",
    40f to "40pt",
    64f to "64pt",
    96f to "96pt"
)

@Composable
fun DrawingToolbar(
    activeTool: DrawingTool,
    activeColor: Color,
    activeStrokeWidth: Float,
    eraserSize: Float = 28f,
    isSmartShapeMode: Boolean = false,
    isTouchGuardEnabled: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onToolSelected: (DrawingTool) -> Unit,
    onColorSelected: (Color) -> Unit,
    onColorPickerClicked: () -> Unit,
    onThicknessChanged: (Float) -> Unit,
    onEraserSizeChanged: (Float) -> Unit = {},
    onTouchGuardToggled: () -> Unit,
    onShapePickerClicked: () -> Unit,
    onAddImageClicked: () -> Unit,
    onUndoClicked: () -> Unit,
    onRedoClicked: () -> Unit,
    onOcrClicked: () -> Unit,
    onExportPdfClicked: () -> Unit,
    onPaperStylePickerClicked: () -> Unit,
    onAddNewPageClicked: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showThicknessSlider by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Popover for Thickness / Eraser Size Slider
        AnimatedVisibility(
            visible = showThicknessSlider,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 })
        ) {
            Surface(
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .shadow(8.dp, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 6.dp
            ) {
                if (activeTool == DrawingTool.ERASER) {
                    // Eraser Size Popover
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .width(300.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size((eraserSize / 2f).coerceIn(6f, 32f).dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Slider(
                            value = eraserSize,
                            onValueChange = onEraserSizeChanged,
                            valueRange = 6f..120f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("eraser_size_slider")
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "${eraserSize.toInt()}pt",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    // Stroke Thickness Popover
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .width(280.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size((activeStrokeWidth.coerceIn(2f, 32f)).dp)
                                    .clip(CircleShape)
                                    .background(activeColor)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Slider(
                            value = activeStrokeWidth,
                            onValueChange = onThicknessChanged,
                            valueRange = 2f..50f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stroke_thickness_slider")
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "${activeStrokeWidth.toInt()}pt",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Main Sleek Bottom Floating Tool Dock
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    RoundedCornerShape(28.dp)
                )
                .testTag("drawing_toolbar_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                // Top Row: Either Eraser Size Adjuster OR Color Swatches & Stroke Thickness
                if (activeTool == DrawingTool.ERASER) {
                    // Eraser Size Control Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Eraser Size:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Quick preset chips
                            EraserPresetSizes.forEach { (sizeVal, sizeLabel) ->
                                val isSelected = (eraserSize - sizeVal) in -3f..3f
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onEraserSizeChanged(sizeVal) }
                                ) {
                                    Text(
                                        text = sizeLabel,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        // Eraser continuous slider
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Slider(
                                value = eraserSize,
                                onValueChange = onEraserSizeChanged,
                                valueRange = 6f..120f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .height(24.dp)
                                    .testTag("eraser_quick_slider")
                            )
                        }

                        IconButton(
                            onClick = { showThicknessSlider = !showThicknessSlider },
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("eraser_size_detail_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.LineWeight,
                                contentDescription = "Fine-tune Eraser Size",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    // Regular Drawing Tools Color & Thickness Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Quick Color Swatches
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QuickSleekColors.forEach { col ->
                                val isSelected = activeColor == col
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    2.5.dp,
                                                    MaterialTheme.colorScheme.onSurface,
                                                    CircleShape
                                                )
                                            } else {
                                                Modifier.border(
                                                    1.dp,
                                                    Color.White.copy(alpha = 0.5f),
                                                    CircleShape
                                                )
                                            }
                                        )
                                        .clickable {
                                            onColorSelected(col)
                                        }
                                        .testTag("quick_color_${col.value}")
                                )
                            }

                            // Full Palette Launcher Icon
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                    .clickable { onColorPickerClicked() }
                                    .testTag("color_picker_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = "Color Palette",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        // Integrated Slim Thickness Slider
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Slider(
                                value = activeStrokeWidth,
                                onValueChange = onThicknessChanged,
                                valueRange = 2f..48f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .height(24.dp)
                                    .testTag("stroke_quick_slider")
                            )
                        }

                        // Thickness Detail Toggle
                        IconButton(
                            onClick = { showThicknessSlider = !showThicknessSlider },
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("thickness_picker_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.LineWeight,
                                contentDescription = "Adjust Thickness",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Bottom Row: Drawing Tools, Smart Shape, Add Image & Primary Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Drawing Tool Items (Pen, Brush, Marker, Highlighter, Smart Shape, Eraser)
                    DrawingToolsList.forEach { item ->
                        val isSelected = activeTool == item.tool && !isTouchGuardEnabled
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (isTouchGuardEnabled) onTouchGuardToggled()
                                    onToolSelected(item.tool)
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .testTag("tool_btn_${item.tool.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(if (item.tool == DrawingTool.SMART_SHAPE) 56.dp else 46.dp)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(
                                        if (isSelected) {
                                            if (item.tool == DrawingTool.SMART_SHAPE) Color(0xFFD0BCFF)
                                            else MaterialTheme.colorScheme.primaryContainer
                                        } else Color.Transparent
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = if (isSelected) {
                                            if (item.tool == DrawingTool.SMART_SHAPE) Color(0xFF381E72)
                                            else MaterialTheme.colorScheme.onPrimaryContainer
                                        } else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    if (item.badge != null) {
                                        Text(
                                            text = item.badge,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isSelected) Color(0xFF381E72) else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) {
                                    if (item.tool == DrawingTool.SMART_SHAPE) Color(0xFF381E72)
                                    else MaterialTheme.colorScheme.primary
                                } else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Smart Shapes Action Picker
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onShapePickerClicked() }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("shapes_menu_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(30.dp)
                                .clip(RoundedCornerShape(15.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Category,
                                contentDescription = "Geometric Shapes",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Shapes",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Prominent Add Image Action Button
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onAddImageClicked() }
                            .testTag("add_image_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = "Add Image",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Add Image",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    // Touch Guard / Read-Only Mode Toggle
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onTouchGuardToggled() }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("touch_guard_toggle_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(50.dp)
                                .height(30.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(
                                    if (isTouchGuardEnabled) MaterialTheme.colorScheme.tertiaryContainer else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isTouchGuardEnabled) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = if (isTouchGuardEnabled) "Read-Only Mode Enabled" else "Drawing Mode Enabled",
                                tint = if (isTouchGuardEnabled) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isTouchGuardEnabled) "Read-Only" else "Draw Mode",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.5.sp,
                            fontWeight = if (isTouchGuardEnabled) FontWeight.Bold else FontWeight.Normal,
                            color = if (isTouchGuardEnabled) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Divider
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(24.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )

                    // Undo / Redo
                    IconButton(
                        onClick = onUndoClicked,
                        enabled = canUndo,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("undo_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = if (canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onRedoClicked,
                        enabled = canRedo,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("redo_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Redo",
                            tint = if (canRedo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Smart OCR Gemini AI Sparkle Button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFD0BCFF))
                            .clickable { onOcrClicked() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("gemini_ocr_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI OCR",
                                tint = Color(0xFF381E72),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "AI",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF381E72)
                            )
                        }
                    }

                    // Export PDF Button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable { onExportPdfClicked() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("export_pdf_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = "Export PDF",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "PDF",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
