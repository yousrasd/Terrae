package com.coderystack.terrae.data.repository

import com.coderystack.terrae.data.model.Badges
import com.coderystack.terrae.data.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserRepositoryTest {

    private val auth: FirebaseAuth = mockk()
    private val firestore: FirebaseFirestore = mockk()
    private val repository = UserRepository(auth, firestore)

    // --- getCurrentUserId ---

    @Test
    fun `getCurrentUserId returns uid when user is signed in`() {
        val user: FirebaseUser = mockk()
        every { user.uid } returns "test-uid"
        every { auth.currentUser } returns user

        assertEquals("test-uid", repository.getCurrentUserId())
    }

    @Test
    fun `getCurrentUserId returns empty string when no user`() {
        every { auth.currentUser } returns null

        assertEquals("", repository.getCurrentUserId())
    }

    // --- computeNewBadges ---

    @Test
    fun `computeNewBadges awards First Report when reportCount is 1`() {
        val profile = UserProfile(userId = "u1", reportCount = 1)
        val badges = repository.computeNewBadges(profile)
        assertTrue(badges.contains(Badges.FIRST_REPORT))
    }

    @Test
    fun `computeNewBadges does not re-award First Report if already earned`() {
        val profile = UserProfile(userId = "u1", reportCount = 1, badges = listOf(Badges.FIRST_REPORT))
        val badges = repository.computeNewBadges(profile)
        assertFalse(Badges.FIRST_REPORT in badges)
    }

    @Test
    fun `computeNewBadges awards First Clean when cleanCount is 1`() {
        val profile = UserProfile(userId = "u1", cleanCount = 1)
        val badges = repository.computeNewBadges(profile)
        assertTrue(badges.contains(Badges.FIRST_CLEAN))
    }

    @Test
    fun `computeNewBadges does not award First Clean when cleanCount is 0`() {
        val profile = UserProfile(userId = "u1", cleanCount = 0)
        val badges = repository.computeNewBadges(profile)
        assertFalse(Badges.FIRST_CLEAN in badges)
    }

    @Test
    fun `computeNewBadges awards Earth Warden when cleanCount is 5`() {
        val profile = UserProfile(userId = "u1", cleanCount = 5, badges = listOf(Badges.FIRST_CLEAN))
        val badges = repository.computeNewBadges(profile)
        assertTrue(badges.contains(Badges.EARTH_WARDEN))
    }

    @Test
    fun `computeNewBadges does not award Earth Warden when cleanCount is 4`() {
        val profile = UserProfile(userId = "u1", cleanCount = 4, badges = listOf(Badges.FIRST_CLEAN))
        val badges = repository.computeNewBadges(profile)
        assertFalse(Badges.EARTH_WARDEN in badges)
    }

    @Test
    fun `computeNewBadges awards Green Guardian when cleanCount is 10`() {
        val profile = UserProfile(
            userId = "u1",
            cleanCount = 10,
            badges = listOf(Badges.FIRST_CLEAN, Badges.EARTH_WARDEN)
        )
        val badges = repository.computeNewBadges(profile)
        assertTrue(badges.contains(Badges.GREEN_GUARDIAN))
    }

    @Test
    fun `computeNewBadges does not award Green Guardian when cleanCount is 9`() {
        val profile = UserProfile(
            userId = "u1",
            cleanCount = 9,
            badges = listOf(Badges.FIRST_CLEAN, Badges.EARTH_WARDEN)
        )
        val badges = repository.computeNewBadges(profile)
        assertFalse(Badges.GREEN_GUARDIAN in badges)
    }

    @Test
    fun `computeNewBadges awards all applicable badges at once`() {
        val profile = UserProfile(userId = "u1", reportCount = 1, cleanCount = 10)
        val badges = repository.computeNewBadges(profile)
        assertTrue(
            badges.containsAll(
                listOf(Badges.FIRST_REPORT, Badges.FIRST_CLEAN, Badges.EARTH_WARDEN, Badges.GREEN_GUARDIAN)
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
