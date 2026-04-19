package com.coderystack.terrae.data.agent

import com.coderystack.terrae.data.model.Severity
import org.junit.Assert.assertEquals
import org.junit.Test

class ScanAgentTest {

    @Test
    fun `parseResponse with valid Gemini response returns correct ScanResult`() {
        val responseBody = """
            {
              "candidates": [{
                "content": {
                  "parts": [{
                    "text": "{\"severity\": \"HIGH\", \"description\": \"Large illegal dump\", \"confidence\": 0.9}"
                  }]
                }
              }]
            }
        """.trimIndent()

        val result = ScanAgent.parseResponse(responseBody)

        assertEquals(Severity.HIGH, result.severity)
        assertEquals("Large illegal dump", result.description)
        assertEquals(0.9f, result.confidence, 0.001f)
    }

    @Test
    fun `parseResponse with markdown code fences returns correct ScanResult`() {
        val innerJson = "{\\\"severity\\\": \\\"LOW\\\", \\\"description\\\": \\\"Minor litter\\\", \\\"confidence\\\": 0.7}"
        val responseBody = """
            {
              "candidates": [{
                "content": {
                  "parts": [{
                    "text": "```json\n{\"severity\": \"LOW\", \"description\": \"Minor litter\", \"confidence\": 0.7}\n```"
                  }]
                }
              }]
            }
        """.trimIndent()

        val result = ScanAgent.parseResponse(responseBody)

        assertEquals(Severity.LOW, result.severity)
        assertEquals("Minor litter", result.description)
        assertEquals(0.7f, result.confidence, 0.001f)
    }

    @Test
    fun `parseResponse with malformed JSON returns MEDIUM fallback`() {
        val result = ScanAgent.parseResponse("this is not valid json at all")

        assertEquals(ScanAgent.FALLBACK.severity, result.severity)
        assertEquals(ScanAgent.FALLBACK.description, result.description)
        assertEquals(ScanAgent.FALLBACK.confidence, result.confidence, 0.001f)
    }

    @Test
    fun `parseResponse with missing candidates field returns MEDIUM fallback`() {
        val result = ScanAgent.parseResponse("""{"status": "error"}""")

        assertEquals(Severity.MEDIUM, result.severity)
        assertEquals("Unable to analyze image", result.description)
    }

    @Test
    fun `parseResponse with MEDIUM severity returns correct result`() {
        val responseBody = """
            {
              "candidates": [{
                "content": {
                  "parts": [{
                    "text": "{\"severity\": \"MEDIUM\", \"description\": \"Moderate trash pile\", \"confidence\": 0.75}"
                  }]
                }
              }]
            }
        """.trimIndent()

        val result = ScanAgent.parseResponse(responseBody)

        assertEquals(Severity.MEDIUM, result.severity)
        assertEquals("Moderate trash pile", result.description)
        assertEquals(0.75f, result.confidence, 0.001f)
    }
}
