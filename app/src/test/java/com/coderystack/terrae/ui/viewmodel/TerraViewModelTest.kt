package com.coderystack.terrae.ui.viewmodel

import android.graphics.Bitmap
import app.cash.turbine.test
import com.coderystack.terrae.R
import com.coderystack.terrae.data.model.CleanPoints
import com.coderystack.terrae.data.model.CleanValidationException
import com.coderystack.terrae.data.model.Severity
import com.coderystack.terrae.data.model.Status
import com.coderystack.terrae.data.model.TrashReport
import com.coderystack.terrae.data.model.UserProfile
import com.coderystack.terrae.domain.repository.IUserRepository
import com.coderystack.terrae.domain.usecase.GetFeedUseCase
import com.coderystack.terrae.domain.usecase.MarkCleanedUseCase
import com.coderystack.terrae.domain.usecase.SubmitReportUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TerraViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var getFeedUseCase: GetFeedUseCase
    private lateinit var submitReportUseCase: SubmitReportUseCase
    private lateinit var markCleanedUseCase: MarkCleanedUseCase
    private lateinit var userRepo: IUserRepository
    private lateinit var viewModel: TerraViewModel

    private val userId = "test-user-id"
    private val bitmap = mockk<Bitmap>(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        getFeedUseCase = mockk()
        submitReportUseCase = mockk()
        markCleanedUseCase = mockk()
        userRepo = mockk()

        every { userRepo.getCurrentUserId() } returns userId
        every { userRepo.getProfile(userId) } returns flowOf(UserProfile(userId = userId))
        every { getFeedUseCase.execute() } returns flowOf(emptyList())

        viewModel = TerraViewModel(getFeedUseCase, submitReportUseCase, markCleanedUseCase, userRepo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `feedState emits list from getFeedUseCase`() = runTest {
        val reports = listOf(
            TrashReport(id = "1", severity = Severity.LOW, status = Status.OPEN)
        )
        every { getFeedUseCase.execute() } returns flowOf(reports)
        every { userRepo.getProfile(userId) } returns flowOf(UserProfile())

        val vm = TerraViewModel(getFeedUseCase, submitReportUseCase, markCleanedUseCase, userRepo)

        vm.feedState.test {
            assertEquals(emptyList<TrashReport>(), awaitItem())
            advanceUntilIdle()
            assertEquals(reports, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `submitReport sets scanState to Scanning then Success on success`() = runTest {
        val report = TrashReport(id = "r1", severity = Severity.MEDIUM, status = Status.OPEN)
        coEvery { submitReportUseCase.execute(bitmap, 1.0, 2.0) } returns report

        viewModel.scanState.test {
            assertEquals(ScanUiState.Idle, awaitItem())

            viewModel.submitReport(bitmap, 1.0, 2.0)

            assertEquals(ScanUiState.Scanning, awaitItem())
            assertEquals(ScanUiState.Success(report), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `submitReport sets scanState to Error on exception`() = runTest {
        coEvery { submitReportUseCase.execute(bitmap, 1.0, 2.0) } throws RuntimeException("network error")

        viewModel.scanState.test {
            assertEquals(ScanUiState.Idle, awaitItem())

            viewModel.submitReport(bitmap, 1.0, 2.0)

            assertEquals(ScanUiState.Scanning, awaitItem())
            assertEquals(ScanUiState.Error(R.string.error_unknown), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `resetScan sets scanState back to Idle`() = runTest {
        val report = TrashReport(id = "r1", severity = Severity.LOW, status = Status.OPEN)
        coEvery { submitReportUseCase.execute(bitmap, 1.0, 2.0) } returns report

        viewModel.submitReport(bitmap, 1.0, 2.0)
        assertEquals(ScanUiState.Success(report), viewModel.scanState.value)

        viewModel.resetScan()
        assertEquals(ScanUiState.Idle, viewModel.scanState.value)
    }

    @Test
    fun `updateLocation updates deviceLocation`() = runTest {
        viewModel.deviceLocation.test {
            assertEquals(null, awaitItem())

            viewModel.updateLocation(48.8566, 2.3522)

            val location = awaitItem()
            assertEquals(48.8566, location!!.latitude, 0.0001)
            assertEquals(2.3522, location.longitude, 0.0001)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // --- Clean flow tests ---

    @Test
    fun `requestClean emits Preparing when location is set`() = runTest {
        viewModel.updateLocation(1.0, 2.0)
        val report = TrashReport(id = "r1")

        viewModel.requestClean(report)

        assertEquals(CleanFlowState.Preparing, viewModel.cleanFlowState.value)
    }

    @Test
    fun `confirmReadyToCapture emits PhotoRequired after Preparing`() = runTest {
        viewModel.updateLocation(1.0, 2.0)
        val report = TrashReport(id = "r1")

        viewModel.requestClean(report)
        viewModel.confirmReadyToCapture()

        assertEquals(CleanFlowState.PhotoRequired, viewModel.cleanFlowState.value)
    }

    @Test
    fun `requestClean emits Error when location is null`() = runTest {
        val report = TrashReport(id = "r1")

        viewModel.requestClean(report)

        assertEquals(CleanFlowState.Error(R.string.error_location_unavailable), viewModel.cleanFlowState.value)
    }

    @Test
    fun `verifyAndConfirmClean transitions to Completed on success`() = runTest {
        viewModel.updateLocation(1.0, 2.0)
        val report = TrashReport(id = "r1", severity = Severity.HIGH)
        coEvery { markCleanedUseCase.execute(report, userId, bitmap, 1.0, 2.0) } returns CleanPoints.HIGH

        viewModel.verifyAndConfirmClean(bitmap, report)

        advanceUntilIdle()
        assertEquals(CleanFlowState.Completed(CleanPoints.HIGH), viewModel.cleanFlowState.value)
    }

    @Test
    fun `verifyAndConfirmClean emits Error for OwnReport`() = runTest {
        viewModel.updateLocation(1.0, 2.0)
        val report = TrashReport(id = "r1")
        coEvery { markCleanedUseCase.execute(any(), any(), any(), any(), any()) } throws CleanValidationException.OwnReport

        viewModel.verifyAndConfirmClean(bitmap, report)

        advanceUntilIdle()
        assertEquals(CleanFlowState.Error(R.string.error_own_report), viewModel.cleanFlowState.value)
    }

    @Test
    fun `verifyAndConfirmClean emits Error for TooFar`() = runTest {
        viewModel.updateLocation(1.0, 2.0)
        val report = TrashReport(id = "r1")
        coEvery { markCleanedUseCase.execute(any(), any(), any(), any(), any()) } throws CleanValidationException.TooFar

        viewModel.verifyAndConfirmClean(bitmap, report)

        advanceUntilIdle()
        assertEquals(CleanFlowState.Error(R.string.error_too_far), viewModel.cleanFlowState.value)
    }

    @Test
    fun `verifyAndConfirmClean emits Rejected for NotClean`() = runTest {
        viewModel.updateLocation(1.0, 2.0)
        val report = TrashReport(id = "r1")
        coEvery { markCleanedUseCase.execute(any(), any(), any(), any(), any()) } throws CleanValidationException.NotClean("Still trash visible")

        viewModel.verifyAndConfirmClean(bitmap, report)

        advanceUntilIdle()
        assertEquals(CleanFlowState.Rejected("Still trash visible"), viewModel.cleanFlowState.value)
    }

    @Test
    fun `verifyAndConfirmClean emits Error for generic exception`() = runTest {
        viewModel.updateLocation(1.0, 2.0)
        val report = TrashReport(id = "r1")
        coEvery { markCleanedUseCase.execute(any(), any(), any(), any(), any()) } throws RuntimeException("network")

        viewModel.verifyAndConfirmClean(bitmap, report)

        advanceUntilIdle()
        assertEquals(CleanFlowState.Error(R.string.error_unknown), viewModel.cleanFlowState.value)
    }

    @Test
    fun `verifyAndConfirmClean emits Error when location is null`() = runTest {
        val report = TrashReport(id = "r1")

        viewModel.verifyAndConfirmClean(bitmap, report)

        advanceUntilIdle()
        assertEquals(CleanFlowState.Error(R.string.error_location_unavailable), viewModel.cleanFlowState.value)
    }

    @Test
    fun `resetCleanFlow sets cleanFlowState to Idle`() = runTest {
        viewModel.updateLocation(1.0, 2.0)
        val report = TrashReport(id = "r1")
        viewModel.requestClean(report)
        assertEquals(CleanFlowState.Preparing, viewModel.cleanFlowState.value)

        viewModel.confirmReadyToCapture()
        assertEquals(CleanFlowState.PhotoRequired, viewModel.cleanFlowState.value)

        viewModel.resetCleanFlow()
        assertEquals(CleanFlowState.Idle, viewModel.cleanFlowState.value)
    }
}
