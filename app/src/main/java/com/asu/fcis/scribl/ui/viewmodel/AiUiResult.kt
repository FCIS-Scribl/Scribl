package com.asu.fcis.scribl.ui.viewmodel

import com.asu.fcis.scribl.utils.NoteDto

sealed class AiUiResult {
    data class SearchResult(val query: String, val notes: List<NoteDto>) : AiUiResult()
    data class RecentNotes(val notes: List<NoteDto>) : AiUiResult()
    data class Summary(val categoryName: String, val summaryText: String) : AiUiResult()
}
