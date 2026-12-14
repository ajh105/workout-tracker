package com.workouttracker.app.timer

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.workouttracker.app.MainActivity
import com.workouttracker.app.R
import com.workouttracker.app.domain.Phase
import com.workouttracker.app.domain.fmtDuration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class TimerKind { REST, RUN }

data class TimerState(
    val kind: TimerKind,
    val title: String,
    val phases: List<Phase>,
    val index: Int,
    val phaseEndsAt: Long,
    val pausedRemainingMs: Long? = null,
    val finished: Boolean = false,
) {
    val phase: Phase get() = phases[index]
    val paused: Boolean get() = pausedRemainingMs != null
    fun remainingMs(now: Long = System.currentTimeMillis()): Long =
        pausedRemainingMs ?: (phaseEndsAt - now).coerceAtLeast(0)
    fun totalRemainingSec(now: Long = System.currentTimeMillis()): Int =
        ((remainingMs(now) / 1000) + phases.drop(index + 1).sumOf { it.seconds }).toInt()
    val totalSec: Int get() = phases.sumOf { it.seconds }
}

/** In-process timer state, shared by the UI and the foreground service. */
object TimerBus {
    private val _state = MutableStateFlow<TimerState?>(null)
    val state: StateFlow<TimerState?> = _state.asStateFlow()

    internal fun set(s: TimerState?) { _state.value = s }

    fun startRest(context: Context, seconds: Int, title: String) {
        if (seconds <= 0) return
        // Never interrupt a running interval session with a rest timer.
        if (_state.value?.kind == TimerKind.RUN && _state.value?.finished == false) return
        _state.value = TimerState(
            TimerKind.REST, title, listOf(Phase("Rest", seconds, false)), 0,
            System.currentTimeMillis() + seconds * 1000L,
        )
        ensureService(context)
    }

    fun startRun(context: Context, title: String, phases: List<Phase>) {
        if (phases.isEmpty()) return
        _state.value = TimerState(
            TimerKind.RUN, title, phases, 0, System.currentTimeMillis() + phases[0].seconds * 1000L,
        )
        ensureService(context)
    }

    fun adjust(deltaSec: Int) {
        val s = _state.value ?: return
        _state.value = if (s.paused) s.copy(pausedRemainingMs = (s.pausedRemainingMs!! + deltaSec * 1000L).coerceAtLeast(0))
        else s.copy(phaseEndsAt = s.phaseEndsAt + deltaSec * 1000L)
    }

    fun togglePause() {
        val s = _state.value ?: return
        _state.value = if (s.paused) s.copy(phaseEndsAt = System.currentTimeMillis() + s.pausedRemainingMs!!, pausedRemainingMs = null)
        else s.copy(pausedRemainingMs = s.remainingMs())
    }

    fun skip() {
        val s = _state.value ?: return
        _state.value = if (s.paused) s.copy(pausedRemainingMs = 0) else s.copy(phaseEndsAt = System.currentTimeMillis())
    }

    fun stop() { _state.value = null }

    private fun ensureService(context: Context) {
        ContextCompat.startForegroundService(context, Intent(context, TimerService::class.java))
    }
}

class TimerService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var loop: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val tone by lazy { runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90) }.getOrNull() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        val s = TimerBus.state.value
        ServiceCompat.startForeground(
            this, NOTIF_ID, buildNotification(s),
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
        )
        acquireWakeLock()
        if (loop?.isActive != true) loop = scope.launch { tick() }
        return START_NOT_STICKY
    }

    private suspend fun tick() {
        var lastNotified = ""
        var finishedAt = 0L
        while (scope.isActive) {
            val s = TimerBus.state.value ?: break
            val now = System.currentTimeMillis()
            if (s.finished) {
                if (finishedAt == 0L) finishedAt = now
                // Leave the "done" state visible briefly, then clear it.
                if (now - finishedAt > 4000) { TimerBus.set(null); break }
            } else if (!s.paused && now >= s.phaseEndsAt) {
                if (s.index + 1 < s.phases.size) {
                    val next = s.phases[s.index + 1]
                    TimerBus.set(s.copy(index = s.index + 1, phaseEndsAt = now + next.seconds * 1000L))
                    alert(if (next.hard) Alert.HARD else Alert.EASY)
                } else {
                    TimerBus.set(s.copy(finished = true, pausedRemainingMs = 0))
                    alert(Alert.DONE)
                }
            }
            val cur = TimerBus.state.value
            val text = cur?.let { "${it.index}-${it.remainingMs(now) / 1000}-${it.paused}-${it.finished}" } ?: ""
            if (text != lastNotified) {
                lastNotified = text
                getSystemService(NotificationManager::class.java).notify(NOTIF_ID, buildNotification(cur))
            }
            delay(250)
        }
        stopSelfCleanly()
    }

    private fun stopSelfCleanly() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private enum class Alert { EASY, HARD, DONE }

    private fun alert(kind: Alert) {
        val pattern = when (kind) {
            Alert.HARD -> longArrayOf(0, 400, 150, 400)
            Alert.EASY -> longArrayOf(0, 700)
            Alert.DONE -> longArrayOf(0, 300, 120, 300, 120, 600)
        }
        val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= 31) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION") getSystemService(Vibrator::class.java)
        }
        vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
        tone?.startTone(if (kind == Alert.DONE) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP2, 400)
    }

    @SuppressLint("WakelockTimeout")
    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "WorkoutTracker:timer")
            .apply { acquire(3 * 60 * 60 * 1000L) }
    }

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Workout timer", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Rest and run interval timer"
                    setShowBadge(false)
                }
            )
        }
    }

    private fun buildNotification(s: TimerState?): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val title = when {
            s == null -> "Timer"
            s.finished -> if (s.kind == TimerKind.REST) "Rest over. Next set!" else "Run complete. Nice work!"
            s.kind == TimerKind.REST -> "Rest · ${fmtDuration((s.remainingMs() / 1000).toInt())}"
            else -> "${s.phase.label} · ${fmtDuration((s.remainingMs() / 1000).toInt())}"
        }
        val text = when {
            s == null || s.finished -> s?.title ?: ""
            s.kind == TimerKind.RUN -> "${s.title} · ${fmtDuration(s.totalRemainingSec())} left" + if (s.paused) " · paused" else ""
            else -> s.title + if (s.paused) " · paused" else ""
        }
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(s != null && !s.finished)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(open)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    override fun onDestroy() {
        wakeLock?.let { if (it.isHeld) it.release() }
        tone?.release()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "timer"
        private const val NOTIF_ID = 42
    }
}
