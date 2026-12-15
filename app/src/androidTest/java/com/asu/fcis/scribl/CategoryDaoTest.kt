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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CategoryDaoTest {

    private lateinit var db: ScriblDatabase
    private lateinit var categoryDao: CategoryDao
    private lateinit var noteDao: NoteDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ScriblDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        categoryDao = db.categoryDao()
        noteDao = db.noteDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun getAllCategories_emptyDatabase_returnsEmptyList() = runBlocking {
        assertTrue(categoryDao.getAllCategories().first().isEmpty())
    }

    @Test
    fun insertCategory_returnsGeneratedId() = runBlocking {
        val id = categoryDao.insertCategory(CategoryEntity(name = "Work"))

        assertTrue(id > 0)
    }

    @Test
    fun insertCategories_allAreSaved() = runBlocking {
        categoryDao.insertCategory(CategoryEntity(name = "Work"))
        categoryDao.insertCategory(CategoryEntity(name = "Home"))

        val names = categoryDao.getAllCategories().first().map { it.name }

        assertEquals(listOf("Home", "Work"), names.sorted())
    }

    @Test
    fun updateCategory_changesName() = runBlocking {
        val id = categoryDao.insertCategory(CategoryEntity(name = "Work")).toInt()

        categoryDao.updateCategory(CategoryEntity(id = id, name = "Study"))

        val all = categoryDao.getAllCategories().first()
        assertEquals(1, all.size)
        assertEquals("Study", all[0].name)
    }

    @Test
    fun insertCategory_sameId_replacesOldOne() = runBlocking {
        categoryDao.insertCategory(CategoryEntity(id = 1, name = "Work"))
        categoryDao.insertCategory(CategoryEntity(id = 1, name = "Study"))

        val all = categoryDao.getAllCategories().first()

        assertEquals(1, all.size)
        assertEquals("Study", all[0].name)
    }

    @Test
    fun deleteCategory_removesIt() = runBlocking {
        val id = categoryDao.insertCategory(CategoryEntity(name = "Work")).toInt()

        categoryDao.deleteCategory(CategoryEntity(id = id, name = "Work"))

        assertTrue(categoryDao.getAllCategories().first().isEmpty())
    }

    @Test
    fun deleteCategory_keepsItsNotesButClearsCategory() = runBlocking {
        val id = categoryDao.insertCategory(CategoryEntity(name = "Work")).toInt()
        val noteId = noteDao.insertNote(
            NoteEntity(
                title = "A", content = "B",
                created_at = Date(1000L), updated_at = Date(1000L),
                category_id = id
            )
        ).toInt()

        categoryDao.deleteCategory(CategoryEntity(id = id, name = "Work"))

        val note = noteDao.getNoteById(noteId)
        assertNotNull(note)
        assertNull(note!!.category_id)
    }
}
