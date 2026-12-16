
package com.asu.fcis.scribl

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.asu.fcis.scribl.data.CategoryEntity
import com.asu.fcis.scribl.data.NoteEntity
import com.asu.fcis.scribl.data.ScriblDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Date

@RunWith(AndroidJUnit4::class)
class CategoryDeletionTest {

    private lateinit var db: ScriblDatabase

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        db = Room.inMemoryDatabaseBuilder(
            context,
            ScriblDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun deleteCategory_deletesItsNotesAndKeepsOtherCategoryNotes() = runBlocking {

        // Create two categories
        val workCategory = CategoryEntity(name = "Work")
        val personalCategory = CategoryEntity(name = "Personal")

        val workId = db.categoryDao().insertCategory(workCategory).toInt()
        val personalId = db.categoryDao().insertCategory(personalCategory).toInt()

        val now = Date()

        // Add two notes to Work
        val workNote1 = NoteEntity(
            title = "Meeting",
            content = "Team meeting",
            created_at = now,
            updated_at = now,
            category_id = workId
        )

        val workNote2 = NoteEntity(
            title = "Project",
            content = "Project tasks",
            created_at = now,
            updated_at = now,
            category_id = workId
        )

        // Add one note to Personal
        val personalNote = NoteEntity(
            title = "Shopping",
            content = "Buy groceries",
            created_at = now,
            updated_at = now,
            category_id = personalId
        )

        db.noteDao().insertNote(workNote1)
        db.noteDao().insertNote(workNote2)
        db.noteDao().insertNote(personalNote)

        // Perform the same database transaction used by CategoriesActivity
        db.withTransaction {
            db.noteDao().deleteNotesByCategory(workId)
            db.categoryDao().deleteCategory(
                workCategory.copy(id = workId)
            )
        }

        // Verify the Work category was deleted
        val categories = db.categoryDao().getAllCategories().first()

        assertEquals(1, categories.size)
        assertEquals("Personal", categories[0].name)

        // Verify only the Personal note remains
        val notes = db.noteDao().getAllNotes().first()

        assertEquals(1, notes.size)
        assertEquals("Shopping", notes[0].title)
        assertEquals(personalId, notes[0].category_id)
    }
}
