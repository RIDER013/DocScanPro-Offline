package com.rider.docscanpro.scanner.geometry

import kotlin.math.abs

data class Point2D(val x: Float, val y: Float)

data class Quad(val topLeft: Point2D, val topRight: Point2D, val bottomRight: Point2D, val bottomLeft: Point2D) {
    fun points() = listOf(topLeft, topRight, bottomRight, bottomLeft)
    fun area(): Float {
        val p = points()
        var sum = 0f
        for (i in p.indices) {
            val n = p[(i + 1) % p.size]
            sum += p[i].x * n.y - n.x * p[i].y
        }
        return abs(sum) / 2f
    }
    fun isConvex(): Boolean {
        val p = points()
        val cross = p.indices.map { i ->
            val a = p[i]; val b = p[(i + 1) % 4]; val c = p[(i + 2) % 4]
            (b.x - a.x) * (c.y - b.y) - (b.y - a.y) * (c.x - b.x)
        }
        return cross.all { it > 0f } || cross.all { it < 0f }
    }
    fun isInside(width: Int, height: Int): Boolean =
        points().all { it.x >= 0f && it.y >= 0f && it.x < width && it.y < height }
}
