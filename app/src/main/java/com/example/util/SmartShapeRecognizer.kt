package com.example.util

import com.example.data.model.DrawingPoint
import com.example.data.model.ShapeType
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sqrt

data class SmartShapeResult(
    val shapeType: ShapeType,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val confidence: Float,
    val shapeName: String
)

object SmartShapeRecognizer {

    /**
     * Analyzes a list of stroke points drawn by the user and detects whether it forms
     * a geometric shape like a Circle, Ellipse, Rectangle, Square, Triangle, or Straight Line.
     * Snaps rough freehand strokes into perfect geometric bounds.
     */
    fun recognize(points: List<DrawingPoint>): SmartShapeResult? {
        if (points.size < 6) return null

        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var sumX = 0.0
        var sumY = 0.0

        for (p in points) {
            if (p.x < minX) minX = p.x
            if (p.x > maxX) maxX = p.x
            if (p.y < minY) minY = p.y
            if (p.y > maxY) maxY = p.y
            sumX += p.x
            sumY += p.y
        }

        val width = maxX - minX
        val height = maxY - minY
        val diagonal = hypot(width, height)
        if (diagonal < 24f) return null // Too small to classify reliably

        val n = points.size
        val start = points.first()
        val end = points.last()
        val endToEndDist = hypot(end.x - start.x, end.y - start.y)
        val isClosed = endToEndDist <= diagonal * 0.40f || endToEndDist <= 50f

        val centerX = (sumX / n).toFloat()
        val centerY = (sumY / n).toFloat()
        val aspectRatio = if (height > 0f) width / height else 1f

        // 1. Check for Straight Line (open path, points closely follow linear chord)
        if (!isClosed && endToEndDist >= diagonal * 0.65f) {
            val lineLen = endToEndDist
            var maxDev = 0f
            for (p in points) {
                // Perpendicular distance from p to line (start -> end)
                val num = abs((end.y - start.y) * p.x - (end.x - start.x) * p.y + end.x * start.y - end.y * start.x)
                val dist = num / lineLen
                if (dist > maxDev) maxDev = dist
            }
            if (maxDev <= lineLen * 0.16f || maxDev <= 24f) {
                var pStartX = start.x
                var pStartY = start.y
                var pEndX = end.x
                var pEndY = end.y
                val angleDeg = Math.toDegrees(atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble()))
                val absAngle = abs(angleDeg)
                // Snap to straight horizontal or vertical if close (within ~10 degrees)
                if (absAngle < 10.0 || absAngle > 170.0) {
                    val avgY = (start.y + end.y) / 2f
                    pStartY = avgY
                    pEndY = avgY
                } else if (abs(absAngle - 90.0) < 10.0) {
                    val avgX = (start.x + end.x) / 2f
                    pStartX = avgX
                    pEndX = avgX
                }
                return SmartShapeResult(
                    shapeType = ShapeType.LINE,
                    startX = pStartX,
                    startY = pStartY,
                    endX = pEndX,
                    endY = pEndY,
                    confidence = 0.95f,
                    shapeName = "Line"
                )
            }
        }

        // Closed shape detection
        if (isClosed) {
            // 2. Check for Circle / Ellipse
            var sumRadius = 0.0
            for (p in points) {
                sumRadius += hypot(p.x - centerX, p.y - centerY)
            }
            val avgRadius = (sumRadius / n).toFloat()

            var variance = 0.0
            for (p in points) {
                val r = hypot(p.x - centerX, p.y - centerY)
                variance += (r - avgRadius) * (r - avgRadius)
            }
            val stdDev = sqrt(variance / n).toFloat()
            val circularityRatio = stdDev / avgRadius.coerceAtLeast(1f)

            if (circularityRatio < 0.28f) {
                // Circle vs Ellipse
                if (aspectRatio in 0.75f..1.32f) {
                    val r = avgRadius
                    return SmartShapeResult(
                        shapeType = ShapeType.CIRCLE,
                        startX = centerX - r,
                        startY = centerY - r,
                        endX = centerX + r,
                        endY = centerY + r,
                        confidence = 1f - circularityRatio,
                        shapeName = "Circle"
                    )
                } else {
                    return SmartShapeResult(
                        shapeType = ShapeType.ELLIPSE,
                        startX = minX,
                        startY = minY,
                        endX = maxX,
                        endY = maxY,
                        confidence = 1f - circularityRatio,
                        shapeName = "Ellipse"
                    )
                }
            }

            // 3. Check for Rectangle / Square
            var edgeDistSum = 0f
            for (p in points) {
                val distLeft = abs(p.x - minX)
                val distRight = abs(p.x - maxX)
                val distTop = abs(p.y - minY)
                val distBottom = abs(p.y - maxY)
                val minEdgeDist = minOf(distLeft, distRight, distTop, distBottom)
                edgeDistSum += minEdgeDist
            }
            val avgEdgeDist = edgeDistSum / n
            val normEdgeError = avgEdgeDist / ((width + height) / 2f).coerceAtLeast(1f)

            if (normEdgeError < 0.18f) {
                var countLeft = 0
                var countRight = 0
                var countTop = 0
                var countBottom = 0
                for (p in points) {
                    if (abs(p.x - minX) < width * 0.28f) countLeft++
                    if (abs(p.x - maxX) < width * 0.28f) countRight++
                    if (abs(p.y - minY) < height * 0.28f) countTop++
                    if (abs(p.y - maxY) < height * 0.28f) countBottom++
                }
                val minThreshold = (n * 0.08).toInt().coerceAtLeast(2)
                if (countLeft >= minThreshold && countRight >= minThreshold && countTop >= minThreshold && countBottom >= minThreshold) {
                    val isSquare = aspectRatio in 0.80f..1.25f
                    return SmartShapeResult(
                        shapeType = if (isSquare) ShapeType.SQUARE else ShapeType.RECTANGLE,
                        startX = minX,
                        startY = minY,
                        endX = maxX,
                        endY = maxY,
                        confidence = 1f - normEdgeError,
                        shapeName = if (isSquare) "Square" else "Rectangle"
                    )
                }
            }

            // 4. Check for Triangle
            val corners = findPolygonVertices(points, tolerance = diagonal * 0.09f)
            if (corners.size in 3..4) {
                return SmartShapeResult(
                    shapeType = ShapeType.TRIANGLE,
                    startX = minX,
                    startY = minY,
                    endX = maxX,
                    endY = maxY,
                    confidence = 0.85f,
                    shapeName = "Triangle"
                )
            }
        }

        return null
    }

    private fun findPolygonVertices(points: List<DrawingPoint>, tolerance: Float): List<DrawingPoint> {
        if (points.size < 3) return points
        return rdp(points, 0, points.size - 1, tolerance)
    }

    private fun rdp(points: List<DrawingPoint>, startIndex: Int, endIndex: Int, epsilon: Float): List<DrawingPoint> {
        var dmax = 0f
        var index = 0
        val p1 = points[startIndex]
        val p2 = points[endIndex]
        val lineLen = hypot(p2.x - p1.x, p2.y - p1.y).coerceAtLeast(0.001f)

        for (i in startIndex + 1 until endIndex) {
            val p = points[i]
            val dist = abs((p2.y - p1.y) * p.x - (p2.x - p1.x) * p.y + p2.x * p1.y - p2.y * p1.x) / lineLen
            if (dist > dmax) {
                index = i
                dmax = dist
            }
        }

        return if (dmax > epsilon) {
            val recResults1 = rdp(points, startIndex, index, epsilon)
            val recResults2 = rdp(points, index, endIndex, epsilon)
            recResults1.dropLast(1) + recResults2
        } else {
            listOf(p1, p2)
        }
    }
}
