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
    val createdAt: Long = 0L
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

/** Badge name constants — also used as Firestore identifier values; do not change. */
object Badges {
    const val FIRST_REPORT = "First Report"
    const val FIRST_CLEAN = "First Clean"
    const val EARTH_WARDEN = "Earth Warden"
    const val GREEN_GUARDIAN = "Green Guardian"
}
