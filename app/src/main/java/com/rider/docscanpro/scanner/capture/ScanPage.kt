package com.rider.docscanpro.scanner.capture

import android.graphics.Bitmap
import com.rider.docscanpro.scanner.filters.DocumentFilter

data class ScanPage(
    val id: Long,
    val original: Bitmap,
    val filter: DocumentFilter = DocumentFilter.ORIGINAL,
    val isIdCardSide: IdCardSide? = null
)

enum class IdCardSide { FRONT, BACK }
