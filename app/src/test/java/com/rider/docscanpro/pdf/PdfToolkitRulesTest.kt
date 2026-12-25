package com.rider.docscanpro.pdf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PdfToolkitRulesTest {
    @Test fun acceptsCompletePageReordering() {
        assertEquals(listOf(2, 0, 1), PdfToolkitRules.normalizedOrder(3, listOf(2, 0, 1)))
    }

    @Test fun rejectsDuplicatePageIndices() {
        assertThrows(IllegalArgumentException::class.java) {
            PdfToolkitRules.normalizedOrder(3, listOf(0, 0, 2))
        }
    }

    @Test fun rejectsOutOfRangePageIndices() {
        assertThrows(IllegalArgumentException::class.java) {
            PdfToolkitRules.normalizedOrder(2, listOf(0, 2))
        }
    }

    @Test fun removingPageKeepsRemainingPagesInOriginalOrder() {
        assertEquals(listOf(0, 2), PdfToolkitRules.pagesExcept(3, 1))
    }

    @Test fun preventsRemovingOnlyPage() {
        assertThrows(IllegalArgumentException::class.java) {
            PdfToolkitRules.pagesExcept(1, 0)
        }
    }

    @Test fun compressionQualityIsClampedToSafeRange() {
        assertEquals(35, PdfToolkitRules.compressionQuality(5))
        assertEquals(82, PdfToolkitRules.compressionQuality(82))
        assertEquals(95, PdfToolkitRules.compressionQuality(100))
    }

    @Test fun scaledDimensionsNeverUpscale() {
        assertEquals(1200, PdfToolkitRules.scaledDimension(1200, 1800))
        assertEquals(900, PdfToolkitRules.scaledDimension(2400, 900))
    }
}
