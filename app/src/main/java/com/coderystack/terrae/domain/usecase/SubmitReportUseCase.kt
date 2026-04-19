package com.coderystack.terrae.domain.usecase

import android.graphics.Bitmap
import android.util.Log
import com.coderystack.terrae.data.model.ReportPoints
import com.coderystack.terrae.data.model.ScanResult
import com.coderystack.terrae.data.model.Severity
import com.coderystack.terrae.data.model.Status
import com.coderystack.terrae.data.model.TrashReport
import com.coderystack.terrae.domain.agent.IScanAgent
import com.coderystack.terrae.domain.repository.ITrashRepository
import com.coderystack.terrae.domain.repository.IUserRepository
import java.util.UUID
import javax.inject.Inject

class SubmitReportUseCase @Inject constructor(
    private val trashRepo: ITrashRepository,
    private val userRepo: IUserRepository,
    private val scanAgent: IScanAgent
) {
    /** Step 1: AI scan only — no Firebase needed */
    suspend fun scan(bitmap: Bitmap): ScanResult {
        return scanAgent.scan(bitmap)
    }

    /** Step 2: persist to Firebase (best-effort, may fail if Firebase not configured) */
    suspend fun persist(bitmap: Bitmap, lat: Double, lng: Double, scanResult: ScanResult): TrashReport {
        val report = trashRepo.submitReport(bitmap, lat, lng, scanResult)
        val userId = userRepo.getCurrentUserId()
        val points = when (scanResult.severity) {
            Severity.LOW -> ReportPoints.LOW
            Severity.MEDIUM -> ReportPoints.MEDIUM
            Severity.HIGH -> ReportPoints.HIGH
        }
        userRepo.addPoints(userId, points)
        userRepo.incrementReportCount(userId)
        userRepo.checkAndAwardBadges(userId)
        return report
    }

    /** Combined: scan + persist. Returns report even if persist fails. */
    suspend fun execute(bitmap: Bitmap, lat: Double, lng: Double): TrashReport {
        val scanResult = scanAgent.scan(bitmap)
        val points = when (scanResult.severity) {
            Severity.LOW -> ReportPoints.LOW
            Severity.MEDIUM -> ReportPoints.MEDIUM
            Severity.HIGH -> ReportPoints.HIGH
        }
        return try {
            val report = trashRepo.submitReport(bitmap, lat, lng, scanResult)
            val userId = userRepo.getCurrentUserId()
            userRepo.addPoints(userId, points)
            userRepo.incrementReportCount(userId)
            userRepo.checkAndAwardBadges(userId)
            report
        } catch (e: Exception) {
            Log.w("SubmitReportUseCase", "Firebase persist failed, returning local report", e)
            // Return a local-only report so the UI still shows the scan result
            TrashReport(
                id = UUID.randomUUID().toString(),
                lat = lat,
                lng = lng,
                description = scanResult.description,
                severity = scanResult.severity,
                points = points,
                status = Status.OPEN,
                createdAt = System.currentTimeMillis()
            )
        }
    }
}
