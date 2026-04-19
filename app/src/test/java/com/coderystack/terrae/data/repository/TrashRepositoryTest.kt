package com.coderystack.terrae.data.repository

import android.graphics.Bitmap
import app.cash.turbine.test
import com.coderystack.terrae.data.model.ReportPoints
import com.coderystack.terrae.data.model.ScanResult
import com.coderystack.terrae.data.model.Severity
import com.coderystack.terrae.data.model.Status
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.EventListener
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import android.net.Uri
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class TrashRepositoryTest {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var storage: FirebaseStorage
    private lateinit var repository: TrashRepository

    private lateinit var mockUser: FirebaseUser
    private lateinit var mockCollection: CollectionReference
    private lateinit var mockDocRef: DocumentReference
    private lateinit var mockAuthTask: Task<AuthResult>

    @Before
    fun setUp() {
        mockkStatic("kotlinx.coroutines.tasks.TasksKt")

        auth = mockk()
        firestore = mockk()
        storage = mockk()

        mockUser = mockk {
            every { uid } returns "test-user-id"
        }
        every { auth.currentUser } returns mockUser
        every { auth.addAuthStateListener(any()) } returns Unit
        every { auth.removeAuthStateListener(any()) } returns Unit
        mockAuthTask = mockk(relaxed = true)
        every { auth.signInAnonymously() } returns mockAuthTask

        mockCollection = mockk()
        mockDocRef = mockk()
        every { firestore.collection("reports") } returns mockCollection
        every { mockCollection.document(any()) } returns mockDocRef

        repository = TrashRepository(auth, firestore, storage)
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    // --- markCleaned ---

    @Test
    fun `markCleaned updates status on correct document path`() = runTest {
        val reportId = "report-abc"
        val mockUpdateTask = mockk<Task<Void?>>()
        every { mockDocRef.update(any<Map<String, Any>>()) } returns mockUpdateTask
        coEvery { mockUpdateTask.await() } returns null

        repository.markCleaned(reportId)

        verify { mockCollection.document(reportId) }
        verify { mockDocRef.update(any<Map<String, Any>>()) }
    }

    // --- getFeed ---

    @Test
    fun `getFeed emits mapped TrashReport list from Firestore snapshot`() = runTest {
        val mockQuery: Query = mockk()
        val mockRegistration: ListenerRegistration = mockk(relaxed = true)
        val listenerSlot = slot<EventListener<QuerySnapshot>>()

        every { mockCollection.orderBy("createdAt", Query.Direction.DESCENDING) } returns mockQuery
        every { mockQuery.limit(100) } returns mockQuery
        every { mockQuery.addSnapshotListener(capture(listenerSlot)) } returns mockRegistration

        val mockSnapshot: QuerySnapshot = mockk()
        val mockDoc: DocumentSnapshot = mockk()

        every { mockSnapshot.documents } returns listOf(mockDoc)
        every { mockDoc.getString("id") } returns "report-1"
        every { mockDoc.getString("userId") } returns "user-1"
        every { mockDoc.getDouble("lat") } returns 48.8566
        every { mockDoc.getDouble("lng") } returns 2.3522
        every { mockDoc.getString("imageUrl") } returns "https://example.com/photo.jpg"
        every { mockDoc.getString("description") } returns "Trash pile"
        every { mockDoc.getString("severity") } returns "HIGH"
        every { mockDoc.getLong("points") } returns 20L
        every { mockDoc.getString("status") } returns "OPEN"
        every { mockDoc.getLong("createdAt") } returns 1000L
        every { mockDoc.getString("cleanImageUrl") } returns ""
        every { mockDoc.getString("cleanedByUserId") } returns ""

        repository.getFeed().test {
            // Simulate Firestore delivering a snapshot
            listenerSlot.captured.onEvent(mockSnapshot, null)

            val result = awaitItem()
            assertEquals(1, result.size)
            with(result[0]) {
                assertEquals("report-1", id)
                assertEquals("user-1", userId)
                assertEquals(48.8566, lat, 0.0001)
                assertEquals(2.3522, lng, 0.0001)
                assertEquals("https://example.com/photo.jpg", imageUrl)
                assertEquals("Trash pile", description)
                assertEquals(Severity.HIGH, severity)
                assertEquals(20, points)
                assertEquals(Status.OPEN, status)
                assertEquals(1000L, createdAt)
            }

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `getFeed emits empty list when snapshot has no documents`() = runTest {
        val mockQuery: Query = mockk()
        val mockRegistration: ListenerRegistration = mockk(relaxed = true)
        val listenerSlot = slot<EventListener<QuerySnapshot>>()

        every { mockCollection.orderBy("createdAt", Query.Direction.DESCENDING) } returns mockQuery
        every { mockQuery.limit(100) } returns mockQuery
        every { mockQuery.addSnapshotListener(capture(listenerSlot)) } returns mockRegistration

        val mockSnapshot: QuerySnapshot = mockk()
        every { mockSnapshot.documents } returns emptyList()

        repository.getFeed().test {
            listenerSlot.captured.onEvent(mockSnapshot, null)
            val result = awaitItem()
            assertEquals(0, result.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `getFeed falls back to Firestore document id when payload id is missing`() = runTest {
        val mockQuery: Query = mockk()
        val mockRegistration: ListenerRegistration = mockk(relaxed = true)
        val listenerSlot = slot<EventListener<QuerySnapshot>>()

        every { mockCollection.orderBy("createdAt", Query.Direction.DESCENDING) } returns mockQuery
        every { mockQuery.limit(100) } returns mockQuery
        every { mockQuery.addSnapshotListener(capture(listenerSlot)) } returns mockRegistration

        val mockSnapshot: QuerySnapshot = mockk()
        val mockDoc: DocumentSnapshot = mockk()

        every { mockSnapshot.documents } returns listOf(mockDoc)
        every { mockDoc.getString("id") } returns null
        every { mockDoc.id } returns "report-doc-id"
        every { mockDoc.getString("userId") } returns "user-1"
        every { mockDoc.getDouble("lat") } returns 48.8566
        every { mockDoc.getDouble("lng") } returns 2.3522
        every { mockDoc.getString("imageUrl") } returns "https://example.com/photo.jpg"
        every { mockDoc.getString("description") } returns "Trash pile"
        every { mockDoc.getString("severity") } returns "HIGH"
        every { mockDoc.getLong("points") } returns 20L
        every { mockDoc.getString("status") } returns "OPEN"
        every { mockDoc.getLong("createdAt") } returns 1000L
        every { mockDoc.getString("cleanImageUrl") } returns ""
        every { mockDoc.getString("cleanedByUserId") } returns ""

        repository.getFeed().test {
            listenerSlot.captured.onEvent(mockSnapshot, null)

            assertEquals("report-doc-id", awaitItem().single().id)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `getFeed signs in anonymously before attaching reports on fresh install`() = runTest {
        every { auth.currentUser } returns null

        repository.getFeed().test {
            assertEquals(emptyList<com.coderystack.terrae.data.model.TrashReport>(), awaitItem())
            verify(exactly = 1) { auth.signInAnonymously() }
            cancelAndIgnoreRemainingEvents()
        }
    }

    // --- submitReport ---

    @Test
    fun `submitReport writes correct Firestore document`() = runTest {
        // Use relaxed StorageReference mocks — avoids mocking downloadUrl which is not
        // interceptable via every{} due to Firebase SDK internals in JVM unit tests.
        // Any Task.await() call not specifically overridden returns a relaxed mock;
        // the upload task result is discarded in production code, and the downloadUrl
        // result.toString() just needs to return some string (imageUrl is stored but not
        // critical to assert here — we assert the other Firestore document fields).
        val mockStorageRef = mockk<StorageReference>(relaxed = true)
        val mockChildRef = mockk<StorageReference>(relaxed = true)
        val mockSetTask = mockk<Task<Void?>>()

        every { storage.reference } returns mockStorageRef
        every { mockStorageRef.child(any()) } returns mockChildRef
        // Default stub for all Task.await() calls (upload + downloadUrl tasks)
        // Must return a Uri so Kotlin's checkcast on downloadUrl.await().toString() succeeds.
        // The upload task result is discarded so returning Uri there is harmless.
        coEvery { any<Task<Any?>>().await() } returns mockk<Uri>(relaxed = true)
        // Override for the Firestore set task
        every { mockDocRef.set(any<Map<String, Any>>()) } returns mockSetTask
        coEvery { mockSetTask.await() } returns null

        val report = repository.submitReport(
            mockk(relaxed = true),
            51.5074, -0.1278,
            ScanResult(Severity.MEDIUM, "Scattered litter", 0.9f)
        )

        val docSlot = slot<Map<String, Any>>()
        verify { mockDocRef.set(capture(docSlot)) }
        val doc = docSlot.captured

        assertEquals(report.id, doc["id"])
        assertEquals("test-user-id", doc["userId"])
        assertEquals(51.5074, doc["lat"])
        assertEquals(-0.1278, doc["lng"])
        assertEquals("Scattered litter", doc["description"])
        assertEquals("MEDIUM", doc["severity"])
        assertEquals(ReportPoints.MEDIUM, doc["points"])
        assertEquals("OPEN", doc["status"])

        assertEquals(Severity.MEDIUM, report.severity)
        assertEquals(ReportPoints.MEDIUM, report.points)
        assertEquals(Status.OPEN, report.status)
        assertEquals("test-user-id", report.userId)
        assertEquals(51.5074, report.lat, 0.0001)
        assertEquals(-0.1278, report.lng, 0.0001)
    }

    @Test
    fun `submitReport computes correct points for each severity level`() = runTest {
        val mockStorageRef = mockk<StorageReference>(relaxed = true)
        val mockChildRef = mockk<StorageReference>(relaxed = true)
        val mockSetTask = mockk<Task<Void?>>()

        every { storage.reference } returns mockStorageRef
        every { mockStorageRef.child(any()) } returns mockChildRef
        coEvery { any<Task<Any?>>().await() } returns mockk<Uri>(relaxed = true)
        every { mockDocRef.set(any<Map<String, Any>>()) } returns mockSetTask
        coEvery { mockSetTask.await() } returns null

        val bitmap = mockk<Bitmap>(relaxed = true)

        val low = repository.submitReport(bitmap, 0.0, 0.0, ScanResult(Severity.LOW, "", 0f))
        assertEquals(ReportPoints.LOW, low.points)

        val medium = repository.submitReport(bitmap, 0.0, 0.0, ScanResult(Severity.MEDIUM, "", 0f))
        assertEquals(ReportPoints.MEDIUM, medium.points)

        val high = repository.submitReport(bitmap, 0.0, 0.0, ScanResult(Severity.HIGH, "", 0f))
        assertEquals(ReportPoints.HIGH, high.points)
    }
}
