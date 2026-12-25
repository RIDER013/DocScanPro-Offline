package com.rider.docscanpro.scanner.capture

import android.graphics.Bitmap
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.junit.Test

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MultiPageScanSessionTest {
    private fun page(id:Long)=ScanPage(id,Bitmap.createBitmap(2,2,Bitmap.Config.ARGB_8888))
    @Test fun addMoveAndRemovePages() {
        val s=MultiPageScanSession(); s.add(page(1)); s.add(page(2)); s.move(0,1)
        assertEquals(listOf(2L,1L),s.pages.map{it.id})
        assertTrue(s.remove(2)); assertEquals(1,s.pages.size)
    }
}
