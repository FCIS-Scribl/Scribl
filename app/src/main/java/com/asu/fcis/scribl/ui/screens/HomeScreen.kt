
package com.asu.fcis.scribl.ui.screens
import kotlinx.coroutines.flow.flowOf
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier
import com.asu.fcis.scribl.NoteDetailsActivity
import com.asu.fcis.scribl.data.CategoryEntity
import com.asu.fcis.scribl.data.ScriblDatabase
import com.asu.fcis.scribl.ui.components.NoteCard
import com.asu.fcis.scribl.ui.theme.*
import com.asu.fcis.scribl.utils.togglePin
import com.asu.fcis.scribl.utils.toggleArchive
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onAddNoteClick: () -> Unit = {},
    onCategoryClick: (Int) -> Unit = {},
    onAllNotesClick: () -> Unit = {},
    onArchiveClick: () -> Unit = {}
) {
    val context = LocalContext.current

    val database = remember {
        ScriblDatabase.getDatabase(context)
    }

    val scope = rememberCoroutineScope()

    val categories by database.categoryDao()
        .getAllCategories()
        .collectAsState(initial = emptyList())

    val notes by database.noteDao()
        .getAllNotes()
        .collectAsState(initial = emptyList())

    val activeNotes = notes.filter { !it.is_archived }
    val archivedNotes = notes.filter { it.is_archived }

    // Search state
    var searchQuery by remember {
        mutableStateOf("")
    }

    // Filter notes by title or content
    val searchResults by remember(searchQuery) {
        if (searchQuery.isBlank()) {
            flowOf(emptyList())
        } else {
            database.noteDao().searchNotes(searchQuery.trim())
        }
    }.collectAsState(initial = emptyList())

    var showAddCategoryDialog by remember {
        mutableStateOf(false)
    }

    var categoryName by remember {
        mutableStateOf("")
    }

    val categoryColors = listOf(
        DarkBlue, Purple, Coral, Teal
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {

        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 45.dp, bottom = 25.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "SCRIBL",
                fontSize = 30.sp,
                fontWeight = FontWeight.Medium,
                color = DarkText
            )

            Text(
                text = "Welcome back",
                fontSize = 21.sp,
                color = Color.Gray
            )
        }

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text("Search your notes...")
            },
            singleLine = true,
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    TextButton(
                        onClick = { searchQuery = "" }
                    ) {
                        Text("Clear")
                    }
                }
            },
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Open Flutter Notes Button
        Button(
            onClick = {
                val intent = io.flutter.embedding.android.FlutterActivity
                    .withCachedEngine("scribl_engine_id")
                    .build(context)
                context.startActivity(intent)
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = DarkBlue)
        ) {
            Text(
                text = "Open Flutter Notes Screen",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Ask AI Assistant Button
        Button(
            onClick = {
                val intent = Intent(context, com.asu.fcis.scribl.AiAssistantActivity::class.java)
                context.startActivity(intent)
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Purple)
        ) {
            Text(
                text = "Ask Scribl AI Assistant",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Search Results
        if (searchQuery.isNotBlank()) {

            Text(
                text = "Search Results",
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = DarkText
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (searchResults.isEmpty()) {

                Text(
                    text = "No notes found.",
                    color = Color.Gray,
                    fontSize = 16.sp
                )

            } else {

                Text(
                    text = "Found: ${searchResults.size} notes",
                    color = Color.Gray,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                searchResults.forEach { note ->

                    NoteCard(
                        note = note,

                        onNoteClick = {
                            val intent = Intent(
                                context,
                                NoteDetailsActivity::class.java
                            )

                            intent.putExtra("note_id", note.id)
                            context.startActivity(intent)
                        },

                        onPinClick = {
                            scope.launch {
                                togglePin(database, note)
                            }
                        },

                        onArchiveClick = {
                            scope.launch {
                                toggleArchive(database, note)
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

        } else {

            // All Notes
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clickable {
                        onAllNotesClick()
                    },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Teal
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "All notes",
                        fontSize = 22.sp,
                        color = Color.White
                    )

                    Text(
                        text = "Notes: ${activeNotes.size}",
                        fontSize = 16.sp,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Archived Notes
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .clickable {
                        onArchiveClick()
                    },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = DarkBlue
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Archived Notes",
                        fontSize = 20.sp,
                        color = Color.White
                    )

                    Text(
                        text = "Archived: ${archivedNotes.size}",
                        fontSize = 15.sp,
                        color = Color.White
                    )
                }
            }

            // Categories
            Text(
                text = "Categories",
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = DarkText,
                modifier = Modifier.padding(
                    top = 32.dp,
                    bottom = 10.dp
                )
            )

            categories.chunked(2).forEachIndexed { rowIndex, rowCategories ->

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                    rowCategories.forEachIndexed { index, category ->

                        val color = categoryColors[
                            (rowIndex * 2 + index) % categoryColors.size
                        ]

                        CategoryCard(
                            name = category.name,
                            count = activeNotes.count {
                                it.category_id == category.id
                            },
                            color = color,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                onCategoryClick(category.id)
                            }
                        )
                    }

                    if (rowCategories.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Add Category
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(65.dp)
                    .clickable {
                        categoryName = ""
                        showAddCategoryDialog = true
                    },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = LightGray
                )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "+",
                        fontSize = 35.sp,
                        color = DarkText
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Add Note
            Button(
                onClick = onAddNoteClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Teal
                )
            ) {
                Text("ADD NOTE", color = Color.White)
            }

            Spacer(modifier = Modifier.height(25.dp))
        }
    }
    Spacer(modifier = Modifier.height(12.dp))


    // Add Category Dialog
    if (showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddCategoryDialog = false
            },
            title = {
                Text("Add New Category")
            },
            text = {
                OutlinedTextField(
                    value = categoryName,
                    onValueChange = {
                        categoryName = it
                    },
                    label = {
                        Text("Category Name")
                    },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = categoryName.trim()

                        if (name.isNotEmpty()) {
                            scope.launch {
                                database.categoryDao().insertCategory(
                                    CategoryEntity(name = name)
                                )

                                showAddCategoryDialog = false
                                categoryName = ""
                            }
                        }
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddCategoryDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun CategoryCard(
    name: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(160.dp)
            .clickable {
                onClick()
            },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = color
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            Text(
                name,
                fontSize = 22.sp,
                color = Color.White
            )

            Text(
                "Notes: $count",
                fontSize = 16.sp,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}
