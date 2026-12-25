package com.rider.docscanpro.scanner.filters

import kotlin.math.abs

enum class DocumentFilter { ORIGINAL, GRAYSCALE, BLACK_AND_WHITE, ENHANCED, SHARPEN }

object DocumentFilters {
    fun apply(pixels: IntArray, width: Int, height: Int, filter: DocumentFilter): IntArray {
        require(width > 0 && height > 0 && pixels.size == width * height)
        if (filter == DocumentFilter.ORIGINAL) return pixels.copyOf()
        val gray = IntArray(pixels.size) { i ->
            val c=pixels[i]; (((c ushr 16 and 255)*299 + (c ushr 8 and 255)*587 + (c and 255)*114)/1000)
        }
        val values = when(filter) {
            DocumentFilter.GRAYSCALE -> gray
            DocumentFilter.BLACK_AND_WHITE -> {
                val threshold=gray.average().toInt().coerceIn(70,210)
                IntArray(gray.size){if(gray[it]>=threshold) 255 else 0}
            }
            DocumentFilter.ENHANCED -> IntArray(gray.size){((gray[it]-128)*1.35f+138).toInt().coerceIn(0,255)}
            DocumentFilter.SHARPEN -> IntArray(gray.size){i ->
                val x=i%width; val y=i/width
                if(x==0||y==0||x==width-1||y==height-1) gray[i] else
                    (gray[i]*5-gray[i-1]-gray[i+1]-gray[i-width]-gray[i+width]).coerceIn(0,255)
            }
            else -> gray
        }
        return IntArray(pixels.size){i -> val v=values[i]; (0xFF shl 24) or (v shl 16) or (v shl 8) or v}
    }
}
