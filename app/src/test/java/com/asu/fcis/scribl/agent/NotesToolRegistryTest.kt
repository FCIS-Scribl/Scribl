package com.asu.fcis.scribl.agent

import com.asu.fcis.scribl.domain.NoteDto
import com.asu.fcis.scribl.domain.NoteRepository
import com.asu.fcis.scribl.domain.NoteSummaryDto
import com.asu.fcis.scribl.domain.NotesAgentTools
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotesToolRegistryTest {
    @Test
    fun allNoteToolsDispatchAndReturnJsonCompatibleResults() = runBlocking {
        val repository = RecordingNoteRepository()
        val registry = NotesToolRegistry(NotesAgentTools(repository))

        val searchResult = registry.execute(
            "searchNotes",
            JSONObject().put("query", " milk ")
        ) as List<*>
        val recentResult = registry.execute(
            "getRecentNotes",
            JSONObject().put("limit", 3)
        ) as List<*>
        val summaryResult = registry.execute(
            "getNotesForSummary",
            JSONObject().put("categoryId", 1)
        ) as List<*>

        assertEquals("milk", repository.searchQuery)
        assertEquals(3, repository.recentLimit)
        assertEquals(1, repository.summaryCategoryId)
        assertEquals(1, searchResult.size)
        assertEquals(1, recentResult.size)
        assertEquals(1, summaryResult.size)
        assertTrue(JSONObject(mapOf("result" to searchResult)).has("result"))
        assertTrue(JSONObject(mapOf("result" to summaryResult)).has("result"))
    }

    private class RecordingNoteRepository : NoteRepository {
        var searchQuery: String? = null
        var recentLimit: Int? = null
        var summaryCategoryId: Int? = null

        override suspend fun search(query: String): List<NoteDto> {
            searchQuery = query
            return listOf(note)
        }

        override suspend fun getRecent(limit: Int): List<NoteDto> {
            recentLimit = limit
            return listOf(note)
        }

        override suspend fun getByCategory(categoryId: Int): List<NoteSummaryDto> {
            summaryCategoryId = categoryId
            return listOf(NoteSummaryDto(note.id, note.title, note.content))
        }

        private companion object {
            val note = NoteDto(
                id = 1,
                title = "Milk",
                content = "Buy milk",
                categoryId = 1,
                createdAt = 1L,
                updatedAt = 2L,
                isPinned = false,
                isArchived = false
            )
        }
    }
}
