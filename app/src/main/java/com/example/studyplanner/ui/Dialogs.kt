package com.example.studyplanner.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.studyplanner.data.SUBJECTS

@Composable
fun AddTaskDialog(onDismiss: () -> Unit, onSave: (String, String, Boolean, Boolean) -> Unit) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableIntStateOf(0) }
    var daily by remember { mutableStateOf(false) }
    var high by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("What to study?") }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    itemsIndexed(SUBJECTS) { i, s ->
                        FilterChip(selected = subject == i, onClick = { subject = i }, label = { Text(s) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Repeat daily", Modifier.weight(1f)); Switch(daily, { daily = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("High priority", Modifier.weight(1f)); Switch(high, { high = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (title.isNotBlank()) onSave(title, SUBJECTS[subject], daily, high) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamDialog(onDismiss: () -> Unit, onSave: (String, Long) -> Unit) {
    var name by remember { mutableStateOf("") }
    val state = rememberDatePickerState()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add exam") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(name, { name = it }, label = { Text("Exam name (e.g. RRB NTPC)") }, singleLine = true)
                DatePicker(state, showModeToggle = false)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onSave(name.ifBlank { "Exam" }, it / 86_400_000L) }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
