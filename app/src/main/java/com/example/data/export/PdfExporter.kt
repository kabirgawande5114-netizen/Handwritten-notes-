package com.example.data.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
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
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Standard Android Print Document Adapter that converts the handwritten canvas pages
 * into standard printable/exportable documents via Android PrintManager.
 */
class CanvasPrintDocumentAdapter(
    private val context: Context,
    private val documentName: String,
    private val canvasData: NoteCanvasData,
    private val paperStyle: PaperStyle
) : PrintDocumentAdapter() {

    private var printedPdfDocument: PrintedPdfDocument? = null
    private var totalPages: Int = 1

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }

        printedPdfDocument?.close()
        printedPdfDocument = PrintedPdfDocument(context, newAttributes)

        val pages = canvasData.getNormalizedPages(paperStyle)
        totalPages = max(1, pages.size)

        val info = PrintDocumentInfo.Builder("${documentName.ifBlank { "Handwritten_Note" }}.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(totalPages)
            .build()

        val changed = oldAttributes != newAttributes
        callback.onLayoutFinished(info, changed)
    }

    override fun onWrite(
        pageRanges: Array<out PageRange>,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        val pdfDoc = printedPdfDocument ?: run {
            callback.onWriteFailed("PrintedPdfDocument is null")
            return
        }

        try {
            val pages = canvasData.getNormalizedPages(paperStyle)
            val writtenPages = mutableListOf<PageRange>()

            for (pageIndex in 0 until totalPages) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }

                if (isPageInRange(pageIndex, pageRanges)) {
                    val page = pdfDoc.startPage(pageIndex)
                    val canvas = page.canvas
                    val pageData = pages.getOrElse(pageIndex) { pages.first() }

                    val canvasWidth = canvas.width.toFloat()
                    val canvasHeight = canvas.height.toFloat()

                    val curStyle = try {
                        PaperStyle.valueOf(pageData.paperStyle)
                    } catch (_: Exception) {
                        paperStyle
                    }

                    // Render elements with realistic physics
                    PdfDrawingRenderer.renderPageContent(
                        context = context,
                        canvas = canvas,
                        pageData = pageData,
                        paperStyle = curStyle,
                        pageIndex = pageIndex,
                        totalPages = totalPages,
                        width = canvasWidth,
                        height = canvasHeight
                    )

                    pdfDoc.finishPage(page)
                    writtenPages.add(PageRange(pageIndex, pageIndex))
                }
            }

            FileOutputStream(destination.fileDescriptor).use { outputStream ->
                pdfDoc.writeTo(outputStream)
            }

            callback.onWriteFinished(writtenPages.toTypedArray())
        } catch (e: Exception) {
            callback.onWriteFailed(e.message)
        }
    }

    override fun onFinish() {
        super.onFinish()
        printedPdfDocument?.close()
        printedPdfDocument = null
    }

    private fun isPageInRange(pageIndex: Int, pageRanges: Array<out PageRange>): Boolean {
        for (range in pageRanges) {
            if (pageIndex >= range.start && pageIndex <= range.end) {
                return true
            }
        }
        return false
    }
}

/**
 * High-fidelity Vector & Physics-enabled PDF renderer shared across standard Android Printing and Direct PDF Export.
 */
object PdfDrawingRenderer {

    fun renderPageContent(
        context: Context,
        canvas: Canvas,
        pageData: NoteCanvasPage,
        paperStyle: PaperStyle,
        pageIndex: Int,
        totalPages: Int,
        width: Float,
        height: Float
    ) {
        // 1. Draw Paper Style Grid/Lines
        drawPaperBackground(canvas, paperStyle, width, height)

        // 2. Draw Inserted Images
        drawInsertedImages(context, canvas, pageData.images)

        // 3. Draw Vector Shapes
        drawShapes(canvas, pageData.shapes)

        // 4. Draw Strokes with Real Brush & Marker Physics
        drawStrokesWithPhysics(canvas, pageData.strokes)

        // 5. Draw Text Notes
        drawTextNotes(canvas, pageData.textNotes)

        // 6. Draw Page Number Footer
        if (totalPages > 1) {
            val footerPaint = Paint().apply {
                color = Color.DKGRAY
                textSize = 24f
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Page ${pageIndex + 1} of $totalPages", width / 2f, height - 36f, footerPaint)
        }
    }

    private fun drawPaperBackground(canvas: Canvas, paperStyle: PaperStyle, width: Float, height: Float) {
        val bgPaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        val linePaint = Paint().apply {
            color = Color.argb(45, 120, 144, 156)
            strokeWidth = 1.5f
            style = Paint.Style.STROKE
            isAntiAlias = true
        }

        when (paperStyle) {
            PaperStyle.RULED -> {
                val spacing = 48f
                var y = 90f
                while (y < height - 50f) {
                    canvas.drawLine(40f, y, width - 40f, y, linePaint)
                    y += spacing
                }
                val marginPaint = Paint().apply {
                    color = Color.argb(60, 239, 68, 68)
                    strokeWidth = 2f
                    style = Paint.Style.STROKE
                }
                canvas.drawLine(140f, 0f, 140f, height, marginPaint)
            }
            PaperStyle.GRID -> {
                val step = 40f
                var x = 0f
                while (x < width) {
                    canvas.drawLine(x, 0f, x, height, linePaint)
                    x += step
                }
                var y = 0f
                while (y < height) {
                    canvas.drawLine(0f, y, width, y, linePaint)
                    y += step
                }
            }
            PaperStyle.DOTS -> {
                val dotPaint = Paint().apply {
                    color = Color.argb(70, 100, 116, 139)
                    style = Paint.Style.FILL
                    isAntiAlias = true
                }
                val step = 40f
                var x = 30f
                while (x < width) {
                    var y = 30f
                    while (y < height) {
                        canvas.drawCircle(x, y, 2.2f, dotPaint)
                        y += step
                    }
                    x += step
                }
            }
            PaperStyle.CORNELL -> {
                canvas.drawLine(0f, 120f, width, 120f, linePaint)
                canvas.drawLine(width * 0.3f, 120f, width * 0.3f, height - 160f, linePaint)
                canvas.drawLine(0f, height - 160f, width, height - 160f, linePaint)
            }
            PaperStyle.PLAIN -> {}
        }
    }

    private fun drawInsertedImages(context: Context, canvas: Canvas, images: List<CanvasImage>) {
        for (img in images) {
            try {
                val uri = android.net.Uri.parse(img.uriString)
                val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()

                if (bitmap != null) {
                    canvas.save()
                    canvas.rotate(img.rotationDegrees, img.x + img.width / 2f, img.y + img.height / 2f)
                    val dstRect = RectF(img.x, img.y, img.x + img.width, img.y + img.height)
                    canvas.drawBitmap(bitmap, null, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
                    canvas.restore()
                }
            } catch (_: Exception) {}
        }
    }

    private fun drawShapes(canvas: Canvas, shapes: List<CanvasShape>) {
        for (shape in shapes) {
            val strokePaint = Paint().apply {
                color = shape.strokeColorHex.toInt()
                strokeWidth = shape.strokeWidth
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                isAntiAlias = true
            }

            val fillPaint = if (shape.isFilled && shape.fillColorHex != null) {
                Paint().apply {
                    color = shape.fillColorHex.toInt()
                    style = Paint.Style.FILL
                    isAntiAlias = true
                }
            } else null

            val left = min(shape.startX, shape.endX)
            val right = max(shape.startX, shape.endX)
            val top = min(shape.startY, shape.endY)
            val bottom = max(shape.startY, shape.endY)
            val rect = RectF(left, top, right, bottom)

            when (shape.shapeType) {
                ShapeType.RECTANGLE -> {
                    fillPaint?.let { canvas.drawRect(rect, it) }
                    canvas.drawRect(rect, strokePaint)
                }
                ShapeType.SQUARE -> {
                    val size = min(rect.width(), rect.height())
                    val sqRect = RectF(left, top, left + size, top + size)
                    fillPaint?.let { canvas.drawRoundRect(sqRect, 8f, 8f, it) }
                    canvas.drawRoundRect(sqRect, 8f, 8f, strokePaint)
                }
                ShapeType.CIRCLE -> {
                    val radius = min(rect.width(), rect.height()) / 2f
                    val cx = (left + right) / 2f
                    val cy = (top + bottom) / 2f
                    fillPaint?.let { canvas.drawCircle(cx, cy, radius, it) }
                    canvas.drawCircle(cx, cy, radius, strokePaint)
                }
                ShapeType.ELLIPSE -> {
                    fillPaint?.let { canvas.drawOval(rect, it) }
                    canvas.drawOval(rect, strokePaint)
                }
                ShapeType.LINE -> {
                    canvas.drawLine(shape.startX, shape.startY, shape.endX, shape.endY, strokePaint)
                }
                ShapeType.ARROW -> {
                    drawArrow(canvas, shape.startX, shape.startY, shape.endX, shape.endY, strokePaint, false)
                }
                ShapeType.DOUBLE_ARROW -> {
                    drawArrow(canvas, shape.startX, shape.startY, shape.endX, shape.endY, strokePaint, true)
                }
                ShapeType.TRIANGLE -> {
                    val path = Path().apply {
                        moveTo((left + right) / 2f, top)
                        lineTo(right, bottom)
                        lineTo(left, bottom)
                        close()
                    }
                    fillPaint?.let { canvas.drawPath(path, it) }
                    canvas.drawPath(path, strokePaint)
                }
                ShapeType.STAR -> {
                    val starPath = createStarPath((left + right) / 2f, (top + bottom) / 2f, min(rect.width(), rect.height()) / 2f)
                    fillPaint?.let { canvas.drawPath(starPath, it) }
                    canvas.drawPath(starPath, strokePaint)
                }
                ShapeType.POLYGON -> {
                    val polyPath = createPolygonPath((left + right) / 2f, (top + bottom) / 2f, min(rect.width(), rect.height()) / 2f, 6)
                    fillPaint?.let { canvas.drawPath(polyPath, it) }
                    canvas.drawPath(polyPath, strokePaint)
                }
            }
        }
    }

    private fun drawArrow(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, paint: Paint, doubleArrow: Boolean) {
        canvas.drawLine(x1, y1, x2, y2, paint)
        val angle = atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
        val arrowHeadLength = 24f
        val arrowAngle = Math.PI / 6

        val p1X = (x2 - arrowHeadLength * cos(angle - arrowAngle)).toFloat()
        val p1Y = (y2 - arrowHeadLength * sin(angle - arrowAngle)).toFloat()
        val p2X = (x2 - arrowHeadLength * cos(angle + arrowAngle)).toFloat()
        val p2Y = (y2 - arrowHeadLength * sin(angle + arrowAngle)).toFloat()

        canvas.drawLine(x2, y2, p1X, p1Y, paint)
        canvas.drawLine(x2, y2, p2X, p2Y, paint)

        if (doubleArrow) {
            val revAngle = angle + Math.PI
            val rp1X = (x1 - arrowHeadLength * cos(revAngle - arrowAngle)).toFloat()
            val rp1Y = (y1 - arrowHeadLength * sin(revAngle - arrowAngle)).toFloat()
            val rp2X = (x1 - arrowHeadLength * cos(revAngle + arrowAngle)).toFloat()
            val rp2Y = (y1 - arrowHeadLength * sin(revAngle + arrowAngle)).toFloat()

            canvas.drawLine(x1, y1, rp1X, rp1Y, paint)
            canvas.drawLine(x1, y1, rp2X, rp2Y, paint)
        }
    }

    private fun createStarPath(cx: Float, cy: Float, radius: Float, points: Int = 5): Path {
        val path = Path()
        val innerRadius = radius * 0.45f
        val angleStep = Math.PI / points
        for (i in 0 until points * 2) {
            val r = if (i % 2 == 0) radius else innerRadius
            val angle = i * angleStep - Math.PI / 2
            val x = (cx + r * cos(angle)).toFloat()
            val y = (cy + r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    private fun createPolygonPath(cx: Float, cy: Float, radius: Float, sides: Int): Path {
        val path = Path()
        val angleStep = 2 * Math.PI / sides
        for (i in 0 until sides) {
            val angle = i * angleStep - Math.PI / 2
            val x = (cx + radius * cos(angle)).toFloat()
            val y = (cy + radius * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    /**
     * Renders strokes with realistic physics:
     * - BRUSH: Speed & pressure tapering, soft layered feathered/watercolor gradient wash
     * - MARKER / CALLIGRAPHY: Real 45-degree angled chisel nib ribbon physics (thick on perpendicular, hairline on parallel)
     * - HIGHLIGHTER: Luminous semi-transparent flat-cap block overlay
     * - PEN: Smooth quadratic Bézier spine with balanced density
     */
    fun drawStrokesWithPhysics(canvas: Canvas, strokes: List<DrawingStroke>) {
        for (stroke in strokes) {
            if (stroke.points.isEmpty()) continue

            when (stroke.tool) {
                DrawingTool.BRUSH -> {
                    drawBrushStroke(canvas, stroke)
                }
                DrawingTool.CALLIGRAPHY -> {
                    drawChiselMarkerStroke(canvas, stroke)
                }
                DrawingTool.HIGHLIGHTER -> {
                    drawHighlighterStroke(canvas, stroke)
                }
                DrawingTool.PEN -> {
                    drawPenStroke(canvas, stroke)
                }
                DrawingTool.ERASER -> {}
            }
        }
    }

    private fun drawBrushStroke(canvas: Canvas, stroke: DrawingStroke) {
        val baseColor = stroke.colorHex.toInt()
        val baseAlpha = (255 * stroke.alpha).toInt()
        val points = stroke.points
        if (points.isEmpty()) return

        if (points.size == 1) {
            val p = points[0]
            val paint = Paint().apply {
                color = baseColor
                alpha = baseAlpha
                style = Paint.Style.FILL
                isAntiAlias = true
            }
            canvas.drawCircle(p.x, p.y, stroke.strokeWidth * 0.7f, paint)
            return
        }

        // Layer 1: Soft Watercolor Wash (Feathered Edge)
        val washPaint = Paint().apply {
            color = baseColor
            alpha = (baseAlpha * 0.32f).toInt()
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = stroke.strokeWidth * 1.6f
            isAntiAlias = true
        }
        val washPath = Path()
        washPath.moveTo(points[0].x, points[0].y)
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            val midX = (prev.x + curr.x) / 2f
            val midY = (prev.y + curr.y) / 2f
            washPath.quadTo(prev.x, prev.y, midX, midY)
        }
        washPath.lineTo(points.last().x, points.last().y)
        canvas.drawPath(washPath, washPaint)

        // Layer 2: Core Tapered Bristle Stroke (Interpolated segments with velocity physics)
        for (i in 1 until points.size) {
            val p0 = points[i - 1]
            val p1 = points[i]
            val dist = hypot(p1.x - p0.x, p1.y - p0.y)

            // Speed factor: faster = thinner taper (pressure & speed dynamic)
            val speedFactor = (1.2f - (dist / 60f).coerceIn(0f, 0.6f))
            // Stroke progress tapering (start & end taper)
            val progress = i.toFloat() / points.size.toFloat()
            val taperMultiplier = if (progress < 0.15f) {
                (progress / 0.15f).coerceIn(0.4f, 1f)
            } else if (progress > 0.85f) {
                ((1f - progress) / 0.15f).coerceIn(0.4f, 1f)
            } else 1f

            val segWidth = stroke.strokeWidth * speedFactor * taperMultiplier * p1.pressure.coerceIn(0.6f, 1.4f)
            val segPaint = Paint().apply {
                color = baseColor
                alpha = (baseAlpha * 0.85f).toInt()
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = segWidth
                isAntiAlias = true
            }
            canvas.drawLine(p0.x, p0.y, p1.x, p1.y, segPaint)
        }
    }

    private fun drawChiselMarkerStroke(canvas: Canvas, stroke: DrawingStroke) {
        val baseColor = stroke.colorHex.toInt()
        val points = stroke.points
        if (points.isEmpty()) return

        val chiselAngle = Math.PI / 4.0 // 45 degree fixed chisel tip
        val nibRadius = stroke.strokeWidth * 1.1f

        val markerPaint = Paint().apply {
            color = baseColor
            alpha = (235 * stroke.alpha).toInt()
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val chiselDx = (nibRadius * cos(chiselAngle)).toFloat()
        val chiselDy = (nibRadius * sin(chiselAngle)).toFloat()

        for (i in 0 until points.size) {
            val p = points[i]
            // Draw chisel flat nib dot
            val nibPath = Path().apply {
                moveTo(p.x - chiselDx, p.y - chiselDy)
                lineTo(p.x + chiselDx, p.y + chiselDy)
                lineTo(p.x + chiselDx + 1.5f, p.y + chiselDy + 1.5f)
                lineTo(p.x - chiselDx + 1.5f, p.y - chiselDy + 1.5f)
                close()
            }
            canvas.drawPath(nibPath, markerPaint)

            if (i > 0) {
                val prev = points[i - 1]
                // Build ribbon polygon between consecutive chisel angles
                val ribbon = Path().apply {
                    moveTo(prev.x - chiselDx, prev.y - chiselDy)
                    lineTo(prev.x + chiselDx, prev.y + chiselDy)
                    lineTo(p.x + chiselDx, p.y + chiselDy)
                    lineTo(p.x - chiselDx, p.y - chiselDy)
                    close()
                }
                canvas.drawPath(ribbon, markerPaint)
            }
        }
    }

    private fun drawHighlighterStroke(canvas: Canvas, stroke: DrawingStroke) {
        val baseColor = stroke.colorHex.toInt()
        val points = stroke.points
        if (points.isEmpty()) return

        val highlightPaint = Paint().apply {
            color = baseColor
            alpha = 95
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.SQUARE
            strokeJoin = Paint.Join.BEVEL
            strokeWidth = stroke.strokeWidth * 2.4f
            isAntiAlias = true
        }

        val path = Path()
        path.moveTo(points[0].x, points[0].y)
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            val midX = (prev.x + curr.x) / 2f
            val midY = (prev.y + curr.y) / 2f
            path.quadTo(prev.x, prev.y, midX, midY)
        }
        path.lineTo(points.last().x, points.last().y)
        canvas.drawPath(path, highlightPaint)
    }

    private fun drawPenStroke(canvas: Canvas, stroke: DrawingStroke) {
        val baseColor = stroke.colorHex.toInt()
        val points = stroke.points
        if (points.isEmpty()) return

        val paint = Paint().apply {
            color = baseColor
            alpha = (255 * stroke.alpha).toInt()
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = stroke.strokeWidth
            isAntiAlias = true
        }

        if (points.size == 1) {
            canvas.drawCircle(points[0].x, points[0].y, stroke.strokeWidth / 2f, paint.apply { style = Paint.Style.FILL })
        } else {
            val path = Path()
            path.moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                val midX = (prev.x + curr.x) / 2f
                val midY = (prev.y + curr.y) / 2f
                path.quadTo(prev.x, prev.y, midX, midY)
            }
            path.lineTo(points.last().x, points.last().y)
            canvas.drawPath(path, paint)
        }
    }

    private fun drawTextNotes(canvas: Canvas, textNotes: List<CanvasTextNote>) {
        for (textNote in textNotes) {
            val textPaint = Paint().apply {
                color = textNote.colorHex.toInt()
                textSize = textNote.fontSize * 1.5f
                isAntiAlias = true
            }
            val lines = textNote.text.split("\n")
            var curY = textNote.y
            for (line in lines) {
                canvas.drawText(line, textNote.x, curY, textPaint)
                curY += textPaint.textSize * 1.3f
            }
        }
    }
}

object PdfExporter {

    /**
     * Invokes standard Android system PrintManager dialog (standard Android Printing APIs).
     * This provides user options to Print directly or Save as PDF with page selection, paper size, etc.
     */
    fun printCanvasWithAndroidPrintApi(
        context: Context,
        noteTitle: String,
        canvasData: NoteCanvasData,
        paperStyle: PaperStyle
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: return

        val jobName = noteTitle.ifBlank { "Handwritten_Note" }
        val adapter = CanvasPrintDocumentAdapter(
            context = context,
            documentName = jobName,
            canvasData = canvasData,
            paperStyle = paperStyle
        )

        val printAttributes = PrintAttributes.Builder()
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .build()

        printManager.print(jobName, adapter, printAttributes)
    }

    /**
     * Exports multi-page vector PDF file directly to shareable file/storage with FileProvider compatibility.
     */
    suspend fun exportNoteToPdf(
        context: Context,
        noteTitle: String,
        canvasData: NoteCanvasData,
        paperStyle: PaperStyle,
        canvasWidth: Float = 1200f,
        canvasHeight: Float = 1700f
    ): Result<android.net.Uri> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val pdfDocument = PdfDocument()
        try {
            val pages = canvasData.getNormalizedPages(paperStyle)
            val totalPages = max(1, pages.size)

            pages.forEachIndexed { index, pageData ->
                val pageInfo = PdfDocument.PageInfo.Builder(canvasWidth.toInt(), canvasHeight.toInt(), index + 1).create()
                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas

                val currentPageStyle = try {
                    PaperStyle.valueOf(pageData.paperStyle)
                } catch (_: Exception) {
                    paperStyle
                }

                PdfDrawingRenderer.renderPageContent(
                    context = context,
                    canvas = canvas,
                    pageData = pageData,
                    paperStyle = currentPageStyle,
                    pageIndex = index,
                    totalPages = totalPages,
                    width = canvasWidth,
                    height = canvasHeight
                )

                pdfDocument.finishPage(page)
            }

            val sanitizedTitle = noteTitle.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "Handwritten_Note" }
            val fileName = "${sanitizedTitle}_${System.currentTimeMillis()}.pdf"

            // Save in cache/shared directory with FileProvider for clean cross-app sharing
            val sharedDir = java.io.File(context.cacheDir, "shared_pdfs")
            if (!sharedDir.exists()) sharedDir.mkdirs()
            val targetFile = java.io.File(sharedDir, fileName)

            FileOutputStream(targetFile).use { outputStream ->
                pdfDocument.writeTo(outputStream)
            }

            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetFile
            )

            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            pdfDocument.close()
        }
    }
}
