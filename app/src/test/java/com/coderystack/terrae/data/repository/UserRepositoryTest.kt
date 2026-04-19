package com.coderystack.terrae.data.repository

import com.coderystack.terrae.data.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class UserRepositoryTest {

    private val auth: FirebaseAuth = mock()
    private val firestore: FirebaseFirestore = mock()
    private val repository = UserRepository(auth, firestore)

    // --- getCurrentUserId ---

    @Test
    fun `getCurrentUserId returns uid when user is signed in`() {
        val user: FirebaseUser = mock()
        whenever(user.uid).thenReturn("test-uid")
        whenever(auth.currentUser).thenReturn(user)

        assertEquals("test-uid", repository.getCurrentUserId())
    }

    @Test
    fun `getCurrentUserId returns empty string when no user`() {
        whenever(auth.currentUser).thenReturn(null)

        assertEquals("", repository.getCurrentUserId())
    }

    // --- computeNewBadges ---

    @Test
    fun `computeNewBadges awards First Report when reportCount is 1`() {
        val profile = UserProfile(userId = "u1", reportCount = 1)
        val badges = repository.computeNewBadges(profile)
        assertTrue(badges.contains("First Report"))
    }

    @Test
    fun `computeNewBadges does not re-award First Report if already earned`() {
        val profile = UserProfile(userId = "u1", reportCount = 1, badges = listOf("First Report"))
        val badges = repository.computeNewBadges(profile)
        assertFalse("First Report" in badges)
    }

    @Test
    fun `computeNewBadges awards First Clean when cleanCount is 1`() {
        val profile = UserProfile(userId = "u1", cleanCount = 1)
        val badges = repository.computeNewBadges(profile)
        assertTrue(badges.contains("First Clean"))
    }

    @Test
    fun `computeNewBadges does not award First Clean when cleanCount is 0`() {
        val profile = UserProfile(userId = "u1", cleanCount = 0)
        val badges = repository.computeNewBadges(profile)
        assertFalse("First Clean" in badges)
    }

    @Test
    fun `computeNewBadges awards Earth Warden when cleanCount is 5`() {
        val profile = UserProfile(userId = "u1", cleanCount = 5, badges = listOf("First Clean"))
        val badges = repository.computeNewBadges(profile)
        assertTrue(badges.contains("Earth Warden"))
    }

    @Test
    fun `computeNewBadges does not award Earth Warden when cleanCount is 4`() {
        val profile = UserProfile(userId = "u1", cleanCount = 4, badges = listOf("First Clean"))
        val badges = repository.computeNewBadges(profile)
        assertFalse("Earth Warden" in badges)
    }

    @Test
    fun `computeNewBadges awards Green Guardian when cleanCount is 10`() {
        val profile = UserProfile(
            userId = "u1",
            cleanCount = 10,
            badges = listOf("First Clean", "Earth Warden")
        )
        val badges = repository.computeNewBadges(profile)
        assertTrue(badges.contains("Green Guardian"))
    }

    @Test
    fun `computeNewBadges does not award Green Guardian when cleanCount is 9`() {
        val profile = UserProfile(
            userId = "u1",
            cleanCount = 9,
            badges = listOf("First Clean", "Earth Warden")
        )
        val badges = repository.computeNewBadges(profile)
        assertFalse("Green Guardian" in badges)
    }

    @Test
    fun `computeNewBadges awards all applicable badges at once`() {
        val profile = UserProfile(userId = "u1", reportCount = 1, cleanCount = 10)
        val badges = repository.computeNewBadges(profile)
        assertTrue(
            badges.containsAll(
                listOf("First Report", "First Clean", "Earth Warden", "Green Guardian")
            )
        )
    }

    @Test
    fun `computeNewBadges returns empty list when no thresholds met`() {
        val profile = UserProfile(userId = "u1")
        val badges = repository.computeNewBadges(profile)
        assertTrue(badges.isEmpty())
    }
}
