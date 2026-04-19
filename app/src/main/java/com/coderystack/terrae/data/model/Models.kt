package com.coderystack.terrae.data.model

enum class Severity { LOW, MEDIUM, HIGH }

enum class Status { OPEN, CLEANED }

data class TrashReport(
    val id: String = "",
    val userId: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val imageUrl: String = "",
    val description: String = "",
    val severity: Severity = Severity.LOW,
    val points: Int = 0,
    val status: Status = Status.OPEN,
    val createdAt: Long = 0L,
    val cleanImageUrl: String = "",
    val cleanedByUserId: String = ""
)

data class UserProfile(
    val userId: String = "",
    val totalPoints: Int = 0,
    val reportCount: Int = 0,
    val cleanCount: Int = 0,
    val badges: List<String> = emptyList()
)

data class ScanResult(
    val severity: Severity,
    val description: String,
    val confidence: Float
)

data class CleanVerificationResult(
    val isClean: Boolean,
    val confidence: Float,
    val reason: String
)

sealed class CleanValidationException(message: String) : Exception(message) {
    object OwnReport : CleanValidationException("Cannot clean your own report")
    object TooFar : CleanValidationException("Must be within 100m of the report")
    data class NotClean(val reason: String) : CleanValidationException("AI rejected: $reason")
}

object ReportPoints {
    const val LOW = 5
    const val MEDIUM = 10
    const val HIGH = 20
}

object CleanPoints {
    const val LOW = 10
    const val MEDIUM = 25
    const val HIGH = 50
}

/**
 * Badge identifier constants used as Firestore field values.
 * These are stable DB keys — do NOT rename or translate.
 * For display names shown to users, use R.string.badge_* from strings.xml.
 */
object Badges {
    const val FIRST_REPORT = "First Report"
    const val FIRST_CLEAN = "First Clean"
    const val EARTH_WARDEN = "Earth Warden"
    const val GREEN_GUARDIAN = "Green Guardian"
}
