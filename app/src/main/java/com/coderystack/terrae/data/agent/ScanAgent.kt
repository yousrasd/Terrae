package com.coderystack.terrae.data.agent

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import com.coderystack.terrae.BuildConfig
import com.coderystack.terrae.data.model.ScanResult
import com.coderystack.terrae.data.model.Severity
import com.coderystack.terrae.domain.agent.IScanAgent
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
class ScanAgent @Inject constructor(
    @ApplicationContext private val context: Context
) : IScanAgent {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val apiKey = BuildConfig.GEMINI_API_KEY
    private val endpoint =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"

    override suspend fun scan(bitmap: Bitmap): ScanResult = withContext(Dispatchers.IO) {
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
                    android.util.Log.e("ScanAgent", "Gemini HTTP ${response.code}: $body")
                    return@withContext FALLBACK
                }
                response.body?.string() ?: return@withContext FALLBACK
            }

            parseResponse(responseBody).also {
                android.util.Log.d("ScanAgent", "Response body: $responseBody")
                android.util.Log.d("ScanAgent", "Parsed result: severity=${it.severity} desc=${it.description}")
            }
        } catch (e: Exception) {
            android.util.Log.e("ScanAgent", "Gemini call failed", e)
            FALLBACK
        }
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }

    private fun buildRequestJson(base64Image: String): String =
        """{"contents":[{"parts":[{"inline_data":{"mime_type":"image/jpeg","data":"$base64Image"}},{"text":"Analyze this image for trash/litter. Respond with JSON only: {\"severity\": \"LOW|MEDIUM|HIGH\", \"description\": \"...\", \"confidence\": 0.0-1.0}. severity LOW = 1-2 pieces of litter or very minor mess, MEDIUM = several items or a noticeable accumulation of trash, HIGH = a significant trash pile, scattered bags, or any hazardous/bulky waste."}]}]}"""

    companion object {
        private const val FALLBACK_DESCRIPTION = "Unable to analyze image"
        val FALLBACK = ScanResult(Severity.MEDIUM, FALLBACK_DESCRIPTION, 0.5f)

        internal fun parseResponse(responseBody: String): ScanResult = try {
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
            val severity = Severity.valueOf(json.getString("severity"))
            val description = json.getString("description")
            val confidence = json.getDouble("confidence").toFloat()

            ScanResult(severity, description, confidence)
        } catch (e: Exception) {
            android.util.Log.e("ScanAgent", "parseResponse failed. Body: $responseBody", e)
            FALLBACK
        }
    }
}
