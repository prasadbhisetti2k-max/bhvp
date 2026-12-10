package com.example.studyplanner

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.lifecycle.lifecycleScope
import com.example.studyplanner.data.FILTERS
import com.example.studyplanner.data.themeFlow
import com.example.studyplanner.ui.AppTheme
import com.example.studyplanner.widget.*
import kotlinx.coroutines.launch

/** Opened by the launcher when a widget is placed or reconfigured. */
class ConfigActivity : ComponentActivity() {
    private var initial by mutableStateOf<WidgetCfg?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        val id = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }

        lifecycleScope.launch {
            val gid = GlanceAppWidgetManager(this@ConfigActivity).getGlanceIdBy(id)
                        initial = readCfg(getAppWidgetState(this@ConfigActivity, androidx.glance.state.PreferencesGlanceStateDefinition, gid))
        }
        setContent {
            val theme by applicationContext.themeFlow().collectAsState(initial = 0)
            AppTheme(theme) {
                Surface(Modifier.fillMaxSize()) {
                    initial?.let { ConfigScreen(it) { cfg -> save(id, cfg) } }
                }
            }
        }
    }

    private fun save(id: Int, cfg: WidgetCfg) {
        lifecycleScope.launch {
            val gid = GlanceAppWidgetManager(this@ConfigActivity).getGlanceIdBy(id)
            updateAppWidgetState(this@ConfigActivity, gid) { p ->
                p[K_ALPHA] = cfg.transparency; p[K_RADIUS] = cfg.radius; p[K_FONT] = cfg.fontScale; p[K_FILTER] = cfg.filter
            }
            val provider = AppWidgetManager.getInstance(this@ConfigActivity).getAppWidgetInfo(id)?.provider?.className.orEmpty()
            if (provider.endsWith("CompactWidgetReceiver")) CompactWidget().update(this@ConfigActivity, gid)
            else TodoWidget().update(this@ConfigActivity, gid)
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
            finish()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConfigScreen(start: WidgetCfg, onSave: (WidgetCfg) -> Unit) {
    var alpha by remember { mutableFloatStateOf(start.transparency.toFloat()) }
    var radius by remember { mutableFloatStateOf(start.radius.toFloat()) }
    var font by remember { mutableFloatStateOf(start.fontScale.toFloat()) }
    var filter by remember { mutableStateOf(start.filter) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp).systemBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Customize widget", style = MaterialTheme.typography.headlineSmall)
        Text("Background transparency: ${alpha.toInt()}%")
        Slider(alpha, { alpha = it }, valueRange = 0f..100f)
        Text("Corner radius: ${radius.toInt()} dp")
        Slider(radius, { radius = it }, valueRange = 0f..32f)
        Text("Font size: ${font.toInt()}%")
        Slider(font, { font = it }, valueRange = 80f..150f)
        Text("Show")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FILTERS.forEach { f -> FilterChip(filter == f, { filter = f }, { Text(if (f == "Revision") "Today's Revision" else f) }) }
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = { onSave(WidgetCfg(alpha.toInt(), radius.toInt(), font.toInt(), filter)) }, modifier = Modifier.fillMaxWidth()) {
            Text("Save")
        }
    }
}
