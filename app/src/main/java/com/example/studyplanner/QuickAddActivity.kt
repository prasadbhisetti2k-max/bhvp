package com.example.studyplanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.lifecycleScope
import com.example.studyplanner.data.Repository
import com.example.studyplanner.data.themeFlow
import com.example.studyplanner.ui.AddTaskDialog
import com.example.studyplanner.ui.AppTheme
import kotlinx.coroutines.launch

/** Floating translucent dialog opened from the widget's "+" button. */
class QuickAddActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = Repository(applicationContext)
        setContent {
            val theme by applicationContext.themeFlow().collectAsState(initial = 0)
            AppTheme(theme) {
                AddTaskDialog(onDismiss = { finish() }) { t, s, d, h ->
                    lifecycleScope.launch { repo.add(t, s, d, h); finish() }
                }
            }
        }
    }
}
