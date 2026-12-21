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
    val content: String,
    val categoryName: String
)

class ScriblAgentTools(context: Context) {
    private val database = ScriblDatabase.getDatabase(context)
    private val noteDao = database.noteDao()
    private val categoryDao = database.categoryDao()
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


    suspend fun searchNotes(query: String, categoryId: Int? = null): AgentToolResult<List<NoteDto>> {
        if (query.isBlank() && categoryId == null) {
            return AgentToolResult(
                success = false,
                message = "Search query or category filter cannot be blank.",
                data = emptyList()
            )
        }
        return try {
            val notes = noteDao.searchNotesWithCategoryList(query.trim(), categoryId)
            val dtos = notes.map { it.toDto() }
            if (dtos.isEmpty()) {
                AgentToolResult(
                    success = true,
                    message = "No notes found matching your search.",
                    data = emptyList()
                )
            } else {
                AgentToolResult(
                    success = true,
                    message = "Successfully found ${dtos.size} matching notes.",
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


    suspend fun getRecentNotes(limit: Int = 10): AgentToolResult<List<NoteDto>> {
        val validLimit = if (limit <= 0) 10 else limit
        return try {
            val notes = noteDao.getRecentNotesList(validLimit)
            val dtos = notes.map { it.toDto() }
            AgentToolResult(
                success = true,
                message = "Successfully retrieved ${dtos.size} recent notes.",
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


    suspend fun getNotesForSummary(categoryName: String): AgentToolResult<List<NoteSummaryDto>> {
        if (categoryName.isBlank()) {
            return AgentToolResult(
                success = false,
                message = "Please specify which category name you would like to summarize.",
                data = emptyList()
            )
        }
        return try {
            val categories = categoryDao.getAllCategoriesList()
            val trimmedName = categoryName.trim()
            val matchingCategories = categories.filter {
                it.name.equals(trimmedName, ignoreCase = true) || it.name.contains(trimmedName, ignoreCase = true)
            }

            if (matchingCategories.isEmpty()) {
                return AgentToolResult(
                    success = false,
                    message = "No category matching '$trimmedName' was found. Available categories: ${categories.joinToString { it.name }}",
                    data = emptyList()
                )
            }

            if (matchingCategories.size > 1) {
                return AgentToolResult(
                    success = false,
                    message = "Multiple categories match '$trimmedName': ${matchingCategories.joinToString { it.name }}. Please clarify which one you mean.",
                    data = emptyList()
                )
            }

            val category = matchingCategories.first()
            val notes = noteDao.getNotesByCategoryList(category.id)
            val dtos = notes.map {
                NoteSummaryDto(
                    noteId = it.id,
                    title = it.title,
                    content = it.content,
                    categoryName = category.name
                )
            }

            if (dtos.isEmpty()) {
                AgentToolResult(
                    success = true,
                    message = "No notes found in category '${category.name}'.",
                    data = emptyList()
                )
            } else {
                AgentToolResult(
                    success = true,
                    message = "Successfully retrieved ${dtos.size} notes for category '${category.name}'.",
                    data = dtos
                )
            }
        } catch (e: Exception) {
            AgentToolResult(
                success = false,
                message = "Error resolving category summary: ${e.localizedMessage}",
                data = null
            )
        }
    }
}
