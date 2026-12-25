package com.rider.docscanpro.scanner.detection

import com.rider.docscanpro.scanner.geometry.Point2D
import com.rider.docscanpro.scanner.geometry.Quad
import kotlin.math.abs
import kotlin.math.max

data class DetectionResult(val quad: Quad?, val confidence: Float, val edgePixels: Int)

class DocumentBoundaryDetector {
    fun detect(gray: IntArray, width: Int, height: Int, threshold: Int = 42): DetectionResult {
        require(width > 2 && height > 2 && gray.size == width * height)
        val points = ArrayList<Point2D>()
        for (y in 1 until height - 1 step 2) for (x in 1 until width - 1 step 2) {
            val gx = abs(gray[y * width + x + 1] - gray[y * width + x - 1])
            val gy = abs(gray[(y + 1) * width + x] - gray[(y - 1) * width + x])
            if (gx + gy >= threshold) points += Point2D(x.toFloat(), y.toFloat())
        }
        if (points.size < 20) return DetectionResult(null, 0f, points.size)
        val tl = points.minBy { it.x + it.y }
        val br = points.maxBy { it.x + it.y }
        val tr = points.maxBy { it.x - it.y }
        val bl = points.minBy { it.x - it.y }
        val quad = Quad(tl, tr, br, bl)
        val areaRatio = quad.area() / (width.toFloat() * height)
        if (!quad.isConvex() || !quad.isInside(width, height) || areaRatio !in 0.08f..0.98f)
            return DetectionResult(null, 0f, points.size)
        val density = (points.size.toFloat() / max(1, width * height / 4)).coerceIn(0f, 1f)
        val confidence = (0.35f + areaRatio * 0.35f + density * 0.3f).coerceIn(0f, 0.99f)
        return DetectionResult(quad, confidence, points.size)
    }
}
