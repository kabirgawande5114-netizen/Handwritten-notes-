package com.example.data.model

import androidx.compose.ui.graphics.toArgb
import com.squareup.moshi.JsonClass

enum class DrawingTool {
    PEN,
    BRUSH,
    CALLIGRAPHY,
    HIGHLIGHTER,
    ERASER,
    SMART_SHAPE
}

enum class ShapeType {
    SQUARE,
    RECTANGLE,
    CIRCLE,
    ELLIPSE,
    LINE,
    ARROW,
    DOUBLE_ARROW,
    TRIANGLE,
    STAR,
    POLYGON
}

enum class PaperStyle {
    RULED,
    GRID,
    DOTS,
    PLAIN,
    CORNELL
}

@JsonClass(generateAdapter = true)
data class DrawingPoint(
    val x: Float,
    val y: Float,
    val pressure: Float = 1f
)

@JsonClass(generateAdapter = true)
data class DrawingStroke(
    val id: String,
    val points: List<DrawingPoint>,
    val colorHex: Long,
    val strokeWidth: Float,
    val tool: DrawingTool,
    val alpha: Float = 1f
)

@JsonClass(generateAdapter = true)
data class CanvasShape(
    val id: String,
    val shapeType: ShapeType,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val strokeColorHex: Long,
    val fillColorHex: Long? = null,
    val strokeWidth: Float = 4f,
    val isFilled: Boolean = false
)

@JsonClass(generateAdapter = true)
data class CanvasImage(
    val id: String,
    val uriString: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val rotationDegrees: Float = 0f
)

@JsonClass(generateAdapter = true)
data class CanvasTextNote(
    val id: String,
    val text: String,
    val x: Float,
    val y: Float,
    val fontSize: Float = 16f,
    val colorHex: Long = 0xFF1E293B
)

@JsonClass(generateAdapter = true)
data class NoteCanvasPage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val pageNumber: Int = 1,
    val strokes: List<DrawingStroke> = emptyList(),
    val shapes: List<CanvasShape> = emptyList(),
    val images: List<CanvasImage> = emptyList(),
    val textNotes: List<CanvasTextNote> = emptyList(),
    val paperStyle: String = "RULED"
)

@JsonClass(generateAdapter = true)
data class NoteCanvasData(
    val strokes: List<DrawingStroke> = emptyList(),
    val shapes: List<CanvasShape> = emptyList(),
    val images: List<CanvasImage> = emptyList(),
    val textNotes: List<CanvasTextNote> = emptyList(),
    val pages: List<NoteCanvasPage> = emptyList(),
    val currentPageIndex: Int = 0
) {
    fun getPageCount(): Int = if (pages.isNotEmpty()) pages.size else 1

    /**
     * Returns a normalized list of pages. If pages is empty, creates a single page from root items.
     */
    fun getNormalizedPages(defaultPaperStyle: PaperStyle = PaperStyle.RULED): List<NoteCanvasPage> {
        return if (pages.isNotEmpty()) {
            pages
        } else {
            listOf(
                NoteCanvasPage(
                    id = "page_1",
                    pageNumber = 1,
                    strokes = strokes,
                    shapes = shapes,
                    images = images,
                    textNotes = textNotes,
                    paperStyle = defaultPaperStyle.name
                )
            )
        }
    }

    /**
     * Get the active page safely.
     */
    fun getCurrentPage(defaultPaperStyle: PaperStyle = PaperStyle.RULED): NoteCanvasPage {
        val list = getNormalizedPages(defaultPaperStyle)
        val validIdx = currentPageIndex.coerceIn(0, (list.size - 1).coerceAtLeast(0))
        return list.getOrElse(validIdx) { list.first() }
    }
}

/**
 * Utility functions for precise 32-bit ARGB color serialization across models & Jetpack Compose
 */
fun colorToHex(color: androidx.compose.ui.graphics.Color): Long {
    val a = (color.alpha * 255.0f + 0.5f).toInt().coerceIn(0, 255)
    val r = (color.red * 255.0f + 0.5f).toInt().coerceIn(0, 255)
    val g = (color.green * 255.0f + 0.5f).toInt().coerceIn(0, 255)
    val b = (color.blue * 255.0f + 0.5f).toInt().coerceIn(0, 255)
    return (((a.toLong() and 0xFFL) shl 24) or
            ((r.toLong() and 0xFFL) shl 16) or
            ((g.toLong() and 0xFFL) shl 8) or
            (b.toLong() and 0xFFL)) and 0xFFFFFFFFL
}

fun hexToColor(hex: Long): androidx.compose.ui.graphics.Color {
    val a = ((hex shr 24) and 0xFFL).toInt()
    val r = ((hex shr 16) and 0xFFL).toInt()
    val g = ((hex shr 8) and 0xFFL).toInt()
    val b = (hex and 0xFFL).toInt()
    return androidx.compose.ui.graphics.Color(red = r, green = g, blue = b, alpha = a)
}
