package com.coderystack.terrae.ui.viewmodel

import android.graphics.Bitmap
import app.cash.turbine.test
import com.coderystack.terrae.R
import com.coderystack.terrae.data.model.Severity
import com.coderystack.terrae.data.model.Status
import com.coderystack.terrae.data.model.TrashReport
import com.coderystack.terrae.data.model.UserProfile
import com.coderystack.terrae.domain.repository.IUserRepository
import com.coderystack.terrae.domain.usecase.GetFeedUseCase
import com.coderystack.terrae.domain.usecase.MarkCleanedUseCase
import com.coderystack.terrae.domain.usecase.SubmitReportUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TerraViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var getFeedUseCase: GetFeedUseCase
    private lateinit var submitReportUseCase: SubmitReportUseCase
    private lateinit var markCleanedUseCase: MarkCleanedUseCase
    private lateinit var userRepo: IUserRepository
    private lateinit var viewModel: TerraViewModel

    private val userId = "test-user-id"
    private val bitmap = mockk<Bitmap>()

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

            // With UnconfinedTestDispatcher the coroutine runs synchronously;
            // the intermediate Scanning state is emitted before Success.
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
    fun `markCleaned calls use case with correct userId`() = runTest {
        coEvery { markCleanedUseCase.execute("report-42", Severity.HIGH, userId) } returns Unit

        viewModel.markCleaned("report-42", Severity.HIGH)

        coVerify(exactly = 1) { markCleanedUseCase.execute("report-42", Severity.HIGH, userId) }
    }

    @Test
    fun `markCleaned sets errorMessage on failure`() = runTest {
        coEvery { markCleanedUseCase.execute(any(), any(), any()) } throws RuntimeException("offline")

        viewModel.markCleaned("report-1", Severity.LOW)

        assertEquals(R.string.error_mark_cleaned_failed, viewModel.errorMessage.value)
    }

    @Test
    fun `clearError resets errorMessage to null`() = runTest {
        coEvery { markCleanedUseCase.execute(any(), any(), any()) } throws RuntimeException("offline")
        viewModel.markCleaned("report-1", Severity.LOW)

        viewModel.clearError()

        assertEquals(null, viewModel.errorMessage.value)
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
}
