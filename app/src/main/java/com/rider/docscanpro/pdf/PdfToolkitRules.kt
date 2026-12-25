package com.rider.docscanpro.pdf

/** Pure page-selection rules shared by the PDF UI and PDFBox engine. */
object PdfToolkitRules {
    fun normalizedOrder(pageCount: Int, requestedOrder: List<Int>): List<Int> {
        require(pageCount > 0) { "PDF must contain at least one page" }
        require(requestedOrder.size == pageCount) { "Page order must include every page exactly once" }
        require(requestedOrder.all { it in 0 until pageCount }) { "Page index is outside the document" }
        require(requestedOrder.toSet().size == pageCount) { "Page order contains duplicates" }
        return requestedOrder
    }

    fun pagesExcept(pageCount: Int, removedIndex: Int): List<Int> {
        require(pageCount > 0) { "PDF must contain at least one page" }
        require(removedIndex in 0 until pageCount) { "Page index is outside the document" }
        require(pageCount > 1) { "A PDF must retain at least one page" }
        return (0 until pageCount).filterNot { it == removedIndex }
    }

    fun compressionQuality(requested: Int): Int = requested.coerceIn(35, 95)

    fun scaledDimension(original: Int, maxDimension: Int): Int {
        require(original > 0 && maxDimension > 0)
        return minOf(original, maxDimension)
    }
}
