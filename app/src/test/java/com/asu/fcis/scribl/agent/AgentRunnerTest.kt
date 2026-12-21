package com.asu.fcis.scribl.agent

import com.asu.fcis.scribl.data.GeminiInteractionsClient
import com.asu.fcis.scribl.domain.NoteDto
import com.asu.fcis.scribl.domain.NoteRepository
import com.asu.fcis.scribl.domain.NoteSummaryDto
import com.asu.fcis.scribl.domain.NotesAgentTools
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

class AgentRunnerTest {
    @Test
    fun executesFunctionCallAndSendsJsonResultToGemini() = runBlocking {
        val requests = CopyOnWriteArrayList<JSONObject>()
        val responses = listOf(
            """{"id":"interaction-1","steps":[{"type":"function_call","id":"call-1","name":"searchNotes","arguments":{"query":"milk"}}]}""",
            """{"id":"interaction-2","output_text":"Found a matching note."}"""
        )
        val httpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val requestBody = Buffer()
                chain.request().body!!.writeTo(requestBody)
                requests += JSONObject(requestBody.readUtf8())
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(responses[requests.lastIndex].toResponseBody())
                    .build()
            }
            .build()

        val agent = NotesAgent(
            GeminiInteractionsClient("test-key", httpClient),
            NotesAgentTools(FakeNoteRepository())
        )

        assertEquals("Found a matching note.", agent.run("Find milk"))
        assertEquals(2, requests.size)
        assertEquals("interaction-1", requests[1].getString("previous_interaction_id"))
        val results = requests[1].getJSONArray("input")
        val functionResult = results.getJSONObject(0)
        assertEquals("call-1", functionResult.getString("call_id"))
        assertEquals("searchNotes", functionResult.getString("name"))
        val resultContent = functionResult.getJSONArray("result")
        val serializedResult = resultContent.getJSONObject(0).getString("text")
        assertEquals(1, JSONArray(serializedResult).length())
    }

    private class FakeNoteRepository : NoteRepository {
        override suspend fun search(query: String): List<NoteDto> = listOf(
            NoteDto(
                id = 1,
                title = "Milk",
                content = "Buy milk.",
                categoryId = null,
                createdAt = 1L,
                updatedAt = 2L,
                isPinned = false,
                isArchived = false
            )
        )

        override suspend fun getRecent(limit: Int): List<NoteDto> = emptyList()

        override suspend fun getByCategory(categoryId: Int): List<NoteSummaryDto> = emptyList()
    }
}
