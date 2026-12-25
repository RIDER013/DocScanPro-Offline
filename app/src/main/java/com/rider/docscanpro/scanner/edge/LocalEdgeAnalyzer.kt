package com.rider.docscanpro.scanner.edge

import androidx.camera.core.ImageProxy
import kotlin.math.abs

/**
 * Lightweight on-device luma-gradient analyser.
 * It performs no network calls and does not persist camera frames.
 * Phase 1 provides a local edge-strength signal; document-boundary polygon
 * detection and perspective correction are subsequent scanner milestones.
 */
class LocalEdgeAnalyzer {
    fun estimateEdgeStrength(image: ImageProxy): Float {
        val plane = image.planes.firstOrNull() ?: return 0f
        val buffer = plane.buffer
        val width = image.width
        val height = image.height
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride
        if (width < 3 || height < 3) return 0f

        fun luma(x: Int, y: Int): Int {
            val index = y * rowStride + x * pixelStride
            return buffer.get(index).toInt() and 0xFF
        }

        var total = 0L
        var samples = 0
        val stepX = (width / 80).coerceAtLeast(2)
        val stepY = (height / 80).coerceAtLeast(2)

        for (y in 1 until height - 1 step stepY) {
            for (x in 1 until width - 1 step stepX) {
                val gx = abs(
                    -luma(x - 1, y - 1) + luma(x + 1, y - 1) -
                    2 * luma(x - 1, y) + 2 * luma(x + 1, y) -
                    luma(x - 1, y + 1) + luma(x + 1, y + 1)
                )
                val gy = abs(
                    -luma(x - 1, y - 1) - 2 * luma(x, y - 1) - luma(x + 1, y - 1) +
                    luma(x - 1, y + 1) + 2 * luma(x, y + 1) + luma(x + 1, y + 1)
                )
                total += (gx + gy).toLong()
                samples++
            }
        }
        return if (samples == 0) 0f else total.toFloat() / (samples * 8f)
    }
}
