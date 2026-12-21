package com.asu.fcis.scribl.data

import com.asu.fcis.scribl.domain.NoteDto
import com.asu.fcis.scribl.domain.NoteRepository
import com.asu.fcis.scribl.domain.NoteSummaryDto

class NoteRepositoryImpl(
    private val noteDao: NoteDao
) : NoteRepository {

    override suspend fun search(query: String): List<NoteDto> {
        return noteDao.findNotes(query).map { it.toDto() }
    }

    override suspend fun getRecent(limit: Int): List<NoteDto> {
        return noteDao.getRecentNotes(limit).map { it.toDto() }
    }

    override suspend fun getByCategory(categoryId: Int): List<NoteSummaryDto> {
        return noteDao.getNotesForCategory(categoryId).map { it.toSummaryDto() }
    }
}
