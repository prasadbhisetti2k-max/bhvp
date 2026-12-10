package com.example.studyplanner

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyplanner.data.*
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class Stats(
    val streak: Int = 0, val todayTasks: Int = 0, val todayMinutes: Int = 0, val goals: Goals = Goals(),
    val week: List<Pair<Long, Int>> = emptyList(), val bySubject: List<Pair<String, Int>> = emptyList()
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repository(app)
    private val s = SharingStarted.WhileSubscribed(5000)
    val tasks = repo.tasks().stateIn(viewModelScope, s, emptyList())
    val exams = repo.exams().stateIn(viewModelScope, s, emptyList())
    val theme = app.themeFlow().stateIn(viewModelScope, s, 0)

    val stats = combine(repo.logs(), repo.dayMinutes(), repo.weekSessions(), app.goalsFlow()) { logs, mins, sess, g ->
        val today = LocalDate.now().toEpochDay()
        val lm = logs.associate { it.day to it.tasksDone }
        val mm = mins.associate { it.day to it.minutes }
        Stats(
            streak = computeStreak(today, lm, mm, g),
            todayTasks = lm[today] ?: 0, todayMinutes = mm[today] ?: 0, goals = g,
            week = (today - 6..today).map { it to (mm[it] ?: 0) },
            bySubject = sess.groupBy { it.subject }.map { (k, v) -> k to v.sumOf { it.minutes } }.sortedByDescending { it.second }
        )
    }.stateIn(viewModelScope, s, Stats())

    fun add(t: String, sub: String, daily: Boolean, high: Boolean) = viewModelScope.launch { repo.add(t, sub, daily, high) }
    fun toggle(id: Long) = viewModelScope.launch { repo.toggle(id) }
    fun delete(id: Long) = viewModelScope.launch { repo.delete(id) }
    fun revise(t: Task) = viewModelScope.launch { repo.markForRevision(t) }
    fun addExam(n: String, d: Long) = viewModelScope.launch { repo.addExam(n, d) }
    fun deleteExam(id: Long) = viewModelScope.launch { repo.deleteExam(id) }
    fun setSyllabus(id: Long, pct: Int) = viewModelScope.launch { repo.setSyllabus(id, pct) }
    fun setTheme(i: Int) = viewModelScope.launch { getApplication<Application>().saveTheme(i) }
    fun setGoals(g: Goals) = viewModelScope.launch { getApplication<Application>().saveGoals(g) }
}
