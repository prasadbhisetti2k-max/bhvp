package com.example.studyplanner.ui

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.studyplanner.data.SUBJECTS
import com.example.studyplanner.service.FocusService
import com.example.studyplanner.service.FocusTimer

@Composable
fun FocusScreen() {
    val ctx = LocalContext.current
    val st by FocusTimer.state.collectAsStateWithLifecycle()
    var subject by remember { mutableIntStateOf(0) }
    var preset by remember { mutableIntStateOf(0) }
    var dnd by remember { mutableStateOf(false) }
    var dndHint by remember { mutableStateOf(false) }
    val presets = listOf(25 to 5, 50 to 10)

    fun begin() = FocusService.start(ctx, presets[preset].first, presets[preset].second, SUBJECTS[subject], dnd)
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { begin() }

    Column(
        Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        if (st.running) {
            Text(if (st.focus) "Focus · ${st.subject}" else "Break", style = MaterialTheme.typography.titleLarge)
            Text("%02d:%02d".format(st.remainingSec / 60, st.remainingSec % 60), style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary)
            Button(onClick = { FocusService.stop(ctx) }) { Text("Stop") }
        } else {
            Text("Focus timer", style = MaterialTheme.typography.titleLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(SUBJECTS) { i, s -> FilterChip(subject == i, { subject = i }, { Text(s) }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEachIndexed { i, p ->
                    FilterChip(preset == i, { preset = i }, { Text("${p.first} / ${p.second} min") })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Do Not Disturb while focusing", Modifier.weight(1f))
                Switch(dnd, { on ->
                    val granted = ctx.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
                    if (on && !granted) {
                        dndHint = true
                        ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } else { dnd = on; dndHint = false }
                })
            }
            if (dndHint) Text("Allow Study Planner under Do Not Disturb access, come back and switch this on again.",
                style = MaterialTheme.typography.bodySmall)
            Button(onClick = {
                if (Build.VERSION.SDK_INT >= 33 &&
                    ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                    permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else begin()
            }) { Text("Start") }
        }
    }
}
