package com.workouttracker.app.ui.components

import androidx.compose.foundation.background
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
    Column(
        modifier.fillMaxWidth().background(cs.surfaceContainerHigh).padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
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
        Row(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            if (state.kind == TimerKind.RUN && state.phases.size > 1) {
                state.phases.forEachIndexed { i, p ->
                    val f = when {
                        i < state.index || state.finished -> 1f
                        i == state.index -> phaseFraction
                        else -> 0f
                    }
                    Row(
                        Modifier.weight(p.seconds.toFloat()).height(6.dp)
                            .background(if (p.hard) cs.tertiary.copy(alpha = 0.25f) else cs.surfaceVariant)
                    ) {
                        if (f > 0f) Spacer(
                            Modifier.weight(f.coerceIn(0.001f, 1f)).height(6.dp)
                                .background(if (p.hard) cs.tertiary else cs.primary)
                        )
                        if (f < 1f) Spacer(Modifier.weight((1f - f).coerceAtLeast(0.001f)))
                    }
                }
            } else {
                ProgressBar(if (state.finished) 1f else phaseFraction, color = accent, height = 6.dp)
            }
        }
    }
}
