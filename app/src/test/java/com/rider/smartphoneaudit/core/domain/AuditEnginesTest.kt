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

    @Test fun selectedComparisonCanMarkKnownConditionImprovement() {
        val before = listOf(AuditTestRecordEntity(inspectionId = 1, testId = "screen", testName = "Screen", category = "DISPLAY", status = "ATTENTION"))
        val after = listOf(AuditTestRecordEntity(inspectionId = 2, testId = "screen", testName = "Screen", category = "DISPLAY", status = "PASS"))
        assertEquals(ComparisonOutcome.IMPROVED, InspectionComparisonEngine.compare(before, after).single().outcome)
    }

    @Test fun selectedComparisonCanMarkKnownConditionWorsening() {
        val before = listOf(AuditTestRecordEntity(inspectionId = 1, testId = "screen", testName = "Screen", category = "DISPLAY", status = "PASS"))
        val after = listOf(AuditTestRecordEntity(inspectionId = 2, testId = "screen", testName = "Screen", category = "DISPLAY", status = "CRITICAL"))
        assertEquals(ComparisonOutcome.WORSENED, InspectionComparisonEngine.compare(before, after).single().outcome)
    }

    @Test fun measuredValueChangeIsNotMislabelledAsImprovement() {
        val before = listOf(AuditTestRecordEntity(inspectionId = 1, testId = "battery.temp", testName = "Temperature", category = "BATTERY", status = "MEASURED", measuredValue = 30.0, unit = "C"))
        val after = listOf(AuditTestRecordEntity(inspectionId = 2, testId = "battery.temp", testName = "Temperature", category = "BATTERY", status = "MEASURED", measuredValue = 35.0, unit = "C"))
        assertEquals(ComparisonOutcome.MEASUREMENT_CHANGED, InspectionComparisonEngine.compare(before, after).single().outcome)
    }

    @Test fun unavailableSelectedCheckRemainsUnavailable() {
        val before = listOf(AuditTestRecordEntity(inspectionId = 1, testId = "gps", testName = "GPS", category = "CONNECTIVITY", status = "UNAVAILABLE"))
        val after = listOf(AuditTestRecordEntity(inspectionId = 2, testId = "gps", testName = "GPS", category = "CONNECTIVITY", status = "MEASURED"))
        assertEquals(ComparisonOutcome.UNAVAILABLE, InspectionComparisonEngine.compare(before, after).single().outcome)
    }

    @Test fun retestReminderUsesDueTimestampAndCompletionState() {
        assertTrue(RetestReminderEngine.isDue(100L, 100L))
        assertFalse(RetestReminderEngine.isDue(101L, 100L))
        assertTrue(RetestReminderEngine.isCompleted(200L))
        assertFalse(RetestReminderEngine.isCompleted(null))
    }

    @Test fun reportRedactionHidesDeviceIdentityAndNotes() {
        assertEquals("Device identity hidden", ReportRedactionPolicy.deviceLabel(false, "Acme", "Model X"))
        assertEquals("", ReportRedactionPolicy.notes(false, "private note"))
    }

    @Test fun reportOptionsPreserveExplicitlyIncludedIdentityAndNotes() {
        assertEquals("Acme Model X", ReportRedactionPolicy.deviceLabel(true, "Acme", "Model X"))
        assertEquals("technician note", ReportRedactionPolicy.notes(true, "technician note"))
    }

    @Test fun qrPayloadUsesLocalSchemeAndDoesNotPretendToBeHosted() {
        val payload = ReportIntegrityEngine.qrPayload("sample-ref")
        assertEquals("rider-audit://report/sample-ref", payload)
        assertFalse(payload.startsWith("https://"))
    }

    @Test fun explicitNotTestedLaterResultIsClassifiedAsNotRetested() {
        val before = listOf(AuditTestRecordEntity(inspectionId = 1, testId = "usb", testName = "USB", category = "CONNECTIVITY", status = "MEASURED"))
        val after = listOf(AuditTestRecordEntity(inspectionId = 2, testId = "usb", testName = "USB", category = "CONNECTIVITY", status = "NOT_TESTED"))
        assertEquals(ComparisonOutcome.NOT_RETESTED, InspectionComparisonEngine.compare(before, after).single().outcome)
    }

    @Test fun measurementDeltaIsReportedEvenWhenConditionCategoryIsSame() {
        val before = listOf(AuditTestRecordEntity(inspectionId = 1, testId = "temp", testName = "Temperature", category = "THERMAL", status = "PASS", measuredValue = 30.0, unit = "C"))
        val after = listOf(AuditTestRecordEntity(inspectionId = 2, testId = "temp", testName = "Temperature", category = "THERMAL", status = "PASS", measuredValue = 31.0, unit = "C"))
        assertEquals(ComparisonOutcome.MEASUREMENT_CHANGED, InspectionComparisonEngine.compare(before, after).single().outcome)
    }

    @Test fun smartIntelligenceFlagsCriticalRecordedCondition() {
        val record = AuditTestRecordEntity(inspectionId = 1, testId = "display", testName = "Display", category = "DISPLAY", status = "CRITICAL", confidence = 0.9f)
        val finding = SmartIntelligenceEngine.analyze(record)
        assertEquals(IssueSeverity.CRITICAL, finding.severity)
        assertEquals(SmartRecommendation.PROFESSIONAL_REVIEW, finding.recommendation)
    }

    @Test fun smartIntelligenceDoesNotCallUnavailableHardwareFailed() {
        val record = AuditTestRecordEntity(inspectionId = 1, testId = "nfc", testName = "NFC", category = "CONNECTIVITY", status = "UNAVAILABLE")
        val finding = SmartIntelligenceEngine.analyze(record)
        assertEquals(IssueSeverity.INFORMATIONAL, finding.severity)
        assertEquals(SmartRecommendation.CHECK_COMPATIBILITY, finding.recommendation)
        assertTrue(finding.explanation.contains("not a hardware failure"))
    }

    @Test fun smartIntelligenceKeepsNotTestedConfidenceAtZero() {
        val record = AuditTestRecordEntity(inspectionId = 1, testId = "camera", testName = "Camera", category = "CAMERA", status = "NOT_TESTED", confidence = 1f)
        val finding = SmartIntelligenceEngine.analyze(record)
        assertEquals(0f, finding.confidence)
        assertEquals(SmartRecommendation.COMPLETE_TEST, finding.recommendation)
    }

    @Test fun smartIntelligenceCapsGuidedConfidenceAndUsesUserConfirmation() {
        val record = AuditTestRecordEntity(inspectionId = 1, testId = "touch", testName = "Touch", category = "DISPLAY", status = "GUIDED", details = "User confirmed", confidence = 1f)
        val finding = SmartIntelligenceEngine.analyze(record)
        assertEquals(0.70f, finding.confidence)
        assertEquals(SmartRecommendation.CONFIRM_GUIDED, finding.recommendation)
    }

    @Test fun smartIntelligenceMarksMeasuredWithoutValueForAttention() {
        val record = AuditTestRecordEntity(inspectionId = 1, testId = "battery", testName = "Battery", category = "BATTERY", status = "MEASURED")
        assertEquals(IssueSeverity.ATTENTION, SmartIntelligenceEngine.analyze(record).severity)
    }

}
