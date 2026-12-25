package com.rider.docscanpro.ocr

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions

/**
 * Uses bundled ML Kit recognizer models. No model download or network is needed for OCR.
 */
class OnDeviceOcrEngine : AutoCloseable {
    private val latin: TextRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val devanagari: TextRecognizer = TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())

    fun recognize(
        bitmap: Bitmap,
        script: OcrScript,
        onSuccess: (String) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val recognizer = if (script == OcrScript.LATIN) latin else devanagari
        recognizer.process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { result -> onSuccess(OcrTextFormatter.normalize(result.text)) }
            .addOnFailureListener { error -> onFailure(error) }
    }

    override fun close() {
        latin.close()
        devanagari.close()
    }
}
