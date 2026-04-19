package com.coderystack.terrae.domain.usecase

import com.coderystack.terrae.data.model.CleanPoints
import com.coderystack.terrae.data.model.Severity
import com.coderystack.terrae.domain.repository.ITrashRepository
import com.coderystack.terrae.domain.repository.IUserRepository
import javax.inject.Inject

class MarkCleanedUseCase @Inject constructor(
    private val trashRepo: ITrashRepository,
    private val userRepo: IUserRepository
) {
    suspend fun execute(reportId: String, severity: Severity, userId: String) {
        trashRepo.markCleaned(reportId)
        val points = when (severity) {
            Severity.LOW -> CleanPoints.LOW
            Severity.MEDIUM -> CleanPoints.MEDIUM
            Severity.HIGH -> CleanPoints.HIGH
        }
        userRepo.addPoints(userId, points)
        userRepo.incrementCleanCount(userId)
        userRepo.checkAndAwardBadges(userId)
    }
}
