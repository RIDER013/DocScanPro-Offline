package com.rider.smartphoneaudit

import android.app.Application
import com.rider.smartphoneaudit.core.data.AuditDatabase

class SmartphoneAuditApp : Application() {
    val database: AuditDatabase by lazy { AuditDatabase.getInstance(this) }
}
