package com.example.studyplanner.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.studyplanner.MainActivity
import com.example.studyplanner.data.Repository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow

data class TimerUi(val running: Boolean = false, val focus: Boolean = true, val remainingSec: Int = 0, val subject: String = "")
object FocusTimer { val state = MutableStateFlow(TimerUi()) }

class FocusService : Service() {
    companion object {
        const val ACTION_START = "start"
        const val ACTION_STOP = "stop"
        const val EXTRA_FOCUS = "focus"; const val EXTRA_BREAK = "break"
        const val EXTRA_SUBJECT = "subject"; const val EXTRA_DND = "dnd"
        private const val CH = "focus_timer"; private const val CH_ALERT = "focus_alert"
        private const val NID = 1

        fun start(ctx: Context, focusMin: Int, breakMin: Int, subject: String, dnd: Boolean) {
            ctx.startForegroundService(
                Intent(ctx, FocusService::class.java).setAction(ACTION_START)
                    .putExtra(EXTRA_FOCUS, focusMin).putExtra(EXTRA_BREAK, breakMin)
                    .putExtra(EXTRA_SUBJECT, subject).putExtra(EXTRA_DND, dnd)
            )
        }
        fun stop(ctx: Context) {
            ctx.startService(Intent(ctx, FocusService::class.java).setAction(ACTION_STOP))
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    private var startedAt = 0L
    private var focusPhase = true
    private var subject = "Study"
    private var focusMin = 25
    private var prevFilter = -1
    private val nm by lazy { getSystemService(NotificationManager::class.java) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { scope.launch { stopEarly() }; return START_NOT_STICKY }
        if (job?.isActive == true) return START_NOT_STICKY

        focusMin = intent?.getIntExtra(EXTRA_FOCUS, 25) ?: 25
        val breakMin = intent?.getIntExtra(EXTRA_BREAK, 5) ?: 5
        subject = intent?.getStringExtra(EXTRA_SUBJECT) ?: "Study"
        val dnd = intent?.getBooleanExtra(EXTRA_DND, false) ?: false

        createChannels()
        ServiceCompat.startForeground(
            this, NID, notification("Focus · $subject", System.currentTimeMillis() + focusMin * 60_000L),
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        )
        if (dnd && nm.isNotificationPolicyAccessGranted) {
            prevFilter = nm.currentInterruptionFilter
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
        }
        job = scope.launch {
            runPhase(true, focusMin)
            Repository(applicationContext).logSession(subject, focusMin)
            restoreDnd()
            alert("Focus session complete", if (breakMin > 0) "Take a $breakMin min break." else "Nice work!")
            if (breakMin > 0) {
                runPhase(false, breakMin)
                alert("Break over", "Ready for the next session?")
            }
            finishService()
        }
        return START_NOT_STICKY
    }

    private suspend fun runPhase(focus: Boolean, minutes: Int) {
        focusPhase = focus
        startedAt = System.currentTimeMillis()
        val endAt = startedAt + minutes * 60_000L
        nm.notify(NID, notification(if (focus) "Focus · $subject" else "Break time", endAt))
        while (true) {
            val left = ((endAt - System.currentTimeMillis()) / 1000).toInt()
            FocusTimer.state.value = TimerUi(true, focus, maxOf(left, 0), subject)
            if (left <= 0) break
            delay(1000)
        }
    }

    private suspend fun stopEarly() {
        val j = job
        if (j == null || !j.isActive) { finishService(); return }
        j.cancelAndJoin()
        val elapsed = ((System.currentTimeMillis() - startedAt) / 60_000L).toInt()
        if (focusPhase && elapsed >= 1) Repository(applicationContext).logSession(subject, elapsed)
        finishService()
    }

    private fun finishService() {
        restoreDnd()
        FocusTimer.state.value = TimerUi()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun restoreDnd() {
        if (prevFilter != -1) { nm.setInterruptionFilter(prevFilter); prevFilter = -1 }
    }

    private fun createChannels() {
        nm.createNotificationChannel(NotificationChannel(CH, "Focus timer", NotificationManager.IMPORTANCE_LOW))
        nm.createNotificationChannel(NotificationChannel(CH_ALERT, "Focus alerts", NotificationManager.IMPORTANCE_HIGH))
    }

    private fun notification(title: String, endAt: Long): Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(
            this, 1, Intent(this, FocusService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CH)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText("Study Planner")
            .setOngoing(true).setOnlyAlertOnce(true)
            .setUsesChronometer(true).setChronometerCountDown(true).setWhen(endAt).setShowWhen(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            .addAction(0, "Stop", stop)
            .build()
    }

    private fun alert(title: String, text: String) {
        nm.notify(2, NotificationCompat.Builder(this, CH_ALERT)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title).setContentText(text).setAutoCancel(true).build())
    }

    override fun onDestroy() {
        restoreDnd()
        scope.cancel()
        super.onDestroy()
    }
}
