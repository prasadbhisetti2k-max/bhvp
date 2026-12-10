package com.example.studyplanner.widget

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import com.example.studyplanner.data.*
import com.example.studyplanner.ui.schemeFor
import kotlinx.coroutines.flow.first
import java.time.LocalDate

abstract class BaseWidget(private val compact: Boolean) : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dao = AppDb.get(context).dao()
        val today = LocalDate.now().toEpochDay()
        val all = dao.pending(today)
        val exam = dao.upcomingExams(today).firstOrNull()
        val dark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val s = schemeFor(context.themeFlow().first(), context, dark)
        val pal = Pal(s.surface, s.onSurface, s.onSurfaceVariant, s.primary)
        provideContent {
            val cfg = readCfg(currentState<Preferences>())
            val tasks = all.filter { matchesFilter(it, cfg.filter) }.let { if (compact) it.take(3) else it }
            WidgetContent(tasks, exam, today, cfg, pal, compact)
        }
    }
}

class TodoWidget : BaseWidget(false)
class CompactWidget : BaseWidget(true)

class TodoWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodoWidget()
}
class CompactWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CompactWidget()
}
