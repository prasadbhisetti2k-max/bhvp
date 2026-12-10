package com.example.studyplanner.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.glance.appwidget.updateAll
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.studyplanner.widget.CompactWidget
import com.example.studyplanner.widget.TodoWidget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

val SUBJECTS = listOf("Quant", "Reasoning", "GS", "English", "Current Affairs", "Mock", "Revision")
val FILTERS = listOf("All", "Daily Habits") + SUBJECTS
fun matchesFilter(t: Task, f: String) = when (f) { "All" -> true; "Daily Habits" -> t.daily; else -> t.subject == f }

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subject: String,
    val done: Boolean = false,
    val daily: Boolean = false,
    val dueDay: Long,
    val createdDay: Long,
    val doneDay: Long = -1,
    @ColumnInfo(defaultValue = "0") val priority: Int = 0   // 1 = high
)

@Entity(tableName = "exams")
data class Exam(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val dateDay: Long,
    @ColumnInfo(defaultValue = "0") val syllabusPct: Int = 0
)

@Entity(tableName = "focus_sessions")
data class FocusSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val minutes: Int,
    val day: Long
)

@Entity(tableName = "day_logs")
data class DayLog(@PrimaryKey val day: Long, val tasksDone: Int)

data class DayMinutes(val day: Long, val minutes: Int)

@Dao
interface PlannerDao {
    @Query("SELECT * FROM tasks WHERE dueDay <= :today AND (done = 0 OR doneDay = :today) ORDER BY done, priority DESC, id")
    fun observeToday(today: Long): Flow<List<Task>>
    @Query("SELECT * FROM tasks WHERE done = 0 AND dueDay <= :today ORDER BY priority DESC, id")
    suspend fun pending(today: Long): List<Task>
    @Query("SELECT * FROM tasks WHERE id = :id") suspend fun get(id: Long): Task?
    @Insert suspend fun insert(t: Task): Long
    @Update suspend fun update(t: Task)
    @Query("DELETE FROM tasks WHERE id = :id") suspend fun delete(id: Long)
    @Query("UPDATE tasks SET done = 0 WHERE daily = 1") suspend fun resetDaily()

    @Query("SELECT * FROM exams ORDER BY dateDay") fun observeExams(): Flow<List<Exam>>
    @Query("SELECT * FROM exams WHERE dateDay >= :today ORDER BY dateDay") suspend fun upcomingExams(today: Long): List<Exam>
    @Insert suspend fun insertExam(e: Exam)
    @Query("DELETE FROM exams WHERE id = :id") suspend fun deleteExam(id: Long)
    @Query("UPDATE exams SET syllabusPct = :p WHERE id = :id") suspend fun setSyllabus(id: Long, p: Int)

    @Insert suspend fun insertSession(s: FocusSession)
    @Query("SELECT day, SUM(minutes) AS minutes FROM focus_sessions GROUP BY day") fun observeDayMinutes(): Flow<List<DayMinutes>>
    @Query("SELECT * FROM focus_sessions WHERE day >= :from") fun observeSessionsSince(from: Long): Flow<List<FocusSession>>

    @Query("INSERT OR IGNORE INTO day_logs(day, tasksDone) VALUES(:day, 0)") suspend fun ensureLog(day: Long)
    @Query("UPDATE day_logs SET tasksDone = MAX(tasksDone + :delta, 0) WHERE day = :day") suspend fun bumpLog(day: Long, delta: Int)
    @Query("SELECT * FROM day_logs") fun observeLogs(): Flow<List<DayLog>>
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tasks ADD COLUMN priority INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE exams ADD COLUMN syllabusPct INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE TABLE IF NOT EXISTS focus_sessions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, subject TEXT NOT NULL, minutes INTEGER NOT NULL, day INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS day_logs (day INTEGER PRIMARY KEY NOT NULL, tasksDone INTEGER NOT NULL)")
    }
}

@Database(entities = [Task::class, Exam::class, FocusSession::class, DayLog::class], version = 2, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): PlannerDao
    companion object {
        @Volatile private var inst: AppDb? = null
        fun get(c: Context): AppDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(c.applicationContext, AppDb::class.java, "planner.db")
                .addMigrations(MIGRATION_1_2).build().also { inst = it }
        }
    }
}

class Repository(private val ctx: Context) {
    private val dao = AppDb.get(ctx).dao()
    private fun today() = LocalDate.now().toEpochDay()

    fun tasks() = dao.observeToday(today())
    fun exams() = dao.observeExams()
    fun logs() = dao.observeLogs()
    fun dayMinutes() = dao.observeDayMinutes()
    fun weekSessions() = dao.observeSessionsSince(today() - 6)

    suspend fun add(title: String, subject: String, daily: Boolean, high: Boolean) {
        val d = today()
        dao.insert(Task(title = title.trim(), subject = subject, daily = daily, dueDay = d, createdDay = d, priority = if (high) 1 else 0))
        refresh()
    }
    suspend fun toggle(id: Long) {
        val t = dao.get(id) ?: return
        if (t.done) {
            dao.update(t.copy(done = false, doneDay = -1))
            if (t.doneDay >= 0) dao.bumpLog(t.doneDay, -1)
        } else {
            val d = today()
            dao.update(t.copy(done = true, doneDay = d))
            dao.ensureLog(d); dao.bumpLog(d, 1)
        }
        refresh()
    }
    suspend fun delete(id: Long) { dao.delete(id); refresh() }

    /** Spaced repetition: review tasks at +3, +7 and +21 days. */
    suspend fun markForRevision(t: Task) {
        listOf(3, 7, 21).forEach {
            val d = today() + it
            dao.insert(Task(title = "Revise: ${t.title.removePrefix("Revise: ")}", subject = "Revision", dueDay = d, createdDay = d))
        }
        refresh()
    }
    suspend fun addExam(name: String, day: Long) { dao.insertExam(Exam(name = name, dateDay = day)); refresh() }
    suspend fun deleteExam(id: Long) { dao.deleteExam(id); refresh() }
    suspend fun setSyllabus(id: Long, pct: Int) { dao.setSyllabus(id, pct); refresh() }
    suspend fun logSession(subject: String, minutes: Int) {
        if (minutes >= 1) dao.insertSession(FocusSession(subject = subject, minutes = minutes, day = today()))
    }
    suspend fun resetDaily() { dao.resetDaily(); refresh() }
    private suspend fun refresh() { TodoWidget().updateAll(ctx); CompactWidget().updateAll(ctx) }
}

// ---- Preferences (DataStore): theme + daily goals ----
val Context.ds by preferencesDataStore("settings")
private val THEME = intPreferencesKey("theme")
private val G_TASKS = intPreferencesKey("goal_tasks")
private val G_MIN = intPreferencesKey("goal_minutes")

fun Context.themeFlow(): Flow<Int> = ds.data.map { it[THEME] ?: 0 }
suspend fun Context.saveTheme(i: Int) { ds.edit { it[THEME] = i } }

data class Goals(val tasks: Int = 5, val minutes: Int = 120)
fun Context.goalsFlow(): Flow<Goals> = ds.data.map { Goals(it[G_TASKS] ?: 5, it[G_MIN] ?: 120) }
suspend fun Context.saveGoals(g: Goals) { ds.edit { it[G_TASKS] = g.tasks; it[G_MIN] = g.minutes } }

/** Consecutive days on which every non-zero daily target was met. Today only counts once met. */
fun computeStreak(today: Long, tasksByDay: Map<Long, Int>, minsByDay: Map<Long, Int>, g: Goals): Int {
    if (g.tasks == 0 && g.minutes == 0) return 0
    fun met(d: Long) = (g.tasks == 0 || (tasksByDay[d] ?: 0) >= g.tasks) &&
            (g.minutes == 0 || (minsByDay[d] ?: 0) >= g.minutes)
    var d = if (met(today)) today else today - 1
    var n = 0
    while (met(d)) { n++; d-- }
    return n
}
