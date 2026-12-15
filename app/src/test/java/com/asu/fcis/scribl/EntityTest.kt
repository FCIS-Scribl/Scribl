package com.asu.fcis.scribl

import com.asu.fcis.scribl.data.CategoryEntity
import com.asu.fcis.scribl.data.NoteEntity
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class EntityTest {

    private lateinit var note: NoteEntity

    @Before
    fun setUp() {
        note = NoteEntity(
            id = 1,
            title = "Study",
            content = "Chapter 1",
            created_at = Date(1000L),
            updated_at = Date(1000L)
        )
    }

    @Test
    fun newNote_hasDefaultValues() {
        val newNote = NoteEntity(
            title = "A", content = "B",
            created_at = Date(), updated_at = Date()
        )

        assertEquals(0, newNote.id)
        assertFalse(newNote.is_pinned)
        assertFalse(newNote.is_archived)
        assertNull(newNote.category_id)
    }

    @Test
    fun copy_changesOnlyRequestedField() {
        val pinned = note.copy(is_pinned = true)

        assertTrue(pinned.is_pinned)
        assertEquals(note.title, pinned.title)
        assertEquals(note.content, pinned.content)
        assertEquals(note.created_at, pinned.created_at)
        assertFalse(pinned.is_archived)
    }

    @Test
    fun copy_doesNotModifyOriginalNote() {
        val copiedNote = note.copy(title = "Changed")

        assertEquals("Study", note.title)
        assertEquals("Changed", copiedNote.title)
    }

    @Test
    fun notesWithSameData_areEqual() {
        assertEquals(note, note.copy())
    }

    @Test
    fun notesWithDifferentTitle_areNotEqual() {
        assertNotEquals(note, note.copy(title = "Other"))
    }

    @Test
    fun noteCanBelongToCategory() {
        assertEquals(5, note.copy(category_id = 5).category_id)
    }

    @Test
    fun newCategory_hasDefaultId() {
        val category = CategoryEntity(name = "Work")

        assertEquals(0, category.id)
        assertEquals("Work", category.name)
    }

    @Test
    fun categoryCopy_changesName() {
        val renamed = CategoryEntity(id = 2, name = "Work").copy(name = "Study")

        assertEquals(2, renamed.id)
        assertEquals("Study", renamed.name)
    }
}
