package com.asu.fcis.scribl.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class GeminiInteractionsClient(
    private val apiKey: String,
    private val client: OkHttpClient = OkHttpClient()
) {
    private val endpoint = "https://generativelanguage.googleapis.com/v1beta/interactions"
    private val model = "gemini-3.5-flash-lite"

    suspend fun createInteraction(
        input: Any,
        tools: List<Map<String, Any>>? = null,
        previousInteractionId: String? = null
    ): JSONObject = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "Set the GEMINI_API_KEY Gradle property to use the notes agent" }

        val body = JSONObject().apply {
            put("model", model)
            put("input", input)
            tools?.let { put("tools", JSONArray(it)) }
            previousInteractionId?.let { put("previous_interaction_id", it) }
        }

        val request = Request.Builder()
            .url(endpoint)
            .addHeader("Content-Type", "application/json")
            .addHeader("x-goog-api-key", apiKey)
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val responseBody = response.body?.string().orEmpty()
                throw IllegalStateException("Gemini request failed (${response.code}): $responseBody")
            }
            val responseBody = response.body?.string()
                ?: throw IllegalStateException("Gemini returned an empty response body")
            JSONObject(responseBody)
        }
    }
}
