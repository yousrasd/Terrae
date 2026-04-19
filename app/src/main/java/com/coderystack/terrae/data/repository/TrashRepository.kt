package com.coderystack.terrae.data.repository

import android.graphics.Bitmap
import com.coderystack.terrae.data.model.ReportPoints
import com.coderystack.terrae.data.model.ScanResult
import com.coderystack.terrae.data.model.Severity
import com.coderystack.terrae.data.model.Status
import com.coderystack.terrae.data.model.TrashReport
import com.coderystack.terrae.domain.repository.ITrashRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import java.util.UUID
import javax.inject.Inject

class TrashRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage
) : ITrashRepository {

    private suspend fun ensureSignedIn() {
        if (auth.currentUser == null) {
            auth.signInAnonymously().await()
        }
    }

    override suspend fun submitReport(
        bitmap: Bitmap,
        lat: Double,
        lng: Double,
        scanResult: ScanResult
    ): TrashReport {
        ensureSignedIn()

        val id = UUID.randomUUID().toString()
        val userId = auth.currentUser!!.uid

        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
        val bytes = outputStream.toByteArray()

        val ref = storage.reference.child("photos/$id.jpg")
        ref.putBytes(bytes).await()
        val imageUrl = ref.downloadUrl.await().toString()

        val points = when (scanResult.severity) {
            Severity.LOW -> ReportPoints.LOW
            Severity.MEDIUM -> ReportPoints.MEDIUM
            Severity.HIGH -> ReportPoints.HIGH
        }

        val report = TrashReport(
            id = id,
            userId = userId,
            lat = lat,
            lng = lng,
            imageUrl = imageUrl,
            description = scanResult.description,
            severity = scanResult.severity,
            points = points,
            status = Status.OPEN,
            createdAt = System.currentTimeMillis()
        )

        val doc = mapOf(
            "id" to report.id,
            "userId" to report.userId,
            "lat" to report.lat,
            "lng" to report.lng,
            "imageUrl" to report.imageUrl,
            "description" to report.description,
            "severity" to report.severity.name,
            "points" to report.points,
            "status" to report.status.name,
            "createdAt" to report.createdAt
        )

        firestore.collection("reports").document(id).set(doc).await()
        return report
    }

    override fun getFeed(): Flow<List<TrashReport>> = callbackFlow {
        val query = firestore.collection("reports")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }

            val reports = snapshot?.documents?.mapNotNull { doc ->
                try {
                    TrashReport(
                        id = doc.getString("id") ?: "",
                        userId = doc.getString("userId") ?: "",
                        lat = doc.getDouble("lat") ?: 0.0,
                        lng = doc.getDouble("lng") ?: 0.0,
                        imageUrl = doc.getString("imageUrl") ?: "",
                        description = doc.getString("description") ?: "",
                        severity = Severity.valueOf(doc.getString("severity") ?: Severity.LOW.name),
                        points = (doc.getLong("points") ?: 0L).toInt(),
                        status = Status.valueOf(doc.getString("status") ?: Status.OPEN.name),
                        createdAt = doc.getLong("createdAt") ?: 0L
                    )
                } catch (e: IllegalArgumentException) {
                    null
                }
            } ?: emptyList()

            trySend(reports)
        }

        awaitClose { listener.remove() }
    }

    override suspend fun markCleaned(reportId: String) {
        firestore.collection("reports").document(reportId)
            .update("status", Status.CLEANED.name)
            .await()
    }
}
