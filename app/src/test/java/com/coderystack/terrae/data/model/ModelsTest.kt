package com.coderystack.terrae.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ModelsTest {

    @Test
    fun `TrashReport has correct default values`() {
        val report = TrashReport()
        assertEquals("", report.id)
        assertEquals("", report.userId)
        assertEquals(0.0, report.lat, 0.0)
        assertEquals(0.0, report.lng, 0.0)
        assertEquals("", report.imageUrl)
        assertEquals("", report.description)
        assertEquals(Severity.LOW, report.severity)
        assertEquals(0, report.points)
        assertEquals(Status.OPEN, report.status)
        assertEquals(0L, report.createdAt)
    }

    @Test
    fun `UserProfile has correct default values`() {
        val profile = UserProfile()
        assertEquals("", profile.userId)
        assertEquals(0, profile.totalPoints)
        assertEquals(0, profile.reportCount)
        assertEquals(0, profile.cleanCount)
        assertEquals(emptyList<String>(), profile.badges)
    }

    @Test
    fun `ReportPoints constants are correct`() {
        assertEquals(5, ReportPoints.LOW)
        assertEquals(10, ReportPoints.MEDIUM)
        assertEquals(20, ReportPoints.HIGH)
    }

    @Test
    fun `CleanPoints constants are correct`() {
        assertEquals(10, CleanPoints.LOW)
        assertEquals(25, CleanPoints.MEDIUM)
        assertEquals(50, CleanPoints.HIGH)
    }

    @Test
    fun `ScanResult holds provided values`() {
        val result = ScanResult(severity = Severity.HIGH, description = "Lots of trash", confidence = 0.95f)
        assertEquals(Severity.HIGH, result.severity)
        assertEquals("Lots of trash", result.description)
        assertEquals(0.95f, result.confidence, 0.001f)
    }
}
