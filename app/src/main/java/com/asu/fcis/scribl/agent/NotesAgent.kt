package com.asu.fcis.scribl.agent

import com.asu.fcis.scribl.data.GeminiInteractionsClient
import com.asu.fcis.scribl.domain.NotesAgentTools

class NotesAgent(
    gemini: GeminiInteractionsClient,
    notesTools: NotesAgentTools
) {
    private val runner = AgentRunner(gemini, NotesToolRegistry(notesTools))

    suspend fun run(userMessage: String): String = runner.run(userMessage)
}
