package com.rider.docscanpro.scanner.detection

import org.junit.Assert.*
import org.junit.Test

class DocumentBoundaryDetectorTest {
    @Test fun blankImageHasNoDocument() {
        val result=DocumentBoundaryDetector().detect(IntArray(100*100){128},100,100)
        assertNull(result.quad)
    }
}
