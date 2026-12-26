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
        TestStatus.MEASURED, TestStatus.GUIDED, TestStatus.UNAVAILABLE -> IssueSeverity.INFORMATIONAL
        TestStatus.INCONCLUSIVE, TestStatus.NOT_TESTED -> IssueSeverity.ATTENTION
    }
}

enum class SmartRecommendation {
    REVIEW_MEASUREMENT, CONFIRM_GUIDED, RETEST, CHECK_COMPATIBILITY, COMPLETE_TEST, PROFESSIONAL_REVIEW
}

data class SmartFinding(
    val component: String,
    val severity: IssueSeverity,
    val confidence: Float,
    val recommendation: SmartRecommendation,
    val explanation: String,
    val evidenceSummary: String
)

object SmartIntelligenceEngine {
    fun analyze(record: AuditTestRecordEntity): SmartFinding {
        val status = record.status.uppercase()
        val severity = when (status) {
            "CRITICAL", "FAILED", "FAIL", "POOR" -> IssueSeverity.CRITICAL
            "ATTENTION", "WARNING", "DEGRADED", "INCONCLUSIVE", "NOT_TESTED" -> IssueSeverity.ATTENTION
            "MEASURED" -> if (record.measuredValue == null) IssueSeverity.ATTENTION else IssueSeverity.INFORMATIONAL
            "GUIDED" -> if (record.details.isBlank()) IssueSeverity.ATTENTION else IssueSeverity.INFORMATIONAL
            "UNAVAILABLE" -> IssueSeverity.INFORMATIONAL
            else -> IssueSeverity.ATTENTION
        }
        val confidence = when (status) {
            "NOT_TESTED" -> 0f
            "UNAVAILABLE" -> 0.95f
            "INCONCLUSIVE" -> minOf(record.confidence.coerceIn(0f, 1f), 0.30f)
            "GUIDED" -> minOf(record.confidence.coerceIn(0f, 1f), 0.70f)
            else -> record.confidence.coerceIn(0f, 1f) *
                if (record.evidenceSource.isBlank()) 0.5f else 1f
        }
        val recommendation = when (status) {
            "NOT_TESTED" -> SmartRecommendation.COMPLETE_TEST
            "UNAVAILABLE" -> SmartRecommendation.CHECK_COMPATIBILITY
            "INCONCLUSIVE" -> SmartRecommendation.RETEST
            "GUIDED" -> SmartRecommendation.CONFIRM_GUIDED
            "MEASURED" -> if (severity == IssueSeverity.ATTENTION) SmartRecommendation.RETEST else SmartRecommendation.REVIEW_MEASUREMENT
            "CRITICAL", "FAILED", "FAIL", "POOR", "ATTENTION", "WARNING", "DEGRADED" -> SmartRecommendation.PROFESSIONAL_REVIEW
            else -> SmartRecommendation.RETEST
        }
        val explanation = when (status) {
            "MEASURED" -> if (record.measuredValue == null) "The check is marked measured, but no numeric value was saved." else "Android reported a measurement. Interpret it with the stated method and limitation."
            "GUIDED" -> "This result depends on the saved user observation and is not an automated hardware certification."
            "INCONCLUSIVE" -> "Available evidence did not support a reliable conclusion."
            "UNAVAILABLE" -> "The device or Android version does not expose this check; this is not a hardware failure."
            "NOT_TESTED" -> "No completed evidence exists for this check."
            "CRITICAL", "FAILED", "FAIL", "POOR" -> "A critical condition was recorded. The app cannot independently diagnose the underlying cause."
            "ATTENTION", "WARNING", "DEGRADED" -> "A condition needing review was recorded; confirm it with a repeatable check."
            else -> "The saved status is not recognised by the current rules; review the source evidence."
        }
        val evidence = buildString {
            append(record.evidenceSource.ifBlank { "Unknown source" })
            if (record.measuredValue != null) append(" · ${record.measuredValue} ${record.unit.orEmpty()}")
            if (record.details.isNotBlank()) append(" · ${record.details}")
            if (record.limitation.isNotBlank()) append(" · ${record.limitation}")
        }
        return SmartFinding(record.category.ifBlank { "Other" }, severity, confidence, recommendation, explanation, evidence)
    }
}

enum class ComparisonOutcome { IMPROVED, UNCHANGED, WORSENED, NEWLY_RECORDED, NOT_RETESTED, UNAVAILABLE, STATUS_CHANGED, MEASUREMENT_CHANGED }

data class ComparisonItem(
    val testId: String,
    val beforeStatus: String?,
    val afterStatus: String?,
    val beforeValue: Double?,
    val afterValue: Double?,
    val summary: String,
    val outcome: ComparisonOutcome
)

object InspectionComparisonEngine {
    private fun knownConditionRank(status: String): Int? = when (status.uppercase()) {
        "PASS", "HEALTHY", "GOOD", "OK" -> 0
        "WARNING", "ATTENTION", "DEGRADED" -> 1
        "FAIL", "FAILED", "CRITICAL", "POOR" -> 2
        else -> null
    }

    fun compare(before: List<AuditTestRecordEntity>, after: List<AuditTestRecordEntity>): List<ComparisonItem> {
        val oldById = before.associateBy { it.testId }
        val newById = after.associateBy { it.testId }
        return (oldById.keys + newById.keys).sorted().map { key ->
            val old = oldById[key]
            val new = newById[key]
            val outcome = when {
                old == null -> ComparisonOutcome.NEWLY_RECORDED
                new == null || new.status == "NOT_TESTED" -> ComparisonOutcome.NOT_RETESTED
                old.status == "UNAVAILABLE" || new.status == "UNAVAILABLE" -> ComparisonOutcome.UNAVAILABLE
                old.status == new.status && old.measuredValue == new.measuredValue && old.unit == new.unit -> ComparisonOutcome.UNCHANGED
                old.status != new.status && knownConditionRank(old.status) != null && knownConditionRank(new.status) != null -> {
                    val oldRank = knownConditionRank(old.status) ?: Int.MAX_VALUE
                    val newRank = knownConditionRank(new.status) ?: Int.MAX_VALUE
                    when {
                        newRank < oldRank -> ComparisonOutcome.IMPROVED
                        newRank > oldRank -> ComparisonOutcome.WORSENED
                        else -> ComparisonOutcome.UNCHANGED
                    }
                }
                old.measuredValue != null && new.measuredValue != null && old.unit == new.unit -> ComparisonOutcome.MEASUREMENT_CHANGED
                else -> ComparisonOutcome.STATUS_CHANGED
            }
            val summary = when (outcome) {
                ComparisonOutcome.IMPROVED -> "Recorded condition category improved; this does not prove repair causation."
                ComparisonOutcome.UNCHANGED -> "No comparable change is recorded."
                ComparisonOutcome.WORSENED -> "Recorded condition category worsened; this does not prove repair causation."
                ComparisonOutcome.NEWLY_RECORDED -> "Newly recorded after the earlier inspection."
                ComparisonOutcome.NOT_RETESTED -> "Not retested in the later inspection."
                ComparisonOutcome.UNAVAILABLE -> "One of the selected checks was unavailable; no condition comparison is possible."
                ComparisonOutcome.MEASUREMENT_CHANGED -> "Recorded measurement changed from ${old?.measuredValue} to ${new?.measuredValue} ${new?.unit.orEmpty()}; direction is not interpreted as better or worse."
                ComparisonOutcome.STATUS_CHANGED -> "Recorded status changed from ${old?.status} to ${new?.status}; condition direction cannot be inferred."
            }
            ComparisonItem(key, old?.status, new?.status, old?.measuredValue, new?.measuredValue, summary, outcome)
        }
    }
}

object RetestReminderEngine {
    fun isDue(dueAt: Long, now: Long): Boolean = dueAt <= now
    fun isCompleted(completedAt: Long?): Boolean = completedAt != null
}

object ReportRedactionPolicy {
    fun deviceLabel(includeIdentifiers: Boolean, manufacturer: String, model: String): String =
        if (includeIdentifiers) listOf(manufacturer, model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Unknown device" }
        else "Device identity hidden"

    fun notes(includeNotes: Boolean, value: String): String =
        if (includeNotes) value else ""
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
    fun qrPayload(reference: String): String = "rider-audit://report/" + reference
}
