package com.coderystack.terrae.domain.usecase

import com.coderystack.terrae.data.model.CleanPoints
import com.coderystack.terrae.data.model.Severity
import com.coderystack.terrae.domain.repository.ITrashRepository
import com.coderystack.terrae.domain.repository.IUserRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class MarkCleanedUseCaseTest {

    private lateinit var trashRepo: ITrashRepository
    private lateinit var userRepo: IUserRepository
    private lateinit var useCase: MarkCleanedUseCase

    @Before
    fun setUp() {
        trashRepo = mockk()
        userRepo = mockk()
        useCase = MarkCleanedUseCase(trashRepo, userRepo)

        coEvery { trashRepo.markCleaned(any()) } returns Unit
        coEvery { userRepo.addPoints(any(), any()) } returns Unit
        coEvery { userRepo.incrementCleanCount(any()) } returns Unit
        coEvery { userRepo.checkAndAwardBadges(any()) } returns Unit
    }

    @Test
    fun `execute HIGH severity calls markCleaned and awards HIGH clean points`() = runTest {
        useCase.execute("report1", Severity.HIGH, "user1")

        coVerify { trashRepo.markCleaned("report1") }
        coVerify { userRepo.addPoints("user1", CleanPoints.HIGH) }
        coVerify { userRepo.incrementCleanCount("user1") }
        coVerify { userRepo.checkAndAwardBadges("user1") }
    }

    @Test
    fun `execute LOW severity awards LOW clean points`() = runTest {
        useCase.execute("report2", Severity.LOW, "user2")

        coVerify { userRepo.addPoints("user2", CleanPoints.LOW) }
    }

    @Test
    fun `execute MEDIUM severity awards MEDIUM clean points`() = runTest {
        useCase.execute("report3", Severity.MEDIUM, "user3")

        coVerify { userRepo.addPoints("user3", CleanPoints.MEDIUM) }
    }

    @Test
    fun `execute calls all repo methods in correct order`() = runTest {
        useCase.execute("report4", Severity.HIGH, "user4")

        coVerify(ordering = io.mockk.Ordering.SEQUENCE) {
            trashRepo.markCleaned("report4")
            userRepo.addPoints("user4", CleanPoints.HIGH)
            userRepo.incrementCleanCount("user4")
            userRepo.checkAndAwardBadges("user4")
        }
    }
}
