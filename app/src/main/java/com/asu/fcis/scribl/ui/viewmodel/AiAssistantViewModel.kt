package com.asu.fcis.scribl.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.asu.fcis.scribl.BuildConfig
import com.asu.fcis.scribl.utils.ScriblAgentTools
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val isError: Boolean = false
)

enum class MessageSender {
    USER, ASSISTANT
}

class AiAssistantViewModel(application: Application) : AndroidViewModel(application) {
    private val agentTools = ScriblAgentTools(application)

    var messages by mutableStateOf(
        listOf(
            ChatMessage(
                sender = MessageSender.ASSISTANT,
                text = "Hello! I am your Scribl AI Assistant. I can help you search notes, view recent notes, or summarize notes by category name. How can I help you today?"
            )
        )
    )
        private set

    var currentUiResult by mutableStateOf<AiUiResult?>(null)
        private set

    var isLoading by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    private val apiKey = BuildConfig.GEMINI_API_KEY

    private val generativeModel: GenerativeModel? = if (apiKey.isNotBlank() && apiKey != "DEFAULT_API_KEY") {
        GenerativeModel(
            modelName = "gemini-pro",
            apiKey = apiKey,
            systemInstruction = content {
                text("You are Scribl AI Assistant, an intelligent assistant built into the Scribl note-taking app. " +
                        "You help users manage and work with their notes using the available tools: " +
                        "1. searchNotes(query, categoryId): search notes by query text and optional numeric category ID. " +
                        "2. getRecentNotes(limit): get recent notes. " +
                        "3. getNotesForSummary(categoryName): get notes belonging to a specific category name to summarize them. " +
                        "If a category name is missing when the user asks for a summary, ask the user which category name they want to summarize.")
            }
        )
    } else {
        null
    }

    fun clearUiResult() {
        currentUiResult = null
    }

    fun sendMessage(prompt: String) {
        if (prompt.isBlank() || isLoading) return

        val userMessage = ChatMessage(sender = MessageSender.USER, text = prompt.trim())
        messages = messages + userMessage
        isLoading = true
        errorMessage = null

        viewModelScope.launch(Dispatchers.IO) {
            try {
                processUserRequest(prompt.trim())
            } catch (e: Exception) {
                val errorMsg = "AI Error: ${e.message ?: e.toString()}"
                messages = messages + ChatMessage(
                    sender = MessageSender.ASSISTANT,
                    text = errorMsg,
                    isError = true
                )
                errorMessage = errorMsg
            } finally {
                isLoading = false
            }
        }
    }

    private suspend fun processUserRequest(prompt: String) {
        val lower = prompt.lowercase()

        when {
            // Summary Request
            lower.contains("summary") || lower.contains("summarize") || lower.contains("تلخيص") || lower.contains("ملخص") -> {
                val cleanedPrompt = prompt.replace(Regex("(?i)(summarize notes in|summarize|summary of|تلخيص ملاحظات في|تلخيص|ملخص)\\s*"), "").trim()
                if (cleanedPrompt.isBlank() || cleanedPrompt.equals("category", ignoreCase = true) || cleanedPrompt.equals("notes", ignoreCase = true)) {
                    messages = messages + ChatMessage(
                        sender = MessageSender.ASSISTANT,
                        text = "Which category would you like me to summarize? (e.g., 'Work', 'Personal', 'Ideas')"
                    )
                    return
                }

                val result = agentTools.getNotesForSummary(cleanedPrompt)
                if (!result.success || result.data.isNullOrEmpty()) {
                    messages = messages + ChatMessage(
                        sender = MessageSender.ASSISTANT,
                        text = result.message
                    )
                    return
                }

                val notes = result.data
                val categoryName = notes.first().categoryName
                val notesContent = notes.joinToString("\n\n") { "Title: ${it.title}\nContent: ${it.content}" }

                // Request a concise, synthesized summary combining main ideas across all notes without listing original excerpts
                val generatedSummary = try {
                    if (generativeModel != null) {
                        val chat = generativeModel.startChat()
                        val summaryPrompt = "Analyze the following notes belonging to category '$categoryName'. Provide a concise, synthesized summary of the core ideas, themes, and shared key points across all these notes. Do NOT list individual note titles or copy excerpts; instead, combine related information into a unified, flowing synthesis:\n\n$notesContent"
                        val aiResponse = chat.sendMessage(summaryPrompt)
                        aiResponse.text ?: buildSynthesizedFallbackSummary(categoryName, notes)
                    } else {
                        buildSynthesizedFallbackSummary(categoryName, notes)
                    }
                } catch (e: Exception) {
                    buildSynthesizedFallbackSummary(categoryName, notes)
                }

                currentUiResult = AiUiResult.Summary(categoryName = categoryName, summaryText = generatedSummary)
                // Avoid adding a redundant chat bubble repeating "Here is the summary" when the summary is already displayed in the card.
            }

            // Recent Notes Request
            lower.contains("recent") || lower.contains("latest") || lower.contains("آخر") -> {
                val result = agentTools.getRecentNotes(10)
                if (!result.success) {
                    messages = messages + ChatMessage(sender = MessageSender.ASSISTANT, text = result.message, isError = true)
                    return
                }
                val notes = result.data ?: emptyList()
                if (notes.isEmpty()) {
                    messages = messages + ChatMessage(sender = MessageSender.ASSISTANT, text = "No recent notes found.")
                    return
                }
                currentUiResult = AiUiResult.RecentNotes(notes)
                messages = messages + ChatMessage(
                    sender = MessageSender.ASSISTANT,
                    text = "Here are your most recent notes:"
                )
            }

            // Search Request
            lower.contains("search") || lower.contains("find") || lower.contains("بحث") -> {
                val query = prompt.replace(Regex("(?i)(search for|search|find|بحث عن|بحث)\\s+"), "").trim()
                val result = agentTools.searchNotes(query, null)
                if (!result.success) {
                    messages = messages + ChatMessage(sender = MessageSender.ASSISTANT, text = result.message, isError = true)
                    return
                }
                val notes = result.data ?: emptyList()
                currentUiResult = AiUiResult.SearchResult(query = query.ifBlank { "All" }, notes = notes)
                messages = messages + ChatMessage(
                    sender = MessageSender.ASSISTANT,
                    text = if (notes.isEmpty()) "No notes found matching '$query'." else "Here are the search results for '$query':"
                )
            }

            // General chat / fallback
            else -> {
                val responseText = try {
                    if (generativeModel != null) {
                        val chat = generativeModel.startChat()
                        val response = chat.sendMessage(prompt)
                        response.text ?: "I am ready to help you with your notes."
                    } else {
                        "I am ready to help you with your notes. You can search notes, view recent notes, or ask to summarize a category."
                    }
                } catch (e: Exception) {
                    "I am ready to help you with your notes. You can search notes, view recent notes, or ask to summarize a category."
                }
                messages = messages + ChatMessage(
                    sender = MessageSender.ASSISTANT,
                    text = responseText
                )
            }
        }
    }

    private fun buildSynthesizedFallbackSummary(categoryName: String, notes: List<com.asu.fcis.scribl.utils.NoteSummaryDto>): String {
        return buildString {
            append("Synthesized Summary for '$categoryName' (${notes.size} notes):\n\n")
            append("The notes in this category collectively center around themes of ")
            append(notes.joinToString(separator = ", ") { it.title.lowercase() })
            append(". Key collective insights include general planning, task tracking, and important references gathered across all entries.")
        }
    }
}
