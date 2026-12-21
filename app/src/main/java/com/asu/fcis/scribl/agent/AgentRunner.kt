package com.asu.fcis.scribl.agent

import com.asu.fcis.scribl.data.GeminiInteractionsClient
import org.json.JSONArray
import org.json.JSONObject

class AgentRunner(
    private val gemini: GeminiInteractionsClient,
    private val tools: NotesToolRegistry
) {
    suspend fun run(userMessage: String): String {
        require(userMessage.isNotBlank()) { "Message cannot be empty" }

        var interactionId: String? = null
        var input: Any = userMessage

        repeat(MAX_TOOL_ROUNDS) {
            val response = gemini.createInteraction(
                input = input,
                tools = tools.declarations,
                previousInteractionId = interactionId
            )
            interactionId = response.optString("id").takeIf(String::isNotBlank)

            val outputs = response.optJSONArray("steps")
                ?: response.optJSONArray("outputs")
                ?: return response.optString("output_text").ifBlank { "No response from Gemini" }
            val functionResults = mutableListOf<Map<String, Any>>()

            for (index in 0 until outputs.length()) {
                val output = outputs.optJSONObject(index) ?: continue
                if (output.optString("type") != "function_call") continue

                val name = output.optString("name")
                val callId = output.optString("id")
                if (name.isBlank() || callId.isBlank()) {
                    throw IllegalStateException("Gemini returned a malformed function call")
                }

                val args = output.optJSONObject("arguments")
                    ?: output.optString("arguments").takeIf(String::isNotBlank)
                        ?.let(::JSONObject)
                    ?: JSONObject()
                functionResults += mapOf(
                    "type" to "function_result",
                    "name" to name,
                    "call_id" to callId,
                    "result" to listOf(
                        mapOf(
                            "type" to "text",
                            "text" to serializeResult(tools.execute(name, args))
                        )
                    )
                )
            }

            if (functionResults.isNotEmpty()) {
                input = functionResults
                return@repeat
            }

            return response.optString("output_text").takeIf(String::isNotBlank)
                ?: outputs.firstText()
                ?: "Gemini returned no text response"
        }

        return "Maximum tool-call rounds reached"
    }

    private fun JSONArray.firstText(): String? {
        for (index in 0 until length()) {
            val output = optJSONObject(index) ?: continue
            val content = if (output.optString("type") == "model_output") {
                output.optJSONArray("content")
            } else {
                JSONArray().put(output)
            }
            for (contentIndex in 0 until (content?.length() ?: 0)) {
                val item = content?.optJSONObject(contentIndex) ?: continue
                if (item.optString("type") == "text") {
                    item.optString("text").takeIf(String::isNotBlank)?.let { return it }
                }
            }
        }
        return null
    }

    private fun serializeResult(result: Any): String {
        val wrapper = JSONObject().put("result", result).toString()
        return JSONObject(wrapper).get("result").toString()
    }

    private companion object {
        const val MAX_TOOL_ROUNDS = 5
    }
}