package com.coderystack.terrae.data.repository

import com.coderystack.terrae.data.model.Badges
import com.coderystack.terrae.data.model.UserProfile
import com.coderystack.terrae.domain.repository.IUserRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class UserRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : IUserRepository {

    override fun getCurrentUserId(): String = auth.currentUser?.uid ?: ""

    override fun getProfile(userId: String): Flow<UserProfile> = callbackFlow {
        if (userId.isBlank()) {
            trySend(UserProfile())
            awaitClose { }
            return@callbackFlow
        }
        val ref = firestore.collection("users").document(userId)
        val listener = ref.addSnapshotListener { snapshot, error ->
            if (error != null) return@addSnapshotListener
            val profile = if (snapshot != null && snapshot.exists()) {
                snapshot.toObject(UserProfile::class.java)?.copy(userId = userId)
                    ?: UserProfile(userId = userId)
            } else {
                UserProfile(userId = userId)
            }
            trySend(profile)
        }
        awaitClose { listener.remove() }
    }

    override suspend fun addPoints(userId: String, points: Int) {
        if (userId.isBlank()) return
        val ref = firestore.collection("users").document(userId)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(ref)
            if (snapshot.exists()) {
                val current = snapshot.getLong("totalPoints")?.toInt() ?: 0
                transaction.update(ref, "totalPoints", current + points)
            } else {
                transaction.set(ref, UserProfile(userId = userId, totalPoints = points))
            }
        }.await()
    }

    override suspend fun checkAndAwardBadges(userId: String) {
        if (userId.isBlank()) return
        val ref = firestore.collection("users").document(userId)
        val snapshot = ref.get().await()
        val profile = if (snapshot.exists()) {
            snapshot.toObject(UserProfile::class.java)?.copy(userId = userId)
                ?: UserProfile(userId = userId)
        } else {
            UserProfile(userId = userId)
        }
        val newBadges = computeNewBadges(profile)
        if (newBadges.isNotEmpty()) {
            ref.update("badges", profile.badges + newBadges).await()
        }
    }

    override suspend fun incrementReportCount(userId: String) {
        if (userId.isBlank()) return
        val ref = firestore.collection("users").document(userId)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(ref)
            if (snapshot.exists()) {
                val current = snapshot.getLong("reportCount")?.toInt() ?: 0
                transaction.update(ref, "reportCount", current + 1)
            } else {
                transaction.set(ref, UserProfile(userId = userId, reportCount = 1))
            }
        }.await()
    }

    override suspend fun incrementCleanCount(userId: String) {
        if (userId.isBlank()) return
        val ref = firestore.collection("users").document(userId)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(ref)
            if (snapshot.exists()) {
                val current = snapshot.getLong("cleanCount")?.toInt() ?: 0
                transaction.update(ref, "cleanCount", current + 1)
            } else {
                transaction.set(ref, UserProfile(userId = userId, cleanCount = 1))
            }
        }.await()
    }

    internal fun computeNewBadges(profile: UserProfile): List<String> {
        val earned = mutableListOf<String>()
        if (profile.reportCount >= 1 && Badges.FIRST_REPORT !in profile.badges) earned += Badges.FIRST_REPORT
        if (profile.cleanCount >= 1 && Badges.FIRST_CLEAN !in profile.badges) earned += Badges.FIRST_CLEAN
        if (profile.cleanCount >= 5 && Badges.EARTH_WARDEN !in profile.badges) earned += Badges.EARTH_WARDEN
        if (profile.cleanCount >= 10 && Badges.GREEN_GUARDIAN !in profile.badges) earned += Badges.GREEN_GUARDIAN
        return earned
    }
}
