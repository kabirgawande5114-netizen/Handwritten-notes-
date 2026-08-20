package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.LineWeight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ShapeType
import kotlin.math.cos
import kotlin.math.sin

data class ShapeItem(
    val type: ShapeType,
    val label: String
)

val AllShapes = listOf(
    ShapeItem(ShapeType.RECTANGLE, "Rectangle"),
    ShapeItem(ShapeType.SQUARE, "Square"),
    ShapeItem(ShapeType.CIRCLE, "Circle"),
    ShapeItem(ShapeType.ELLIPSE, "Ellipse"),
    ShapeItem(ShapeType.LINE, "Line"),
    ShapeItem(ShapeType.ARROW, "Arrow"),
    ShapeItem(ShapeType.DOUBLE_ARROW, "Double Arrow"),
    ShapeItem(ShapeType.TRIANGLE, "Triangle"),
    ShapeItem(ShapeType.STAR, "Star (5-Pt)"),
    ShapeItem(ShapeType.POLYGON, "Polygon")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShapePickerWindow(
    currentShapeType: ShapeType?,
    strokeColor: Color,
    fillColor: Color,
    isFilled: Boolean,
    strokeWidth: Float,
    onShapeConfigured: (type: ShapeType, strokeWidth: Float, strokeColor: Color, isFilled: Boolean, fillColor: Color) -> Unit,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedType by remember { mutableStateOf(currentShapeType ?: ShapeType.RECTANGLE) }
    var widthState by remember { mutableFloatStateOf(strokeWidth) }
    var filledState by remember { mutableStateOf(isFilled) }
    var selectedStrokeColor by remember { mutableStateOf(strokeColor) }
    var selectedFillColor by remember { mutableStateOf(fillColor) }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("shape_picker_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Smart Vector Shapes",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Select a shape to insert onto the active note canvas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = {
                        onShapeConfigured(selectedType, widthState, selectedStrokeColor, filledState, selectedFillColor)
                        onDismissRequest()
                    },
                    modifier = Modifier.testTag("insert_shape_button")
                ) {
                    Text("Place Shape")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Grid of shapes
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AllShapes) { item ->
                    val isSelected = selectedType == item.type
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .clickable { selectedType = item.type }
                            .testTag("shape_item_${item.type.name}")
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(8.dp)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier.size(36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ShapeIconPreview(
                                    type = item.type,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                maxLines = 1,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Stroke Thickness Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.LineWeight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Border Width: ${widthState.toInt()} px",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Slider(
                value = widthState,
                onValueChange = { widthState = it },
                valueRange = 2f..32f,
                modifier = Modifier.testTag("shape_thickness_slider")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Fill shape toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.FormatPaint,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Fill Inside Shape",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Switch(
                    checked = filledState,
                    onCheckedChange = { filledState = it },
                    modifier = Modifier.testTag("shape_fill_switch")
                )
            }

            if (filledState) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Fill Color:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        0xFFBFDBFE, // Light Blue
                        0xFFBBF7D0, // Light Green
                        0xFFFECACA, // Light Red
                        0xFFDDD6FE, // Light Purple
                        0xFFFEF08A, // Light Yellow
                        0xFFFDE047, // Yellow
                        0xFFFED7AA, // Peach
                        0xFFE2E8F0  // Slate
                    ).forEach { colorHex ->
                        val col = Color(colorHex)
                        val isColSelected = selectedFillColor.toArgb() == col.toArgb()
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(
                                    width = if (isColSelected) 2.dp else 1.dp,
                                    color = if (isColSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.2f),
                                    shape = CircleShape
                                )
                                .clickable { selectedFillColor = col }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun ShapeIconPreview(
    type: ShapeType,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(28.dp)) {
        val w = size.width
        val h = size.height
        val pad = 4f
        val stroke = Stroke(width = 3f, cap = StrokeCap.Round)

        when (type) {
            ShapeType.RECTANGLE -> {
                drawRect(color = color, topLeft = Offset(pad, pad + 4f), size = Size(w - pad * 2, h - pad * 2 - 8f), style = stroke)
            }
            ShapeType.SQUARE -> {
                val s = minOf(w, h) - pad * 2
                drawRect(color = color, topLeft = Offset((w - s) / 2, (h - s) / 2), size = Size(s, s), style = stroke)
            }
            ShapeType.CIRCLE -> {
                val r = (minOf(w, h) - pad * 2) / 2
                drawCircle(color = color, radius = r, center = center, style = stroke)
            }
            ShapeType.ELLIPSE -> {
                drawOval(color = color, topLeft = Offset(pad, pad + 4f), size = Size(w - pad * 2, h - pad * 2 - 8f), style = stroke)
            }
            ShapeType.LINE -> {
                drawLine(color = color, start = Offset(pad, h - pad), end = Offset(w - pad, pad), strokeWidth = 3f, cap = StrokeCap.Round)
            }
            ShapeType.ARROW -> {
                drawLine(color = color, start = Offset(pad, h / 2), end = Offset(w - pad, h / 2), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(color = color, start = Offset(w - pad, h / 2), end = Offset(w - pad - 8f, h / 2 - 6f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(color = color, start = Offset(w - pad, h / 2), end = Offset(w - pad - 8f, h / 2 + 6f), strokeWidth = 3f, cap = StrokeCap.Round)
            }
            ShapeType.DOUBLE_ARROW -> {
                drawLine(color = color, start = Offset(pad + 4f, h / 2), end = Offset(w - pad - 4f, h / 2), strokeWidth = 3f, cap = StrokeCap.Round)
                // Right head
                drawLine(color = color, start = Offset(w - pad - 4f, h / 2), end = Offset(w - pad - 10f, h / 2 - 5f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(color = color, start = Offset(w - pad - 4f, h / 2), end = Offset(w - pad - 10f, h / 2 + 5f), strokeWidth = 3f, cap = StrokeCap.Round)
                // Left head
                drawLine(color = color, start = Offset(pad + 4f, h / 2), end = Offset(pad + 10f, h / 2 - 5f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(color = color, start = Offset(pad + 4f, h / 2), end = Offset(pad + 10f, h / 2 + 5f), strokeWidth = 3f, cap = StrokeCap.Round)
            }
            ShapeType.TRIANGLE -> {
                val path = Path().apply {
                    moveTo(w / 2, pad)
                    lineTo(w - pad, h - pad)
                    lineTo(pad, h - pad)
                    close()
                }
                drawPath(path = path, color = color, style = stroke)
            }
            ShapeType.STAR -> {
                val path = Path()
                val radius = (w - pad * 2) / 2
                val innerRadius = radius * 0.45f
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) radius else innerRadius
                    val angle = i * Math.PI / 5 - Math.PI / 2
                    val x = (center.x + r * cos(angle)).toFloat()
                    val y = (center.y + r * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path = path, color = color, style = stroke)
            }
            ShapeType.POLYGON -> {
                val path = Path()
                val radius = (w - pad * 2) / 2
                for (i in 0 until 6) {
                    val angle = i * 2 * Math.PI / 6 - Math.PI / 2
                    val x = (center.x + radius * cos(angle)).toFloat()
                    val y = (center.y + radius * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path = path, color = color, style = stroke)
            }
        }
    }
}
