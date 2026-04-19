package com.coderystack.terrae.domain.agent

import android.graphics.Bitmap
import com.coderystack.terrae.data.model.CleanVerificationResult

interface ICleanAgent {
    suspend fun verify(bitmap: Bitmap): CleanVerificationResult
}
