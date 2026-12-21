package com.workouttracker.app.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.workouttracker.app.domain.fmtDuration
import com.workouttracker.app.timer.TimerBus
import com.workouttracker.app.timer.TimerKind
import com.workouttracker.app.timer.TimerState
import kotlinx.coroutines.delay

@Composable
fun TimerPanel(state: TimerState, modifier: Modifier = Modifier) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { now = System.currentTimeMillis(); delay(200) }
    }
    val cs = MaterialTheme.colorScheme
    val remainingSec = ((state.remainingMs(now) + 999) / 1000).toInt()
    val phaseFraction = 1f - state.remainingMs(now) / (state.phase.seconds * 1000f)
    val hard = state.kind == TimerKind.RUN && state.phase.hard
    val accent = when {
        state.finished -> cs.primary
        state.kind == TimerKind.REST -> cs.secondary
        hard -> cs.tertiary
        else -> cs.primary
    }
    val isRun = state.kind == TimerKind.RUN
    var expanded by rememberSaveable { mutableStateOf(true) }
    val big = isRun && expanded

    // Keep the screen awake while the big run view is showing, so it stays readable mid-run.
    val view = LocalView.current
    DisposableEffect(big) {
        view.keepScreenOn = big
        onDispose { view.keepScreenOn = false }
    }

    val swipe = Modifier.pointerInput(isRun) {
        if (isRun) {
            var total = 0f
            detectVerticalDragGestures(
                onDragStart = { total = 0f },
                onDragEnd = {
                    if (total > 60f) expanded = false
                    if (total < -60f) expanded = true
                },
            ) { _, dy -> total += dy }
        }
    }

    if (big) {
        BigRunTimer(state, now, remainingSec, accent, modifier.then(swipe), onCollapse = { expanded = false })
        return
    }

    Column(
        modifier.fillMaxWidth().background(cs.surfaceContainerHigh).then(swipe).animateContentSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isRun) {
                IconButton(onClick = { expanded = true }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.KeyboardArrowUp, "Expand timer")
                }
                Spacer(Modifier.width(4.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        state.finished && state.kind == TimerKind.REST -> "Rest over. Next set!"
                        state.finished -> "Run complete. Nice work!"
                        state.kind == TimerKind.REST -> "Rest"
                        else -> state.phase.label
                    },
                    style = MaterialTheme.typography.labelLarge, color = accent,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        fmtDuration(remainingSec), fontSize = 30.sp, fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                    )
                    if (state.kind == TimerKind.RUN && !state.finished) {
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "${fmtDuration(state.totalRemainingSec(now))} total left",
                            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }
            }
            if (!state.finished) {
                if (state.kind == TimerKind.REST) {
                    TextButton(onClick = { TimerBus.adjust(-15) }) { Text("−15") }
                    TextButton(onClick = { TimerBus.adjust(15) }) { Text("+15") }
                } else {
                    FilledTonalIconButton(onClick = { TimerBus.togglePause() }) {
                        Icon(if (state.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause, "Pause")
                    }
                    IconButton(onClick = { TimerBus.skip() }) { Icon(Icons.Filled.SkipNext, "Skip phase") }
                }
            }
            IconButton(onClick = { TimerBus.stop() }) { Icon(Icons.Filled.Close, "Stop timer") }
        }
        Spacer(Modifier.height(6.dp))
        PhaseBar(state, now, phaseFraction, accent, 6.dp)
    }
}

@Composable
private fun PhaseBar(state: TimerState, now: Long, phaseFraction: Float, accent: Color, h: androidx.compose.ui.unit.Dp) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().height(h).clip(RoundedCornerShape(50)), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        if (state.kind == TimerKind.RUN && state.phases.size > 1) {
            state.phases.forEachIndexed { i, p ->
                val f = when {
                    i < state.index || state.finished -> 1f
                    i == state.index -> phaseFraction
                    else -> 0f
                }
                Row(
                    Modifier.weight(p.seconds.toFloat()).height(h)
                        .background(if (p.hard) cs.tertiary.copy(alpha = 0.25f) else cs.surfaceVariant)
                ) {
                    if (f > 0f) Spacer(
                        Modifier.weight(f.coerceIn(0.001f, 1f)).height(h)
                            .background(if (p.hard) cs.tertiary else cs.primary)
                    )
                    if (f < 1f) Spacer(Modifier.weight((1f - f).coerceAtLeast(0.001f)))
                }
            }
        } else {
            ProgressBar(if (state.finished) 1f else phaseFraction, color = accent, height = h)
        }
    }
}

/** Full-size run timer: big, glanceable numbers while you're on the treadmill. */
@Composable
private fun BigRunTimer(
    state: TimerState, now: Long, remainingSec: Int, accent: Color, modifier: Modifier, onCollapse: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val phaseFraction = 1f - state.remainingMs(now) / (state.phase.seconds * 1000f)
    val next = state.phases.getOrNull(state.index + 1)
    val elapsed = state.totalSec - state.totalRemainingSec(now)
    Column(
        modifier.fillMaxWidth().background(cs.surfaceContainerHigh).animateContentSize()
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Grab handle + collapse
        Box(
            Modifier.fillMaxWidth().clickable(onClick = onCollapse).padding(vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.width(40.dp).height(4.dp).clip(RoundedCornerShape(50)).background(cs.outlineVariant))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Icon(Icons.Filled.KeyboardArrowDown, "Collapse timer", tint = cs.onSurfaceVariant)
            }
        }
        Text(
            if (state.finished) "Run complete" else state.phase.label.uppercase(),
            fontSize = 30.sp, fontWeight = FontWeight.Bold, color = accent, textAlign = TextAlign.Center,
        )
        Text(
            if (state.finished) "Nice work!" else fmtDuration(remainingSec),
            fontSize = if (state.finished) 40.sp else 104.sp, fontWeight = FontWeight.Bold, color = cs.onSurface,
            lineHeight = 110.sp, textAlign = TextAlign.Center,
        )
        if (!state.finished) {
            Text(
                next?.let { "Next: ${it.label.replace(Regex(" \\d+/\\d+$"), "").lowercase()} ${fmtDuration(it.seconds)}" } ?: "Last one. Finish strong",
                style = MaterialTheme.typography.titleLarge, color = cs.onSurfaceVariant,
            )
            if (state.paused) {
                Spacer(Modifier.height(4.dp))
                Text("Paused", style = MaterialTheme.typography.titleMedium, color = cs.secondary)
            }
        }
        Spacer(Modifier.height(16.dp))
        PhaseBar(state, now, if (state.finished) 1f else phaseFraction, accent, 12.dp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            Text("${fmtDuration(elapsed)} done", style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Text(
                "${fmtDuration(state.totalRemainingSec(now))} left",
                style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            OutlinedIconButton(onClick = { TimerBus.stop() }, modifier = Modifier.size(60.dp)) {
                Icon(Icons.Filled.Close, "Stop timer", Modifier.size(28.dp))
            }
            if (!state.finished) {
                FilledIconButton(onClick = { TimerBus.togglePause() }, modifier = Modifier.size(84.dp)) {
                    Icon(
                        if (state.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        if (state.paused) "Resume" else "Pause", Modifier.size(44.dp),
                    )
                }
                OutlinedIconButton(onClick = { TimerBus.skip() }, modifier = Modifier.size(60.dp)) {
                    Icon(Icons.Filled.SkipNext, "Skip phase", Modifier.size(28.dp))
                }
            }
        }
    }
}
