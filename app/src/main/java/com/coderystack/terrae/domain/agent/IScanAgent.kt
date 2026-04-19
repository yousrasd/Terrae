package com.coderystack.terrae.domain.agent

import android.graphics.Bitmap
import com.coderystack.terrae.data.model.ScanResult

interface IScanAgent {
    suspend fun scan(bitmap: Bitmap): ScanResult
}
