package com.asu.fcis.scribl

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.asu.fcis.scribl.data.CategoryDao
import com.asu.fcis.scribl.data.CategoryEntity
import com.asu.fcis.scribl.data.NoteDao
import com.asu.fcis.scribl.data.NoteEntity
import com.asu.fcis.scribl.data.ScriblDatabase
import java.util.Date
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NoteDaoTest {

    private lateinit var db: ScriblDatabase
    private lateinit var noteDao: NoteDao
    private lateinit var categoryDao: CategoryDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ScriblDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        noteDao = db.noteDao()
        categoryDao = db.categoryDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    private fun note(
        title: String,
        content: String = "content",
        id: Int = 0,
        pinned: Boolean = false,
        updated: Long = 1000L,
        categoryId: Int? = null
    ) = NoteEntity(
        id = id,
        title = title,
        content = content,
        created_at = Date(1000L),
        updated_at = Date(updated),
        is_pinned = pinned,
        category_id = categoryId
    )

    @Test
    fun insertNote_returnsGeneratedId() = runBlocking {
        val id = noteDao.insertNote(note("A"))

        assertTrue(id > 0)
    }

    @Test
    fun getNoteById_returnsSavedNote() = runBlocking {
        val id = noteDao.insertNote(note("Study", "Chapter 1")).toInt()

        val saved = noteDao.getNoteById(id)

        assertNotNull(saved)
        assertEquals("Study", saved!!.title)
        assertEquals("Chapter 1", saved.content)
    }

    @Test
    fun getNoteById_unknownId_returnsNull() = runBlocking {
        assertNull(noteDao.getNoteById(999))
    }

    @Test
    fun getAllNotes_emptyDatabase_returnsEmptyList() = runBlocking {
        assertTrue(noteDao.getAllNotes().first().isEmpty())
    }

    @Test
    fun updateNote_changesSavedValues() = runBlocking {
        val id = noteDao.insertNote(note("Old")).toInt()

        noteDao.updateNote(note("New", id = id, pinned = true))

        val saved = noteDao.getNoteById(id)!!
        assertEquals("New", saved.title)
        assertTrue(saved.is_pinned)
    }

    @Test
    fun deleteNote_removesIt() = runBlocking {
        val id = noteDao.insertNote(note("A")).toInt()

        noteDao.deleteNote(note("A", id = id))

        assertNull(noteDao.getNoteById(id))
    }

    @Test
    fun insertNote_sameId_replacesOldNote() = runBlocking {
        noteDao.insertNote(note("First", id = 1))
        noteDao.insertNote(note("Second", id = 1))

        val all = noteDao.getAllNotes().first()

        assertEquals(1, all.size)
        assertEquals("Second", all[0].title)
    }

    @Test
    fun insertNote_withMissingCategory_fails() {
        assertThrows(Exception::class.java) {
            runBlocking { noteDao.insertNote(note("A", categoryId = 999)) }
        }
    }

    @Test
    fun getNotesByCategory_returnsOnlyThatCategory() = runBlocking {
        val work = categoryDao.insertCategory(CategoryEntity(name = "Work")).toInt()
        val home = categoryDao.insertCategory(CategoryEntity(name = "Home")).toInt()
        noteDao.insertNote(note("W1", categoryId = work))
        noteDao.insertNote(note("W2", categoryId = work))
        noteDao.insertNote(note("H1", categoryId = home))

        val result = noteDao.getNotesByCategory(work).first()

        assertEquals(listOf("W1", "W2"), result.map { it.title }.sorted())
    }

    @Test
    fun deleteNotesByCategory_keepsOtherNotes() = runBlocking {
        val work = categoryDao.insertCategory(CategoryEntity(name = "Work")).toInt()
        val home = categoryDao.insertCategory(CategoryEntity(name = "Home")).toInt()
        noteDao.insertNote(note("W1", categoryId = work))
        noteDao.insertNote(note("H1", categoryId = home))

        noteDao.deleteNotesByCategory(work)

        val all = noteDao.getAllNotes().first()
        assertEquals(listOf("H1"), all.map { it.title })
    }

    @Test
    fun searchNotes_findsByTitle() = runBlocking {
        noteDao.insertNote(note("Meeting notes", "agenda"))
        noteDao.insertNote(note("Shopping", "milk"))

        val result = noteDao.searchNotes("Meeting").first()

        assertEquals(listOf("Meeting notes"), result.map { it.title })
    }

    @Test
    fun searchNotes_findsByContent() = runBlocking {
        noteDao.insertNote(note("A", "buy milk"))
        noteDao.insertNote(note("B", "call mom"))

        val result = noteDao.searchNotes("milk").first()

        assertEquals(listOf("A"), result.map { it.title })
    }

    @Test
    fun searchNotes_ignoresEnglishLetterCase() = runBlocking {
        noteDao.insertNote(note("Meeting"))

        assertEquals(1, noteDao.searchNotes("meeting").first().size)
    }

    @Test
    fun searchNotes_noMatch_returnsEmptyList() = runBlocking {
        noteDao.insertNote(note("Meeting"))

        assertTrue(noteDao.searchNotes("xyz").first().isEmpty())
    }

    @Test
    fun searchNotes_pinnedFirst_thenNewestFirst() = runBlocking {
        noteDao.insertNote(note("meet pinned old", pinned = true, updated = 1000L))
        noteDao.insertNote(note("meet newest", updated = 3000L))
        noteDao.insertNote(note("meet middle", updated = 2000L))

        val result = noteDao.searchNotes("meet").first()

        assertEquals(
            listOf("meet pinned old", "meet newest", "meet middle"),
            result.map { it.title }
        )
    }
}
