package com.rider.docscanpro.scanner.geometry

import org.junit.Assert.*
import org.junit.Test

class PerspectiveTransformerTest {
    @Test fun rectangularWarpPreservesCorners() {
        val pixels=IntArray(100){0xFF000000.toInt() or (it shl 16) or (it shl 8) or it}
        val q=Quad(Point2D(0f,0f),Point2D(9f,0f),Point2D(9f,9f),Point2D(0f,9f))
        val out=PerspectiveTransformer().transform(pixels,10,10,q,10,10)
        assertEquals(pixels.first(),out.first()); assertEquals(pixels.last(),out.last())
    }
}
