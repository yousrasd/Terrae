package com.coderystack.terrae.domain.usecase

import app.cash.turbine.test
import com.coderystack.terrae.data.model.Severity
import com.coderystack.terrae.data.model.Status
import com.coderystack.terrae.data.model.TrashReport
import com.coderystack.terrae.domain.repository.ITrashRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetFeedUseCaseTest {

    private val trashRepo: ITrashRepository = mockk()
    private val useCase = GetFeedUseCase(trashRepo)

    @Test
    fun `execute delegates to trashRepo getFeed`() = runTest {
        every { trashRepo.getFeed() } returns flowOf(emptyList())

        useCase.execute().test {
            awaitItem()
            awaitComplete()
        }

        verify(exactly = 1) { trashRepo.getFeed() }
    }

    @Test
    fun `execute emits reports returned by repository`() = runTest {
        val report1 = TrashReport(
            id = "1",
            userId = "user1",
            lat = 48.8566,
            lng = 2.3522,
            severity = Severity.HIGH,
            status = Status.OPEN,
            points = 20
        )
        val report2 = TrashReport(
            id = "2",
            userId = "user2",
            lat = 48.8570,
            lng = 2.3530,
            severity = Severity.LOW,
            status = Status.CLEANED,
            points = 5
        )
        val expected = listOf(report1, report2)
        every { trashRepo.getFeed() } returns flowOf(expected)

        useCase.execute().test {
            val items = awaitItem()
            assertEquals(2, items.size)
            assertEquals(report1, items[0])
            assertEquals(report2, items[1])
            awaitComplete()
        }
    }
}
