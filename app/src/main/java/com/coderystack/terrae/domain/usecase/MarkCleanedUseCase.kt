package com.coderystack.terrae.domain.usecase

import android.graphics.Bitmap
import com.coderystack.terrae.data.model.CleanPoints
import com.coderystack.terrae.data.model.CleanValidationException
import com.coderystack.terrae.data.model.Severity
import com.coderystack.terrae.data.model.TrashReport
import com.coderystack.terrae.domain.agent.ICleanAgent
import com.coderystack.terrae.domain.repository.ITrashRepository
import com.coderystack.terrae.domain.repository.IUserRepository
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import kotlin.math.*

class MarkCleanedUseCase @Inject constructor(
    private val trashRepo: ITrashRepository,
    private val userRepo: IUserRepository,
    private val cleanAgent: ICleanAgent,
    private val storage: FirebaseStorage
) {
    suspend fun execute(
        report: TrashReport,
        cleanerUserId: String,
        bitmap: Bitmap,
        deviceLat: Double,
        deviceLng: Double
    ): Int {
        // Gate 1: own report
        if (report.userId == cleanerUserId) throw CleanValidationException.OwnReport

        // Gate 2: proximity (Haversine, metres)
        val distanceM = haversineMetres(deviceLat, deviceLng, report.lat, report.lng)
        if (distanceM > 100.0) throw CleanValidationException.TooFar

        // Gate 3+4: AI verification
        val result = cleanAgent.verify(bitmap)
        if (!result.isClean) throw CleanValidationException.NotClean(result.reason)

        // Upload clean photo to Storage
        val stream = ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, stream)
        val bytes = stream.toByteArray()
        val ref = storage.reference.child("cleanPhotos/${report.id}.jpg")
        ref.putBytes(bytes).await()
        val cleanImageUrl = ref.downloadUrl.await().toString()

        // Persist
        trashRepo.markCleaned(report.id, cleanImageUrl, cleanerUserId)
        val points = when (report.severity) {
            Severity.LOW -> CleanPoints.LOW
            Severity.MEDIUM -> CleanPoints.MEDIUM
            Severity.HIGH -> CleanPoints.HIGH
        }
        userRepo.addPoints(cleanerUserId, points)
        userRepo.incrementCleanCount(cleanerUserId)
        userRepo.checkAndAwardBadges(cleanerUserId)
        return points
    }

    private fun haversineMetres(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }
}
