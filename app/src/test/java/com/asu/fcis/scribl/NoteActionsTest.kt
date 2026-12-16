package com.asu.fcis.scribl

import com.asu.fcis.scribl.data.NoteDao
import com.asu.fcis.scribl.data.NoteEntity
import com.asu.fcis.scribl.data.ScriblDatabase
import com.asu.fcis.scribl.utils.toggleArchive
import com.asu.fcis.scribl.utils.togglePin
import java.util.Date
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoMoreInteractions
import org.mockito.MockitoAnnotations

class NoteActionsTest {

    @Mock
    private lateinit var database: ScriblDatabase

    @Mock
    private lateinit var noteDao: NoteDao

    private val note = NoteEntity(
        id = 1,
        title = "Study",
        content = "Chapter 1",
        created_at = Date(1000L),
        updated_at = Date(1000L)
    )

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        `when`(database.noteDao()).thenReturn(noteDao)
    }

    @Test
    fun togglePin_unpinnedNote_becomesPinned() = runBlocking {
        togglePin(database, note)

        verify(noteDao).updateNote(note.copy(is_pinned = true))
    }

    @Test
    fun togglePin_pinnedNote_becomesUnpinned() = runBlocking {
        togglePin(database, note.copy(is_pinned = true))

        verify(noteDao).updateNote(note.copy(is_pinned = false))
    }

    @Test
    fun toggleArchive_activeNote_becomesArchived() = runBlocking {
        toggleArchive(database, note)

        verify(noteDao).updateNote(note.copy(is_archived = true))
    }

    @Test
    fun toggleArchive_archivedNote_becomesActive() = runBlocking {
        toggleArchive(database, note.copy(is_archived = true))

        verify(noteDao).updateNote(note.copy(is_archived = false))
    }

    @Test
    fun togglePin_keepsArchivedStateAndText() = runBlocking {
        val archived = note.copy(is_archived = true)

        togglePin(database, archived)

        verify(noteDao).updateNote(archived.copy(is_pinned = true))
    }

    @Test
    fun toggleArchive_keepsPinnedState() = runBlocking {
        val pinned = note.copy(is_pinned = true)

        toggleArchive(database, pinned)

        verify(noteDao).updateNote(pinned.copy(is_archived = true))
    }

    @Test
    fun togglePin_updatesExactlyOnce_andNothingElse() = runBlocking {
        togglePin(database, note)

        verify(noteDao, times(1))
            .updateNote(note.copy(is_pinned = true))
        verifyNoMoreInteractions(noteDao)
    }

    @Test
    fun togglePin_whenDaoFails_exceptionReachesCaller() = runBlocking {
        doAnswer {
            throw RuntimeException("DB error")
        }.`when`(noteDao).updateNote(note.copy(is_pinned = true))

        val error = assertThrows(RuntimeException::class.java) {
            runBlocking {
                togglePin(database, note)
            }
        }

        assertEquals("DB error", error.message)
    }

    @Test
    fun toggleArchive_whenDaoFails_exceptionReachesCaller() = runBlocking {
        doAnswer {
            throw RuntimeException("DB error")
        }.`when`(noteDao).updateNote(note.copy(is_archived = true))

        val error = assertThrows(RuntimeException::class.java) {
            runBlocking {
                toggleArchive(database, note)
            }
        }

        assertEquals("DB error", error.message)
    }
}
