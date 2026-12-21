package com.asu.fcis.scribl.agent

import com.asu.fcis.scribl.domain.AgentToolResult
import com.asu.fcis.scribl.domain.NoteDto
import com.asu.fcis.scribl.domain.NoteSummaryDto
import com.asu.fcis.scribl.domain.NotesAgentTools
import org.json.JSONObject

class NotesToolRegistry(private val notesTools: NotesAgentTools) {
    private val descriptors = listOf(
        AgentToolDescriptor(
            name = "searchNotes",
            description = "Search note titles and content for matching text.",
            parameters = objectParameters(
                "query" to stringParameter("Text to search for")
            ) {
                listOf("query")
            },
            execute = { args ->
                notesTools.searchNotes(args.getString("query")).toPayload { notes ->
                    notes.map { it.toToolPayload() }
                }
            }
        ),
        AgentToolDescriptor(
            name = "getRecentNotes",
            description = "Return the most recently updated notes.",
            parameters = objectParameters(
                "limit" to integerParameter("Maximum number of notes to return (1-50)")
            ),
            execute = { args ->
                notesTools.getRecentNotes(args.optInt("limit", 10)).toPayload { notes ->
                    notes.map { it.toToolPayload() }
                }
            }
        ),
        AgentToolDescriptor(
            name = "getNotesForSummary",
            description = "Return note titles and contents in a category so you can summarize them.",
            parameters = objectParameters(
                "categoryId" to integerParameter("ID of the category")
            ) {
                listOf("categoryId")
            },
            execute = { args ->
                notesTools.getNotesForSummary(args.getInt("categoryId")).toPayload { notes ->
                    notes.map { it.toToolPayload() }
                }
            }
        )
    )

    val declarations: List<Map<String, Any>> = descriptors.map(AgentToolDescriptor::asDeclaration)

    suspend fun execute(name: String, args: JSONObject): Any {
        val descriptor = descriptors.firstOrNull { it.name == name }
            ?: return mapOf("error" to "Unknown tool: $name")
        return descriptor.execute(args)
    }

    private fun <T> AgentToolResult<T>.toPayload(transform: (T) -> Any): Any = when (this) {
        is AgentToolResult.Success -> transform(data)
        is AgentToolResult.Error -> mapOf("error" to message)
    }

    private fun NoteDto.toToolPayload(): Map<String, Any?> = mapOf(
        "id" to id,
        "title" to title,
        "content" to content,
        "categoryId" to categoryId,
        "createdAt" to createdAt,
        "updatedAt" to updatedAt,
        "isPinned" to isPinned,
        "isArchived" to isArchived
    )

    private fun NoteSummaryDto.toToolPayload(): Map<String, Any> = mapOf(
        "id" to id,
        "title" to title,
        "content" to content
    )

    private fun objectParameters(
        vararg properties: Pair<String, Map<String, Any>>,
        required: () -> List<String> = { emptyList() }
    ): Map<String, Any> = buildMap {
        put("type", "object")
        put("properties", properties.toMap())
        required().takeIf(List<String>::isNotEmpty)?.let { put("required", it) }
    }

    private fun stringParameter(description: String): Map<String, Any> = mapOf(
        "type" to "string",
        "description" to description
    )

    private fun integerParameter(description: String): Map<String, Any> = mapOf(
        "type" to "integer",
        "description" to description
    )
}