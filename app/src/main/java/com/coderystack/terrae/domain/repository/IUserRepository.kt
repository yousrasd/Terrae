package com.coderystack.terrae.domain.repository

import com.coderystack.terrae.data.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface IUserRepository {
    fun getProfile(userId: String): Flow<UserProfile>
    suspend fun addPoints(userId: String, points: Int)
    suspend fun checkAndAwardBadges(userId: String)
    fun getCurrentUserId(): String
    suspend fun incrementReportCount(userId: String)
    suspend fun incrementCleanCount(userId: String)
}
