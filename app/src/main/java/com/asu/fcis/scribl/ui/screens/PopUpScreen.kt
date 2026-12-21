package com.asu.fcis.scribl.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.asu.fcis.scribl.ui.viewmodel.AiAssistantViewModel
import com.asu.fcis.scribl.ui.viewmodel.AiUiResult
import com.asu.fcis.scribl.ui.viewmodel.ChatMessage
import com.asu.fcis.scribl.ui.viewmodel.MessageSender
import com.asu.fcis.scribl.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantScreen(
    onBackClick: () -> Unit = {},
    viewModel: AiAssistantViewModel = viewModel()
) {
    var inputText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Scribl AI Assistant", fontWeight = FontWeight.Medium) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppBackground)
            )
        },
        containerColor = AppBackground
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            // Chat Messages List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                items(viewModel.messages) { message ->
                    ChatMessageBubble(message = message)
                }

                if (viewModel.isLoading) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.LightGray.copy(alpha = 0.4f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text("AI is thinking...", fontSize = 14.sp, color = DarkText)
                                }
                            }
                        }
                    }
                }
            }

            //  Result Area (Search results, Recent notes, or Summary)
            viewModel.currentUiResult?.let { uiResult ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val titleText = when (uiResult) {
                                is AiUiResult.SearchResult -> "Search Results ('${uiResult.query}')"
                                is AiUiResult.RecentNotes -> "Recent Notes"
                                is AiUiResult.Summary -> "Category Summary (${uiResult.categoryName})"
                            }
                            Text(
                                text = titleText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = DarkBlue
                            )
                            IconButton(onClick = { viewModel.clearUiResult() }) {
                                Icon(Icons.Default.Close, contentDescription = "Close result", tint = Color.Gray)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        when (uiResult) {
                            is AiUiResult.Summary -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 280.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    Text(
                                        text = uiResult.summaryText,
                                        fontSize = 15.sp,
                                        color = DarkText,
                                        lineHeight = 22.sp
                                    )
                                }
                            }
                            is AiUiResult.RecentNotes -> {
                                if (uiResult.notes.isEmpty()) {
                                    Text("No recent notes found.", color = Color.Gray)
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        uiResult.notes.take(5).forEach { note ->
                                            NoteResultCard(title = note.title, content = note.content, date = note.createdAt)
                                        }
                                    }
                                }
                            }
                            is AiUiResult.SearchResult -> {
                                if (uiResult.notes.isEmpty()) {
                                    Text("No matching notes found.", color = Color.Gray)
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        uiResult.notes.forEach { note ->
                                            NoteResultCard(title = note.title, content = note.content, date = note.createdAt)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }


            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Search, show recent notes, or summarize [Category]...") },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 3,
                    enabled = !viewModel.isLoading
                )

                IconButton(
                    onClick = {
                        if (inputText.isNotBlank() && !viewModel.isLoading) {
                            viewModel.sendMessage(inputText)
                            inputText = ""
                        }
                    },
                    enabled = inputText.isNotBlank() && !viewModel.isLoading,
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            color = if (inputText.isNotBlank() && !viewModel.isLoading) DarkBlue else Color.Gray,
                            shape = RoundedCornerShape(24.dp)
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Send",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun NoteResultCard(title: String, content: String, date: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AppBackground,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = DarkText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = content,
                fontSize = 14.sp,
                color = Color.DarkGray,
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = date,
                fontSize = 11.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun ChatMessageBubble(message: ChatMessage) {
    val isUser = message.sender == MessageSender.USER
    val backgroundColor = if (isUser) DarkBlue else Color.White
    val textColor = if (isUser) Color.White else DarkText
    val alignment = if (isUser) Arrangement.End else Arrangement.Start

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = alignment
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            color = if (message.isError) Color(0xFFFFEBEE) else backgroundColor,
            shadowElevation = 1.dp,
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Text(
                text = message.text,
                color = if (message.isError) Color(0xFFC62828) else textColor,
                fontSize = 15.sp,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}
