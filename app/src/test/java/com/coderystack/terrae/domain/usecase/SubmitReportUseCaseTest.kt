package com.coderystack.terrae.domain.usecase

import android.graphics.Bitmap
import com.coderystack.terrae.data.model.ReportPoints
import com.coderystack.terrae.data.model.ScanResult
import com.coderystack.terrae.data.model.Severity
import com.coderystack.terrae.data.model.Status
import com.coderystack.terrae.data.model.TrashReport
import com.coderystack.terrae.domain.agent.IScanAgent
import com.coderystack.terrae.domain.repository.ITrashRepository
import com.coderystack.terrae.domain.repository.IUserRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class SubmitReportUseCaseTest {

    private lateinit var trashRepo: ITrashRepository
    private lateinit var userRepo: IUserRepository
    private lateinit var scanAgent: IScanAgent
    private lateinit var useCase: SubmitReportUseCase

    private val userId = "user-123"
    private val bitmap = mockk<Bitmap>()

    @Before
    fun setUp() {
        trashRepo = mockk()
        userRepo = mockk()
        scanAgent = mockk()
        useCase = SubmitReportUseCase(trashRepo, userRepo, scanAgent)
        every { userRepo.getCurrentUserId() } returns userId
        coEvery { userRepo.addPoints(any(), any()) } returns Unit
        coEvery { userRepo.incrementReportCount(any()) } returns Unit
        coEvery { userRepo.checkAndAwardBadges(any()) } returns Unit
    }

    @Test
    fun `happy path - scan then submit then points added and report returned`() = runTest {
        val scanResult = ScanResult(Severity.MEDIUM, "Some trash", 0.9f)
        val expectedReport = TrashReport(
            id = "report-1",
            userId = userId,
            lat = 1.0,
            lng = 2.0,
            severity = Severity.MEDIUM,
            points = ReportPoints.MEDIUM,
            status = Status.OPEN
        )
        coEvery { scanAgent.scan(bitmap) } returns scanResult
        coEvery { trashRepo.submitReport(bitmap, 1.0, 2.0, scanResult) } returns expectedReport

        val result = useCase.execute(bitmap, 1.0, 2.0)

        assertEquals(expectedReport, result)
        coVerify { userRepo.addPoints(userId, ReportPoints.MEDIUM) }
        coVerify { userRepo.incrementReportCount(userId) }
        coVerify { userRepo.checkAndAwardBadges(userId) }
    }

    @Test
    fun `HIGH severity scan uses HIGH report points`() = runTest {
        val scanResult = ScanResult(Severity.HIGH, "Serious trash", 0.95f)
        val expectedReport = TrashReport(
            id = "report-2",
            userId = userId,
            lat = 3.0,
            lng = 4.0,
            severity = Severity.HIGH,
            points = ReportPoints.HIGH,
            status = Status.OPEN
        )
        coEvery { scanAgent.scan(bitmap) } returns scanResult
        coEvery { trashRepo.submitReport(bitmap, 3.0, 4.0, scanResult) } returns expectedReport

        useCase.execute(bitmap, 3.0, 4.0)

        coVerify { userRepo.addPoints(userId, ReportPoints.HIGH) }
    }

    @Test
    fun `LOW severity scan uses LOW report points`() = runTest {
        val scanResult = ScanResult(Severity.LOW, "Minor trash", 0.7f)
        val expectedReport = TrashReport(
            id = "report-3",
            userId = userId,
            lat = 5.0,
            lng = 6.0,
            severity = Severity.LOW,
            points = ReportPoints.LOW,
            status = Status.OPEN
        )
        coEvery { scanAgent.scan(bitmap) } returns scanResult
        coEvery { trashRepo.submitReport(bitmap, 5.0, 6.0, scanResult) } returns expectedReport

        useCase.execute(bitmap, 5.0, 6.0)

        coVerify { userRepo.addPoints(userId, ReportPoints.LOW) }
    }
}
