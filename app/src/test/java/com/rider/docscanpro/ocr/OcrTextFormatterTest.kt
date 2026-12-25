package com.rider.docscanpro.ocr

import org.junit.Assert.assertEquals
import org.junit.Test

class OcrTextFormatterTest {
    @Test fun trimsRepeatedSpacesAndBlankLines() {
        assertEquals("Invoice No. 24\nTotal ₹500", OcrTextFormatter.normalize("  Invoice   No. 24  \n \n Total   ₹500  "))
    }

    @Test fun removesNullCharactersWithoutDroppingText() {
        assertEquals("A B", OcrTextFormatter.normalize("A\u0000B"))
    }

    @Test fun emptyInputRemainsEmpty() {
        assertEquals("", OcrTextFormatter.normalize("  \n  "))
    }
}
