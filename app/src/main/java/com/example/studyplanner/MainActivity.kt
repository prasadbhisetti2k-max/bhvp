package com.example.studyplanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyplanner.data.Exam
import com.example.studyplanner.data.Task
import com.example.studyplanner.ui.*
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: MainViewModel = viewModel()
            val theme by vm.theme.collectAsStateWithLifecycle()
            AppTheme(theme) { Home(vm) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Home(vm: MainViewModel) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val exams by vm.exams.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var showExam by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val tabs = listOf("Tasks" to Icons.Default.Done, "Focus" to Icons.Default.PlayArrow, "Stats" to Icons.Default.Star)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Study Planner") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                actions = {
                    if (tab == 0) TextButton(onClick = { showExam = true }) { Text("+ Exam") }
                    Box {
                        TextButton(onClick = { menu = true }) { Text("Theme") }
                        DropdownMenu(menu, { menu = false }) {
                            THEME_NAMES.forEachIndexed { i, n ->
                                DropdownMenuItem(text = { Text(n) }, onClick = { vm.setTheme(i); menu = false })
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { i, (name, icon) ->
                    NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Icon(icon, name) }, label = { Text(name) })
                }
            }
        },
        floatingActionButton = {
            if (tab == 0) FloatingActionButton(onClick = { showAdd = true }) { Icon(Icons.Default.Add, "Add task") }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { pad ->
        Box(Modifier.padding(pad)) {
            when (tab) {
                0 -> TasksTab(vm, tasks, exams)
                1 -> FocusScreen()
                else -> StatsScreen(stats) { vm.setGoals(it) }
            }
        }
    }
    if (showAdd) AddTaskDialog({ showAdd = false }) { t, s, d, h -> vm.add(t, s, d, h); showAdd = false }
    if (showExam) ExamDialog({ showExam = false }) { n, d -> vm.addExam(n, d); showExam = false }
}

@Composable
fun TasksTab(vm: MainViewModel, tasks: List<Task>, exams: List<Exam>) {
    val today = LocalDate.now().toEpochDay()
    val doneCount = tasks.count { it.done }
    Column(Modifier.padding(horizontal = 16.dp)) {
        if (exams.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(exams, key = { it.id }) { e ->
                    ExamCard(e, today, onSyllabus = { vm.setSyllabus(e.id, it) }, onDelete = { vm.deleteExam(e.id) })
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        Text("Today: $doneCount / ${tasks.size} done", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { if (tasks.isEmpty()) 0f else doneCount / tasks.size.toFloat() },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 88.dp)) {
            items(tasks, key = { it.id }) { t ->
                TaskRow(t, today, { vm.toggle(t.id) }, { vm.revise(t) }, { vm.delete(t.id) })
            }
        }
    }
}

@Composable
fun ExamCard(e: Exam, today: Long, onSyllabus: (Int) -> Unit, onDelete: () -> Unit) {
    var v by remember(e.syllabusPct) { mutableFloatStateOf(e.syllabusPct.toFloat()) }
    Card(Modifier.width(240.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(12.dp)) {
            Text(e.name, style = MaterialTheme.typography.labelLarge)
            val d = e.dateDay - today
            Text(if (d >= 0) "$d Days Left" else "Over", style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary)
            Text("Syllabus ${v.toInt()}%", style = MaterialTheme.typography.labelSmall)
            LinearProgressIndicator(progress = { v / 100f }, modifier = Modifier.fillMaxWidth())
            Slider(value = v, onValueChange = { v = it }, valueRange = 0f..100f, onValueChangeFinished = { onSyllabus(v.toInt()) })
            TextButton(onClick = onDelete, contentPadding = PaddingValues(0.dp)) { Text("Remove") }
        }
    }
}

@Composable
fun TaskRow(t: Task, today: Long, onToggle: () -> Unit, onRevise: () -> Unit, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(t.done, { onToggle() })
        Column(Modifier.weight(1f)) {
            Text(t.title, textDecoration = if (t.done) TextDecoration.LineThrough else null)
            val carried = !t.daily && !t.done && t.createdDay < today
            Text(
                t.subject + (if (t.daily) " · Daily" else "") + (if (t.priority > 0) " · High priority" else "") +
                        (if (carried) " · Carried over" else ""),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary
            )
        }
        if (t.done && t.subject != "Revision") TextButton(onClick = onRevise) { Text("Revise") }
        IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, "Delete") }
    }
}
