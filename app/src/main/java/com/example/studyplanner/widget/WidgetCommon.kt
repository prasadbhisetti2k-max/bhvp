package com.example.studyplanner.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.CheckBox
import androidx.glance.appwidget.CheckBoxDefaults
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import android.content.Context
import androidx.glance.GlanceId
import com.example.studyplanner.MainActivity
import com.example.studyplanner.QuickAddActivity
import com.example.studyplanner.data.Exam
import com.example.studyplanner.data.Repository
import com.example.studyplanner.data.Task

val K_ALPHA = intPreferencesKey("transparency")
val K_RADIUS = intPreferencesKey("radius")
val K_FONT = intPreferencesKey("font")
val K_FILTER = stringPreferencesKey("filter")

data class WidgetCfg(val transparency: Int = 15, val radius: Int = 20, val fontScale: Int = 100, val filter: String = "All")

fun readCfg(p: Preferences) = WidgetCfg(p[K_ALPHA] ?: 15, p[K_RADIUS] ?: 20, p[K_FONT] ?: 100, p[K_FILTER] ?: "All")

data class Pal(val bg: Color, val text: Color, val sub: Color, val accent: Color)

@Composable
fun WidgetContent(tasks: List<Task>, exam: Exam?, today: Long, cfg: WidgetCfg, pal: Pal, compact: Boolean) {
    val fs = cfg.fontScale / 100f
    val text = ColorProvider(pal.text)
    val accent = ColorProvider(pal.accent)
    Column(
        GlanceModifier.fillMaxSize()
            .background(ColorProvider(pal.bg.copy(alpha = 1f - cfg.transparency / 100f)))
            .cornerRadius(cfg.radius.dp)
            .padding(12.dp)
    ) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val badge = exam?.let {
                "${it.name}: ${it.dateDay - today} Days Left" + if (compact && it.syllabusPct > 0) " · ${it.syllabusPct}%" else ""
            } ?: "Study Planner"
            Text(
                text = badge,
                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = (15 * fs).sp, color = text),
                maxLines = if (compact) 2 else 1,
                modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity<MainActivity>())
            )
            if (!compact) {
                Text(
                    text = "+",
                    style = TextStyle(fontWeight = FontWeight.Bold, fontSize = (26 * fs).sp, color = accent),
                    modifier = GlanceModifier.padding(horizontal = 12.dp).clickable(actionStartActivity<QuickAddActivity>())
                )
            }
        }
        Spacer(GlanceModifier.height(6.dp))
        if (tasks.isEmpty()) {
            Text("All done!", style = TextStyle(color = ColorProvider(pal.sub), fontSize = (14 * fs).sp))
        } else if (compact) {
            tasks.forEach { TaskCheck(it, fs, pal) }
        } else {
            LazyColumn { items(tasks, itemId = { it.id }) { TaskCheck(it, fs, pal) } }
        }
    }
}

@Composable
private fun TaskCheck(t: Task, fs: Float, pal: Pal) {
    CheckBox(
        checked = false,
        onCheckedChange = actionRunCallback<ToggleAction>(actionParametersOf(ToggleAction.KEY to t.id)),
        text = (if (t.priority > 0) "! " else "") + t.title,
        style = TextStyle(color = ColorProvider(pal.text), fontSize = (14 * fs).sp),
        colors = CheckBoxDefaults.colors(checkedColor = ColorProvider(pal.accent), uncheckedColor = ColorProvider(pal.text)),
        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp)
    )
}

class ToggleAction : ActionCallback {
    companion object { val KEY = ActionParameters.Key<Long>("taskId") }
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[KEY] ?: return
        Repository(context).toggle(id)   // also refreshes both widgets
    }
}
