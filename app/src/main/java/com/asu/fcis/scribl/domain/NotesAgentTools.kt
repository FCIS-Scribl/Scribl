package com.asu.fcis.scribl.domain

import kotlinx.coroutines.CancellationException

class NotesAgentTools(
    private val repository: NoteRepository
) {

    suspend fun searchNotes(query: String): AgentToolResult<List<NoteDto>> {
        if (query.isBlank()) {
            return AgentToolResult.Error("Query cannot be empty")
        }
        return try {
            AgentToolResult.Success(repository.search(query.trim()))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AgentToolResult.Error("Failed to search notes", error)
        }
    }

    suspend fun getRecentNotes(limit: Int): AgentToolResult<List<NoteDto>> {
        val safeLimit = limit.coerceIn(1, 50)
        return try {
            AgentToolResult.Success(repository.getRecent(safeLimit))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AgentToolResult.Error("Failed to load recent notes", error)
        }
    }

    /**
     * Returns titles and full content of notes in the category.
     * Does not summarize — the agent is expected to summarize the result.
     */
    suspend fun getNotesForSummary(categoryId: Int): AgentToolResult<List<NoteSummaryDto>> {
        if (categoryId <= 0) {
            return AgentToolResult.Error("Invalid categoryId")
        }
        return try {
            val notes = repository.getByCategory(categoryId)
            if (notes.isEmpty()) {
                AgentToolResult.Error("No notes found in category $categoryId")
            } else {
                AgentToolResult.Success(notes)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AgentToolResult.Error("Failed to load notes for category $categoryId", error)
        }
    }
}
