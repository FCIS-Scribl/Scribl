package com.asu.fcis.scribl.domain

import com.asu.fcis.scribl.domain.NoteDto
import com.asu.fcis.scribl.domain.NoteSummaryDto

interface NoteRepository {
    suspend fun search(query: String): List<NoteDto>
    suspend fun getRecent(limit: Int): List<NoteDto>
    suspend fun getByCategory(categoryId: Int): List<NoteSummaryDto>
}
