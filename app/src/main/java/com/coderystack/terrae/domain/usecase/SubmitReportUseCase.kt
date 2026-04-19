package com.coderystack.terrae.domain.usecase

import android.graphics.Bitmap
import com.coderystack.terrae.data.model.ReportPoints
import com.coderystack.terrae.data.model.Severity
import com.coderystack.terrae.data.model.TrashReport
import com.coderystack.terrae.domain.agent.IScanAgent
import com.coderystack.terrae.domain.repository.ITrashRepository
import com.coderystack.terrae.domain.repository.IUserRepository
import javax.inject.Inject

class SubmitReportUseCase @Inject constructor(
    private val trashRepo: ITrashRepository,
    private val userRepo: IUserRepository,
    private val scanAgent: IScanAgent
) {
    suspend fun execute(bitmap: Bitmap, lat: Double, lng: Double): TrashReport {
        val scanResult = scanAgent.scan(bitmap)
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
}
