package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val VibrantPalettes = listOf(
    0xFF0F172A, // Ink Black
    0xFF3B82F6, // Blue
    0xFF10B981, // Emerald Green
    0xFFEF4444, // Crimson Red
    0xFF8B5CF6, // Purple
    0xFFF59E0B, // Amber
    0xFFEC4899, // Pink
    0xFF06B6D4, // Cyan
    0xFF6366F1, // Indigo
    0xFF14B8A6  // Teal
)

val PastelPalettes = listOf(
    0xFF94A3B8, // Soft Slate
    0xFF93C5FD, // Soft Blue
    0xFF86EFAC, // Soft Green
    0xFFFCA5A5, // Soft Red
    0xFFC4B5FD, // Soft Purple
    0xFFFDE68A, // Soft Yellow
    0xFFFBCFE8, // Soft Pink
    0xFFA5F3FC, // Soft Cyan
    0xFFFED7AA, // Soft Orange
    0xFFD1D5DB  // Light Grey
)

val EarthyPalettes = listOf(
    0xFF451A03, // Dark Wood
    0xFF78350F, // Saddle Brown
    0xFF92400E, // Amber Earth
    0xFF365314, // Forest Moss
    0xFF14532D, // Deep Pine
    0xFF1E293B, // Charcoal
    0xFF475569, // Muted Slate
    0xFF0284C7, // Ocean Deep
    0xFFD97706, // Terracotta
    0xFFB45309  // Sienna
)

val HighlighterPalettes = listOf(
    0xFFFFE600, // Vivid Yellow
    0xFF00FF66, // Vivid Green
    0xFFFF0066, // Vivid Neon Pink
    0xFF00E5FF, // Vivid Cyan
    0xFFFF9900, // Vivid Orange
    0xFFD946EF  // Vivid Fuchsia
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ColorPickerSheet(
    selectedColor: Color,
    onColorSelected: (Color) -> Unit,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }

    var hue by remember {
        mutableFloatStateOf(
            FloatArray(3).apply {
                android.graphics.Color.colorToHSV(selectedColor.toArgb(), this)
            }[0]
        )
    }
    var saturation by remember {
        mutableFloatStateOf(
            FloatArray(3).apply {
                android.graphics.Color.colorToHSV(selectedColor.toArgb(), this)
            }[1]
        )
    }
    var value by remember {
        mutableFloatStateOf(
            FloatArray(3).apply {
                android.graphics.Color.colorToHSV(selectedColor.toArgb(), this)
            }[2]
        )
    }

    val customColor = remember(hue, saturation, value) {
        val hsv = floatArrayOf(hue, saturation, value)
        Color(android.graphics.Color.HSVToColor(hsv))
    }

    var hexInputText by remember {
        mutableStateOf(String.format("%06X", 0xFFFFFF and selectedColor.toArgb()))
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("color_picker_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Header with Preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (selectedTab == 0) selectedColor else customColor)
                            .border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Color Palette",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "#" + String.format(
                                "%06X",
                                0xFFFFFF and (if (selectedTab == 0) selectedColor.toArgb() else customColor.toArgb())
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = {
                        if (selectedTab == 1) {
                            onColorSelected(customColor)
                        }
                        onDismissRequest()
                    },
                    modifier = Modifier.testTag("color_apply_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("Apply")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Canva Presets", fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Custom / HEX", fontWeight = FontWeight.SemiBold) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (selectedTab == 0) {
                // Preset Categories
                Text(
                    text = "Classic & Vibrant",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                ColorRow(VibrantPalettes, selectedColor) {
                    onColorSelected(it)
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Pastel Tones",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                ColorRow(PastelPalettes, selectedColor) {
                    onColorSelected(it)
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Highlighter Neons",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                ColorRow(HighlighterPalettes, selectedColor) {
                    onColorSelected(it)
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Earthy & Neutral",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                ColorRow(EarthyPalettes, selectedColor) {
                    onColorSelected(it)
                }
            } else {
                // Custom Color Wheel / HSV Sliders + HEX Input
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Hue Spectrum",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Slider(
                            value = hue,
                            onValueChange = {
                                hue = it
                                hexInputText = String.format("%06X", 0xFFFFFF and customColor.toArgb())
                            },
                            valueRange = 0f..360f,
                            modifier = Modifier.testTag("hue_slider")
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Saturation: ${(saturation * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Slider(
                            value = saturation,
                            onValueChange = {
                                saturation = it
                                hexInputText = String.format("%06X", 0xFFFFFF and customColor.toArgb())
                            },
                            valueRange = 0f..1f,
                            modifier = Modifier.testTag("saturation_slider")
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Brightness: ${(value * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Slider(
                            value = value,
                            onValueChange = {
                                value = it
                                hexInputText = String.format("%06X", 0xFFFFFF and customColor.toArgb())
                            },
                            valueRange = 0f..1f,
                            modifier = Modifier.testTag("brightness_slider")
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = hexInputText,
                                onValueChange = { input ->
                                    val cleaned = input.filter { it.isLetterOrDigit() }.take(6)
                                    hexInputText = cleaned
                                    if (cleaned.length == 6) {
                                        try {
                                            val parsed = android.graphics.Color.parseColor("#$cleaned")
                                            val hsv = FloatArray(3)
                                            android.graphics.Color.colorToHSV(parsed, hsv)
                                            hue = hsv[0]
                                            saturation = hsv[1]
                                            value = hsv[2]
                                        } catch (_: Exception) {}
                                    }
                                },
                                label = { Text("HEX Code") },
                                prefix = { Text("#", fontWeight = FontWeight.Bold) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hex_color_input")
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(customColor)
                                    .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ColorRow(
    colors: List<Long>,
    selectedColor: Color,
    onSelect: (Color) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        colors.forEach { colorHex ->
            val color = Color(colorHex)
            val isSelected = selectedColor.toArgb() == color.toArgb()
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.15f),
                        shape = CircleShape
                    )
                    .clickable { onSelect(color) }
                    .testTag("color_item_${String.format("%06X", 0xFFFFFF and colorHex.toInt())}"),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = if (isColorDark(color)) Color.White else Color.Black,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private fun isColorDark(color: Color): Boolean {
    val darkness = 1 - (0.299 * color.red + 0.587 * color.green + 0.114 * color.blue)
    return darkness >= 0.5
}
