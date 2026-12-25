package com.rider.docscanpro.scanner.idcard

import com.rider.docscanpro.scanner.capture.IdCardSide
import com.rider.docscanpro.scanner.capture.ScanPage

data class IdCardPair(val front: ScanPage?, val back: ScanPage?) {
    val isComplete: Boolean get() = front != null && back != null
    fun nextSide(): IdCardSide = if (front == null) IdCardSide.FRONT else IdCardSide.BACK
}

class IdCardWorkflow {
    private var front: ScanPage? = null
    private var back: ScanPage? = null
    fun add(page: ScanPage, side: IdCardSide) {
        when(side) {
            IdCardSide.FRONT -> front=page.copy(isIdCardSide=side)
            IdCardSide.BACK -> back=page.copy(isIdCardSide=side)
        }
    }
    fun snapshot() = IdCardPair(front, back)
    fun reset() { front=null; back=null }
}
