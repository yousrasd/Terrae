package com.coderystack.terrae.domain.repository

import android.graphics.Bitmap
import com.coderystack.terrae.data.model.ScanResult
import com.coderystack.terrae.data.model.TrashReport
import kotlinx.coroutines.flow.Flow

interface ITrashRepository {
    suspend fun submitReport(bitmap: Bitmap, lat: Double, lng: Double, scanResult: ScanResult): TrashReport
    fun getFeed(): Flow<List<TrashReport>>
    suspend fun markCleaned(reportId: String, cleanImageUrl: String = "", cleanedByUserId: String = "")
}
