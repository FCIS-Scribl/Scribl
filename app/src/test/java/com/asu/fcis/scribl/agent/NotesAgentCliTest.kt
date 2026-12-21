package com.asu.fcis.scribl.agent

import com.asu.fcis.scribl.data.GeminiInteractionsClient
import com.asu.fcis.scribl.domain.NoteDto
import com.asu.fcis.scribl.domain.NoteRepository
import com.asu.fcis.scribl.domain.NoteSummaryDto
import com.asu.fcis.scribl.domain.NotesAgentTools
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class NotesAgentCliTest {
    @Test
    fun agentUsesAllNoteToolsAndReportsTheirResults() = runBlocking {
        assumeTrue(
            "Run manually with -PrunGeminiCliTest=true to make live Gemini requests",
            System.getProperty("runGeminiCliTest") == "true"
        )
        val apiKey = System.getenv("GEMINI_API_KEY")
        require(!apiKey.isNullOrBlank()) {
            "Set GEMINI_API_KEY in the environment to run this live CLI test"
        }

        val repository = RecordingNoteRepository()
        val agent = NotesAgent(
            GeminiInteractionsClient(apiKey),
            NotesAgentTools(repository)
        )

        val response = agent.run(
            "Call searchNotes with query 'milk', getRecentNotes with limit 3, and " +
                "getNotesForSummary with categoryId 1. Use all three tool results and " +
                "include each returned note's exact title and content in your answer."
        )

        println("Notes agent output:\n$response")
        assertFalse("Gemini returned no response", response.isBlank())
        assertEquals("milk", repository.searchQuery)
        assertEquals(3, repository.recentLimit)
        assertEquals(1, repository.summaryCategoryId)
        assertTrue(repository.searchCalls > 0)
        assertTrue(repository.recentCalls > 0)
        assertTrue(repository.summaryCalls > 0)
        listOf(
            "Milk Search Match",
            "Search result content",
            "Recent Note",
            "Recent note content",
            "Summary Source",
            "Summary source content"
        ).forEach { expected ->
            assertTrue(
                "Agent output did not include '$expected': $response",
                response.contains(expected, ignoreCase = true)
            )
        }
    }

    private class RecordingNoteRepository : NoteRepository {
        var searchCalls = 0
        var recentCalls = 0
        var summaryCalls = 0
        var searchQuery: String? = null
        var recentLimit: Int? = null
        var summaryCategoryId: Int? = null

        override suspend fun search(query: String): List<NoteDto> {
            searchCalls++
            searchQuery = query
            return listOf(searchNote)
        }

        override suspend fun getRecent(limit: Int): List<NoteDto> {
            recentCalls++
            recentLimit = limit
            return listOf(recentNote)
        }

        override suspend fun getByCategory(categoryId: Int): List<NoteSummaryDto> {
            summaryCalls++
            summaryCategoryId = categoryId
            return listOf(summaryNote)
        }

        private companion object {
            val searchNote = NoteDto(
                id = 11,
                title = "Milk Search Match",
                content = "Search result content",
                categoryId = 1,
                createdAt = 11L,
                updatedAt = 11L,
                isPinned = false,
                isArchived = false
            )
            val recentNote = NoteDto(
                id = 22,
                title = "Recent Note",
                content = "Recent note content",
                categoryId = 1,
                createdAt = 22L,
                updatedAt = 22L,
                isPinned = false,
                isArchived = false
            )
            val summaryNote = NoteSummaryDto(
                id = 33,
                title = "Summary Source",
                content = "Summary source content"
            )
        }
    }
}
