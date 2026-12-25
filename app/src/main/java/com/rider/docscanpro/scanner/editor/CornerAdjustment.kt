package com.rider.docscanpro.scanner.editor

import com.rider.docscanpro.scanner.geometry.Point2D
import com.rider.docscanpro.scanner.geometry.Quad

class CornerAdjustment(private val imageWidth: Int, private val imageHeight: Int, initial: Quad) {
    var quad: Quad = initial
        private set
    fun moveCorner(index: Int, point: Point2D): Quad {
        require(index in 0..3)
        val p=point.copy(x=point.x.coerceIn(0f,(imageWidth-1).toFloat()), y=point.y.coerceIn(0f,(imageHeight-1).toFloat()))
        val list=quad.points().toMutableList(); list[index]=p
        val candidate=Quad(list[0],list[1],list[2],list[3])
        require(candidate.isConvex()) { "Corner move would create a crossed or flat quadrilateral" }
        quad=candidate
        return quad
    }
}
