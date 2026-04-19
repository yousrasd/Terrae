package com.coderystack.terrae.domain.usecase

import android.graphics.Bitmap
import android.net.Uri
import com.coderystack.terrae.data.model.CleanPoints
import com.coderystack.terrae.data.model.CleanValidationException
import com.coderystack.terrae.data.model.CleanVerificationResult
import com.coderystack.terrae.data.model.Severity
import com.coderystack.terrae.data.model.Status
import com.coderystack.terrae.data.model.TrashReport
import com.coderystack.terrae.domain.agent.ICleanAgent
import com.coderystack.terrae.domain.repository.ITrashRepository
import com.coderystack.terrae.domain.repository.IUserRepository
import com.google.android.gms.tasks.Task
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import com.google.firebase.storage.UploadTask
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class MarkCleanedUseCaseTest {

    private lateinit var trashRepo: ITrashRepository
    private lateinit var userRepo: IUserRepository
    private lateinit var cleanAgent: ICleanAgent
    private lateinit var storage: FirebaseStorage
    private lateinit var useCase: MarkCleanedUseCase

    private val bitmap = mockk<Bitmap>(relaxed = true)
    private val report = TrashReport(
        id = "report1",
        userId = "owner-id",
        lat = 51.5074,
        lng = -0.1278,
        severity = Severity.HIGH,
        status = Status.OPEN
    )
    private val cleanerUserId = "cleaner-id"

    @Before
    fun setUp() {
        mockkStatic("kotlinx.coroutines.tasks.TasksKt")
        trashRepo = mockk()
        userRepo = mockk()
        cleanAgent = mockk()
        storage = mockk()

        coEvery { trashRepo.markCleaned(any(), any(), any()) } returns Unit
        coEvery { userRepo.addPoints(any(), any()) } returns Unit
        coEvery { userRepo.incrementCleanCount(any()) } returns Unit
        coEvery { userRepo.checkAndAwardBadges(any()) } returns Unit

        val storageRef = mockk<StorageReference>(relaxed = true)
        val childRef = mockk<StorageReference>(relaxed = true)
        every { storage.reference } returns storageRef
        every { storageRef.child(any()) } returns childRef

        val uploadTask = mockk<UploadTask>(relaxed = true)
        every { childRef.putBytes(any()) } returns uploadTask
        coEvery { uploadTask.await() } returns mockk<UploadTask.TaskSnapshot>(relaxed = true)

        val uriTask = mockk<Task<Uri>>()
        every { childRef.downloadUrl } returns uriTask
        val mockUri = mockk<Uri>()
        every { mockUri.toString() } returns "https://storage.example.com/cleanPhoto.jpg"
        coEvery { uriTask.await() } returns mockUri

        useCase = MarkCleanedUseCase(trashRepo, userRepo, cleanAgent, storage)
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test(expected = CleanValidationException.OwnReport::class)
    fun `execute throws OwnReport when cleaner is the reporter`() = runTest {
        useCase.execute(report.copy(userId = cleanerUserId), cleanerUserId, bitmap, 51.5074, -0.1278)
    }

    @Test(expected = CleanValidationException.TooFar::class)
    fun `execute throws TooFar when device is more than 100m away`() = runTest {
        // London to Manchester ~300km
        useCase.execute(report, cleanerUserId, bitmap, 53.4808, -2.2426)
    }

    @Test
    fun `execute does not throw when device is within 100m`() = runTest {
        coEvery { cleanAgent.verify(bitmap) } returns CleanVerificationResult(true, 0.9f, "clean")
        useCase.execute(report, cleanerUserId, bitmap, report.lat, report.lng)
        // No exception — assertion passes implicitly
    }

    @Test(expected = CleanValidationException.NotClean::class)
    fun `execute throws NotClean when AI returns isClean=false`() = runTest {
        coEvery { cleanAgent.verify(bitmap) } returns CleanVerificationResult(false, 0.3f, "Still trash visible")
        useCase.execute(report, cleanerUserId, bitmap, report.lat, report.lng)
    }

    @Test
    fun `execute marks cleaned and awards HIGH points on success`() = runTest {
        coEvery { cleanAgent.verify(bitmap) } returns CleanVerificationResult(true, 0.9f, "Looks clean")

        val points = useCase.execute(report, cleanerUserId, bitmap, report.lat, report.lng)

        assertEquals(CleanPoints.HIGH, points)
        coVerify { trashRepo.markCleaned("report1", "https://storage.example.com/cleanPhoto.jpg", cleanerUserId) }
        coVerify { userRepo.addPoints(cleanerUserId, CleanPoints.HIGH) }
        coVerify { userRepo.incrementCleanCount(cleanerUserId) }
        coVerify { userRepo.checkAndAwardBadges(cleanerUserId) }
    }

    @Test
    fun `execute awards LOW points for LOW severity`() = runTest {
        val lowReport = report.copy(severity = Severity.LOW)
        coEvery { cleanAgent.verify(bitmap) } returns CleanVerificationResult(true, 0.9f, "Clean")
        val points = useCase.execute(lowReport, cleanerUserId, bitmap, report.lat, report.lng)
        assertEquals(CleanPoints.LOW, points)
    }

    @Test
    fun `execute awards MEDIUM points for MEDIUM severity`() = runTest {
        val medReport = report.copy(severity = Severity.MEDIUM)
        coEvery { cleanAgent.verify(bitmap) } returns CleanVerificationResult(true, 0.9f, "Clean")
        val points = useCase.execute(medReport, cleanerUserId, bitmap, report.lat, report.lng)
        assertEquals(CleanPoints.MEDIUM, points)
    }
}

