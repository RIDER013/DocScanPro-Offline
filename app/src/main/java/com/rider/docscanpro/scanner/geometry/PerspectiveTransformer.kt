package com.rider.docscanpro.scanner.geometry

import kotlin.math.roundToInt

class PerspectiveTransformer {
    fun transform(source: IntArray, sourceWidth: Int, sourceHeight: Int, quad: Quad, outputWidth: Int, outputHeight: Int): IntArray {
        require(source.size == sourceWidth * sourceHeight)
        require(sourceWidth > 1 && sourceHeight > 1 && outputWidth > 1 && outputHeight > 1)
        require(quad.isConvex() && quad.isInside(sourceWidth, sourceHeight))
        val src = quad.points()
        val dst = listOf(Point2D(0f,0f), Point2D((outputWidth-1).toFloat(),0f),
            Point2D((outputWidth-1).toFloat(),(outputHeight-1).toFloat()), Point2D(0f,(outputHeight-1).toFloat()))
        val h = solveHomography(dst, src)
        return IntArray(outputWidth * outputHeight) { index ->
            val x = (index % outputWidth).toFloat()
            val y = (index / outputWidth).toFloat()
            val d = h[6] * x + h[7] * y + 1f
            val sx = (h[0] * x + h[1] * y + h[2]) / d
            val sy = (h[3] * x + h[4] * y + h[5]) / d
            sampleBilinear(source, sourceWidth, sourceHeight, sx, sy)
        }
    }

    private fun sampleBilinear(p: IntArray, w: Int, h: Int, x: Float, y: Float): Int {
        val fx=x.coerceIn(0f,(w-1).toFloat()); val fy=y.coerceIn(0f,(h-1).toFloat())
        val x0=fx.toInt(); val y0=fy.toInt(); val x1=(x0+1).coerceAtMost(w-1); val y1=(y0+1).coerceAtMost(h-1)
        val ax=fx-x0; val ay=fy-y0
        fun channel(shift:Int): Int {
            val a=(p[y0*w+x0] ushr shift) and 255; val b=(p[y0*w+x1] ushr shift) and 255
            val c=(p[y1*w+x0] ushr shift) and 255; val d=(p[y1*w+x1] ushr shift) and 255
            return ((a*(1-ax)+b*ax)*(1-ay)+(c*(1-ax)+d*ax)*ay).roundToInt().coerceIn(0,255)
        }
        return (channel(24) shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }

    private fun solveHomography(from: List<Point2D>, to: List<Point2D>): FloatArray {
        val a=Array(8){DoubleArray(9)}
        for(i in 0..3) {
            val x=from[i].x.toDouble(); val y=from[i].y.toDouble()
            val u=to[i].x.toDouble(); val v=to[i].y.toDouble()
            val r=i*2
            a[r][0]=x; a[r][1]=y; a[r][2]=1.0; a[r][6]=-u*x; a[r][7]=-u*y; a[r][8]=u
            a[r+1][3]=x; a[r+1][4]=y; a[r+1][5]=1.0; a[r+1][6]=-v*x; a[r+1][7]=-v*y; a[r+1][8]=v
        }
        for(col in 0 until 8) {
            var pivot=col
            for(row in col+1 until 8) if(kotlin.math.abs(a[row][col])>kotlin.math.abs(a[pivot][col])) pivot=row
            require(kotlin.math.abs(a[pivot][col])>1e-10) { "Degenerate quadrilateral" }
            val tmp=a[col]; a[col]=a[pivot]; a[pivot]=tmp
            val div=a[col][col]; for(j in col..8) a[col][j]/=div
            for(row in 0 until 8) if(row!=col) { val f=a[row][col]; for(j in col..8) a[row][j]-=f*a[col][j] }
        }
        return FloatArray(8){a[it][8].toFloat()}
    }
}
