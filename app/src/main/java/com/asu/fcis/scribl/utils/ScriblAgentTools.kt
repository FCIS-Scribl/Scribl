package com.asu.fcis.scribl.utils

import android.content.Context
import com.asu.fcis.scribl.data.NoteEntity
import com.asu.fcis.scribl.data.ScriblDatabase
import java.text.SimpleDateFormat
import java.util.Locale

data class AgentToolResult<T>(
    val success: Boolean,
    val message: String,
    val data: T? = null
)

data class NoteDto(
    val noteId: Int,
    val title: String,
    val content: String,
    val categoryId: Int?,
    val createdAt: String,
    val updatedAt: String,
    val isPinned: Boolean,
    val isArchived: Boolean
)

data class NoteSummaryDto(
    val noteId: Int,
    val title: String,
    val content: String
)

class ScriblAgentTools(context: Context) {
    private val database = ScriblDatabase.getDatabase(context)
    private val noteDao = database.noteDao()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    private fun NoteEntity.toDto() = NoteDto(
        noteId = id,
        title = title,
        content = content,
        categoryId = category_id,
        createdAt = dateFormat.format(created_at),
        updatedAt = dateFormat.format(updated_at),
        isPinned = is_pinned,
        isArchived = is_archived
    )


     /**Search for notes containing the query in title or content.*/

    suspend fun searchNotes(query: String): AgentToolResult<List<NoteDto>> {
        if (query.isBlank()) {
            return AgentToolResult(
                success = false,
                message = "Search query cannot be blank.",
                data = emptyList()
            )
        }
        return try {
            val notes = noteDao.searchNotesList(query.trim())
            val dtos = notes.map { it.toDto() }
            if (dtos.isEmpty()) {
                AgentToolResult(
                    success = true,
                    message = "No notes found matching query: '$query'.",
                    data = emptyList()
                )
            } else {
                AgentToolResult(
                    success = true,
                    message = "Successfully found ${dtos.size} notes matching query: '$query'.",
                    data = dtos
                )
            }
        } catch (e: Exception) {
            AgentToolResult(
                success = false,
                message = "Error searching notes: ${e.localizedMessage}",
                data = null
            )
        }
    }

    /**Return recent notes first, ordered by creation date descending.*/
    suspend fun getRecentNotes(limit: Int): AgentToolResult<List<NoteDto>> {
        val validLimit = if (limit <= 0) 10 else limit
        return try {
            val notes = noteDao.getRecentNotesList(validLimit)
            val dtos = notes.map { it.toDto() }
            AgentToolResult(
                success = true,
                message = "Successfully retrieved ${dtos.size} recent notes (limit: $validLimit).",
                data = dtos
            )
        } catch (e: Exception) {
            AgentToolResult(
                success = false,
                message = "Error retrieving recent notes: ${e.localizedMessage}",
                data = null
            )
        }
    }

    /**
     Fetch notes belonging to the specified category from Room for summarization.
     */
    suspend fun getNotesForSummary(categoryId: Int): AgentToolResult<List<NoteSummaryDto>> {
        return try {
            val notes = noteDao.getNotesByCategoryList(categoryId)
            val dtos = notes.map {
                NoteSummaryDto(
                    noteId = it.id,
                    title = it.title,
                    content = it.content
                )
            }
            if (dtos.isEmpty()) {
                AgentToolResult(
                    success = true,
                    message = "No notes found for category ID $categoryId.",
                    data = emptyList()
                )
            } else {
                AgentToolResult(
                    success = true,
                    message = "Successfully retrieved ${dtos.size} notes for summary (category ID $categoryId).",
                    data = dtos
                )
            }
        } catch (e: Exception) {
            AgentToolResult(
                success = false,
                message = "Error retrieving notes for summary: ${e.localizedMessage}",
                data = null
            )
        }
    }
}
