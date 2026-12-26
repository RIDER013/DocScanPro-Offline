package com.rider.smartphoneaudit.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AuditEnginesTest {
    @Test fun unavailableHardwareIsNotADeviceFailure() {
        assertEquals(TestStatus.UNAVAILABLE, CapabilityDetectionEngine.classify(false))
    }

    @Test fun notTestedEvidenceIsNotAccepted() {
        assertFalse(TestReliabilityEngine.assess(TestStatus.NOT_TESTED, "none", 0f).accepted)
    }

    @Test fun guidedResultIsNotCriticalByDefault() {
        assertEquals(IssueSeverity.INFORMATIONAL, ResultClassificationEngine.severity(TestStatus.GUIDED))
    }
}
