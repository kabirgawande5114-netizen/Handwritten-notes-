package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PaperStyle

data class PaperStyleOption(
    val style: PaperStyle,
    val name: String,
    val description: String
)

val PaperStylesList = listOf(
    PaperStyleOption(PaperStyle.RULED, "Ruled / Lined", "Standard notebook ruled lines"),
    PaperStyleOption(PaperStyle.GRID, "Graph Grid", "Math and engineering quad grid"),
    PaperStyleOption(PaperStyle.DOTS, "Dot Matrix", "Bullet journaling dot matrix"),
    PaperStyleOption(PaperStyle.CORNELL, "Cornell Notes", "Cue column & summary sections"),
    PaperStyleOption(PaperStyle.PLAIN, "Plain Canvas", "Clean blank digital sheet")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaperStylePickerSheet(
    currentStyle: PaperStyle,
    onStyleSelected: (PaperStyle) -> Unit,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("paper_style_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Paper Template Style",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Choose canvas background pattern for your handwritten notes",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PaperStylesList.forEach { option ->
                    val isSelected = currentStyle == option.style
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ),
                        border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onStyleSelected(option.style)
                                onDismissRequest()
                            }
                            .testTag("paper_style_${option.style.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Mini canvas preview
                            Box(
                                modifier = Modifier
                                    .size(54.dp, 44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                PaperThumbnailPreview(option.style)
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = option.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun PaperThumbnailPreview(style: PaperStyle) {
    Canvas(modifier = Modifier.size(54.dp, 44.dp)) {
        val w = size.width
        val h = size.height
        val lineCol = Color(0x5594A3B8)

        when (style) {
            PaperStyle.RULED -> {
                var y = 10f
                while (y < h) {
                    drawLine(color = lineCol, start = Offset(6f, y), end = Offset(w - 6f, y), strokeWidth = 1f)
                    y += 10f
                }
                drawLine(color = Color(0x66EF4444), start = Offset(14f, 0f), end = Offset(14f, h), strokeWidth = 1f)
            }
            PaperStyle.GRID -> {
                var x = 0f
                while (x < w) {
                    drawLine(color = lineCol, start = Offset(x, 0f), end = Offset(x, h), strokeWidth = 0.8f)
                    x += 9f
                }
                var y = 0f
                while (y < h) {
                    drawLine(color = lineCol, start = Offset(0f, y), end = Offset(w, y), strokeWidth = 0.8f)
                    y += 9f
                }
            }
            PaperStyle.DOTS -> {
                var x = 8f
                while (x < w) {
                    var y = 8f
                    while (y < h) {
                        drawCircle(color = lineCol, radius = 1f, center = Offset(x, y))
                        y += 9f
                    }
                    x += 9f
                }
            }
            PaperStyle.CORNELL -> {
                drawLine(color = lineCol, start = Offset(0f, 10f), end = Offset(w, 10f), strokeWidth = 1f)
                drawLine(color = lineCol, start = Offset(w * 0.35f, 10f), end = Offset(w * 0.35f, h - 12f), strokeWidth = 1f)
                drawLine(color = lineCol, start = Offset(0f, h - 12f), end = Offset(w, h - 12f), strokeWidth = 1f)
            }
            PaperStyle.PLAIN -> {
                // Plain
            }
        }
    }
}
