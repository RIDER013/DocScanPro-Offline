package com.rider.smartphoneaudit.core.domain

import com.rider.smartphoneaudit.core.data.AuditTestRecordEntity

enum class TestStatus { MEASURED, GUIDED, INCONCLUSIVE, UNAVAILABLE, NOT_TESTED }
enum class IssueSeverity { INFORMATIONAL, ATTENTION, CRITICAL }

data class ReliabilityAssessment(val accepted: Boolean, val explanation: String)

object CapabilityDetectionEngine {
    fun classify(present: Boolean): TestStatus =
        if (present) TestStatus.MEASURED else TestStatus.UNAVAILABLE
}

object TestReliabilityEngine {
    fun assess(status: TestStatus, evidenceSource: String, confidence: Float): ReliabilityAssessment {
        if (status == TestStatus.NOT_TESTED || status == TestStatus.UNAVAILABLE) {
            return ReliabilityAssessment(false, "No completed measurement is available.")
        }
        if (status == TestStatus.INCONCLUSIVE) {
            return ReliabilityAssessment(false, "The available evidence is inconclusive.")
        }
        if (evidenceSource.isBlank() || confidence !in 0f..1f) {
            return ReliabilityAssessment(false, "Evidence metadata is incomplete.")
        }
        return ReliabilityAssessment(true, "Evidence metadata is present; this is not a device certification.")
    }
}

object ResultClassificationEngine {
    fun severity(status: TestStatus): IssueSeverity = when (status) {
        TestStatus.MEASURED -> IssueSeverity.INFORMATIONAL
        TestStatus.GUIDED -> IssueSeverity.INFORMATIONAL
        TestStatus.INCONCLUSIVE, TestStatus.NOT_TESTED -> IssueSeverity.ATTENTION
        TestStatus.UNAVAILABLE -> IssueSeverity.INFORMATIONAL
    }
}

data class ComparisonItem(
    val testId: String,
    val beforeStatus: String?,
    val afterStatus: String?,
    val beforeValue: Double?,
    val afterValue: Double?,
    val summary: String
)

object InspectionComparisonEngine {
    fun compare(before: List<AuditTestRecordEntity>, after: List<AuditTestRecordEntity>): List<ComparisonItem> {
        val oldById = before.associateBy { it.testId }
        val newById = after.associateBy { it.testId }
        return (oldById.keys + newById.keys).sorted().map { key ->
            val old = oldById[key]
            val new = newById[key]
            val summary = when {
                old == null -> "Newly recorded after the earlier inspection."
                new == null -> "Not retested in the later inspection."
                old.status != new.status -> "Recorded status changed from ${old.status} to ${new.status}."
                old.measuredValue != null && new.measuredValue != null && old.unit == new.unit ->
                    "Recorded value changed from ${old.measuredValue} to ${new.measuredValue} ${new.unit.orEmpty()}."
                else -> "No comparable change is recorded."
            }
            ComparisonItem(key, old?.status, new?.status, old?.measuredValue, new?.measuredValue, summary)
        }
    }
}

object OfflineIntelligenceEngine {
    fun explain(record: AuditTestRecordEntity): String = when (record.status) {
        "MEASURED" -> "Android reported this value: ${record.measuredValue ?: "not supplied"} ${record.unit.orEmpty()}. ${record.limitation}"
        "GUIDED" -> "This result depends on the user's observation. ${record.details}"
        "INCONCLUSIVE" -> "The check could not reach a reliable conclusion. ${record.limitation}"
        "UNAVAILABLE" -> "This check is not available on this device or through the current Android API."
        else -> "This check has not been completed."
    }
}

object ReportIntegrityEngine {
    fun disclaimer() = "This report records checks performed at a specific time. It is not a manufacturer certificate or a guarantee of future device condition."
}
