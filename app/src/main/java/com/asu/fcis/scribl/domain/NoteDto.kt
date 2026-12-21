package com.asu.fcis.scribl.domain

data class NoteDto(
    val id: Int,
    val title: String,
    val content: String,
    val categoryId: Int?,
    val createdAt: Long,      // epoch millis
    val updatedAt: Long,      // epoch millis
    val isPinned: Boolean,
    val isArchived: Boolean
)
