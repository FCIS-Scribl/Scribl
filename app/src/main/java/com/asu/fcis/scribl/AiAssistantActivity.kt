package com.asu.fcis.scribl

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.asu.fcis.scribl.ui.screens.AiAssistantScreen
import com.asu.fcis.scribl.ui.theme.ScriblTheme

class AiAssistantActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ScriblTheme {
                AiAssistantScreen(
                    onBackClick = { finish() }
                )
            }
        }
    }
}
