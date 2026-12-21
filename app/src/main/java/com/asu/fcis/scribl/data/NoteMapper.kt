package com.asu.fcis.scribl.data

import com.asu.fcis.scribl.data.NoteEntity
import com.asu.fcis.scribl.domain.NoteDto
import com.asu.fcis.scribl.domain.NoteSummaryDto

fun NoteEntity.toDto(): NoteDto = NoteDto(
    id = id,
    title = title,
    content = content,
    categoryId = category_id,
    createdAt = created_at.time,
    updatedAt = updated_at.time,
    isPinned = is_pinned,
    isArchived = is_archived
)

fun NoteEntity.toSummaryDto(): NoteSummaryDto = NoteSummaryDto(
    id = id,
    title = title,
    content = content
)
