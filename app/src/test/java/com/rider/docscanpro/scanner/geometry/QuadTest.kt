package com.rider.docscanpro.scanner.geometry

import org.junit.Assert.*
import org.junit.Test

class QuadTest {
    @Test fun rectangleIsConvexAndHasExpectedArea() {
        val q=Quad(Point2D(0f,0f),Point2D(10f,0f),Point2D(10f,20f),Point2D(0f,20f))
        assertTrue(q.isConvex()); assertEquals(200f,q.area(),0.01f)
    }
    @Test fun bowTieIsNotConvex() {
        val q=Quad(Point2D(0f,0f),Point2D(10f,10f),Point2D(10f,0f),Point2D(0f,10f))
        assertFalse(q.isConvex())
    }
}
