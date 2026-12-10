package com.example.studyplanner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.studyplanner.Stats
import com.example.studyplanner.data.Goals
import java.time.LocalDate
import java.time.format.TextStyle as JTextStyle
import java.util.Locale

@Composable
fun StatsScreen(s: Stats, onGoals: (Goals) -> Unit) {
    val g = s.goals
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Streak + rings
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("\uD83D\uDD25 ${s.streak}", style = MaterialTheme.typography.headlineLarge)
                    Text("day streak", style = MaterialTheme.typography.labelMedium)
                }
            }
            Ring(s.todayTasks, g.tasks, "tasks")
            Ring(s.todayMinutes, g.minutes, "min")
        }

        Text("Daily targets", style = MaterialTheme.typography.titleMedium)
        Stepper("Tasks per day", g.tasks) { onGoals(g.copy(tasks = (g.tasks + it).coerceIn(0, 50))) }
        Stepper("Focus minutes per day", g.minutes, step = 15) { onGoals(g.copy(minutes = (g.minutes + it).coerceIn(0, 960))) }
        Text("Set a target to 0 to ignore it. A streak day needs every active target met.", style = MaterialTheme.typography.bodySmall)

        Text("Focus minutes · last 7 days", style = MaterialTheme.typography.titleMedium)
        val max = (s.week.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
        Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
            s.week.forEach { (day, m) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$m", style = MaterialTheme.typography.labelSmall)
                    Box(Modifier.width(24.dp).height((100f * m / max).coerceAtLeast(2f).dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp)))
                    Text(LocalDate.ofEpochDay(day).dayOfWeek.getDisplayName(JTextStyle.SHORT, Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        Text("By subject · this week", style = MaterialTheme.typography.titleMedium)
        if (s.bySubject.isEmpty()) Text("No focus sessions yet.", style = MaterialTheme.typography.bodySmall)
        val sm = (s.bySubject.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
        s.bySubject.forEach { (sub, m) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(sub, Modifier.width(110.dp), style = MaterialTheme.typography.bodyMedium)
                Box(Modifier.weight(1f)) {
                    Box(Modifier.fillMaxWidth(m / sm.toFloat()).height(10.dp)
                        .background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(5.dp)))
                }
                Text("${m}m", Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun Ring(value: Int, goal: Int, label: String) {
    Box(contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { if (goal == 0) 0f else (value / goal.toFloat()).coerceAtMost(1f) },
            modifier = Modifier.size(84.dp), strokeWidth = 8.dp
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (goal == 0) "$value" else "$value/$goal", style = MaterialTheme.typography.labelLarge)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun Stepper(label: String, value: Int, step: Int = 1, onDelta: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        OutlinedButton(onClick = { onDelta(-step) }) { Text("−") }
        Text("$value", Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = { onDelta(step) }) { Text("+") }
    }
}
