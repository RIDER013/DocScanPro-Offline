package com.rider.docscanpro.ocr

/**
 * Normalizes OCR output for display and translation without changing the recognized words.
 */
object OcrTextFormatter {
    fun normalize(raw: String): String = raw
        .replace('\u0000', ' ')
        .lineSequence()
        .map { it.replace(Regex("[\\t ]+"), " ").trim() }
        .filter { it.isNotEmpty() }
        .joinToString("\n")
}
