package com.rider.docscanpro.scanner.idcard

import android.graphics.Bitmap
import com.rider.docscanpro.scanner.capture.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.junit.Test

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class IdCardWorkflowTest {
    @Test fun frontAndBackCompletePair() {
        val bitmap=Bitmap.createBitmap(2,2,Bitmap.Config.ARGB_8888)
        val workflow=IdCardWorkflow()
        workflow.add(ScanPage(1,bitmap),IdCardSide.FRONT)
        assertFalse(workflow.snapshot().isComplete)
        workflow.add(ScanPage(2,bitmap),IdCardSide.BACK)
        assertTrue(workflow.snapshot().isComplete)
    }
}
