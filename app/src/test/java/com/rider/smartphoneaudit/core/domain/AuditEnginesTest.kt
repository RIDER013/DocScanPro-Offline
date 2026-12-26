package com.rider.smartphoneaudit.core.domain

import com.rider.smartphoneaudit.core.data.AuditTestRecordEntity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
    @Test fun inconclusiveEvidenceIsNotAccepted() {
        assertFalse(TestReliabilityEngine.assess(TestStatus.INCONCLUSIVE, "sensor", 0.7f).accepted)
    }

    @Test fun missingEvidenceSourceIsRejected() {
        assertFalse(TestReliabilityEngine.assess(TestStatus.MEASURED, " ", 0.7f).accepted)
    }

    @Test fun outOfRangeConfidenceIsRejected() {
        assertFalse(TestReliabilityEngine.assess(TestStatus.MEASURED, "android", 1.1f).accepted)
    }

    @Test fun validEvidenceMetadataIsAcceptedWithoutCertifyingDevice() {
        val result = TestReliabilityEngine.assess(TestStatus.MEASURED, "BatteryManager", 0.8f)
        assertTrue(result.accepted)
        assertTrue(result.explanation.contains("not a device certification"))
    }

    @Test fun comparisonMarksNewAndNotRetestedChecks() {
        val before = listOf(AuditTestRecordEntity(inspectionId = 1, testId = "camera", testName = "Camera", category = "CAMERA", status = "GUIDED"))
        val after = listOf(AuditTestRecordEntity(inspectionId = 2, testId = "battery", testName = "Battery", category = "BATTERY", status = "MEASURED"))
        val result = InspectionComparisonEngine.compare(before, after).associateBy { it.testId }
        assertEquals("Not retested in the later inspection.", result.getValue("camera").summary)
        assertEquals("Newly recorded after the earlier inspection.", result.getValue("battery").summary)
    }

    @Test fun comparisonReportsStatusChangeWithoutCausalClaim() {
        val before = listOf(AuditTestRecordEntity(inspectionId = 1, testId = "display", testName = "Display", category = "DISPLAY", status = "INCONCLUSIVE"))
        val after = listOf(AuditTestRecordEntity(inspectionId = 2, testId = "display", testName = "Display", category = "DISPLAY", status = "GUIDED"))
        val result = InspectionComparisonEngine.compare(before, after).single()
        assertTrue(result.summary.contains("Recorded status changed"))
        assertFalse(result.summary.contains("repair caused"))
    }

}
