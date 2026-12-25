package com.rider.docscanpro.scanner.capture

import android.graphics.Bitmap
import com.rider.docscanpro.scanner.detection.DocumentBoundaryDetector
import com.rider.docscanpro.scanner.geometry.PerspectiveTransformer
import kotlin.math.hypot

data class CropResult(val bitmap: Bitmap, val detected: Boolean, val confidence: Float)

class BitmapDocumentProcessor(
    private val detector: DocumentBoundaryDetector = DocumentBoundaryDetector(),
    private val transformer: PerspectiveTransformer = PerspectiveTransformer()
) {
    fun autoCrop(bitmap: Bitmap): CropResult {
        val width=bitmap.width; val height=bitmap.height
        val pixels=IntArray(width*height)
        bitmap.getPixels(pixels,0,width,0,0,width,height)
        val gray=IntArray(pixels.size){i ->
            val c=pixels[i]
            (((c ushr 16 and 255)*299 + (c ushr 8 and 255)*587 + (c and 255)*114)/1000)
        }
        val found=detector.detect(gray,width,height)
        val quad=found.quad ?: return CropResult(bitmap.copy(Bitmap.Config.ARGB_8888,false),false,0f)
        val p=quad.points()
        val outW=hypot((p[1].x-p[0].x).toDouble(),(p[1].y-p[0].y).toDouble()).toInt().coerceIn(2,width)
        val outH=hypot((p[3].x-p[0].x).toDouble(),(p[3].y-p[0].y).toDouble()).toInt().coerceIn(2,height)
        return try {
            val corrected=transformer.transform(pixels,width,height,quad,outW,outH)
            val output=Bitmap.createBitmap(outW,outH,Bitmap.Config.ARGB_8888)
            output.setPixels(corrected,0,outW,0,0,outW,outH)
            CropResult(output,true,found.confidence)
        } catch (_: IllegalArgumentException) {
            CropResult(bitmap.copy(Bitmap.Config.ARGB_8888,false),false,0f)
        }
    }
}
