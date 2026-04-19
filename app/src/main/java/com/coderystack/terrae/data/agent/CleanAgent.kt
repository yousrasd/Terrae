package com.coderystack.terrae.data.agent

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import com.coderystack.terrae.BuildConfig
import com.coderystack.terrae.data.model.CleanVerificationResult
import com.coderystack.terrae.domain.agent.ICleanAgent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CleanAgent @Inject constructor(
    @ApplicationContext private val context: Context
) : ICleanAgent {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val apiKey = BuildConfig.GEMINI_API_KEY
    private val endpoint =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"

    override suspend fun verify(bitmap: Bitmap): CleanVerificationResult = withContext(Dispatchers.IO) {
        try {
            val base64Image = bitmapToBase64(bitmap)
            val json = buildRequestJson(base64Image)
            val request = Request.Builder()
                .url(endpoint)
                .post(json.toRequestBody("application/json".toMediaType()))
                .build()

            val responseBody = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val body = response.body?.string() ?: ""
                    android.util.Log.e("CleanAgent", "Gemini HTTP ${response.code}: $body")
                    return@withContext FALLBACK
                }
                response.body?.string() ?: return@withContext FALLBACK
            }

            parseResponse(responseBody).also {
                android.util.Log.d("CleanAgent", "Parsed result: isClean=${it.isClean} confidence=${it.confidence}")
            }
        } catch (e: Exception) {
            android.util.Log.e("CleanAgent", "Gemini call failed", e)
            FALLBACK
        }
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }

    private fun buildRequestJson(base64Image: String): String =
        """{"contents":[{"parts":[{"inline_data":{"mime_type":"image/jpeg","data":"$base64Image"}},{"text":"Analyze this image and determine if the area has been cleaned of trash/litter. Respond with JSON only: {\"isClean\": true|false, \"confidence\": 0.0-1.0, \"reason\": \"...\"}. isClean=true if the area appears clean with no significant trash visible. isClean=false if trash is still present."}]}]}"""

    companion object {
        private val FALLBACK = CleanVerificationResult(isClean = false, confidence = 0f, reason = "Unable to verify")

        internal fun parseResponse(responseBody: String): CleanVerificationResult = try {
            val root = JSONObject(responseBody)
            val text = root
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")

            val cleanJson = text
                .trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val json = JSONObject(cleanJson)
            val confidence = json.getDouble("confidence").toFloat()
            val reason = json.getString("reason")
            val isClean = json.getBoolean("isClean") && confidence >= 0.6f
            CleanVerificationResult(isClean = isClean, confidence = confidence, reason = reason)
        } catch (e: Exception) {
            android.util.Log.e("CleanAgent", "parseResponse failed. Body: $responseBody", e)
            FALLBACK
        }
    }
}
