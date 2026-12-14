package com.workouttracker.app.ui.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workouttracker.app.data.ExerciseType
import com.workouttracker.app.domain.Progression
import com.workouttracker.app.domain.fmtDuration
import com.workouttracker.app.domain.fmtMiles
import com.workouttracker.app.domain.fmtPace
import com.workouttracker.app.domain.fmtWeight
import com.workouttracker.app.ui.LocalApp
import com.workouttracker.app.ui.components.ChartPoint
import com.workouttracker.app.ui.components.ConfirmDialog
import com.workouttracker.app.ui.components.EmptyState
import com.workouttracker.app.ui.components.LineChart
import com.workouttracker.app.ui.components.SectionCard
import com.workouttracker.app.ui.components.SectionTitle
import com.workouttracker.app.ui.components.fmt1
import com.workouttracker.app.ui.components.fmtDay
import com.workouttracker.app.ui.components.fmtShortDay
import kotlin.math.roundToInt

@Composable
fun ExerciseDetailScreen(exerciseId: Long) {
    val app = LocalApp.current
    val repo = app.repo
    val exercise by repo.dao.observeExercise(exerciseId).collectAsStateWithLifecycle(null)
    val rows by repo.dao.observeSetHistory(exerciseId).collectAsStateWithLifecycle(emptyList())
    val runs by repo.dao.observeRuns().collectAsStateWithLifecycle(emptyList())
    val settings by repo.prefs.state.collectAsStateWithLifecycle()
    var menu by remember { mutableStateOf(false) }
    var edit by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf(false) }
    var metric by remember { mutableIntStateOf(0) }

    val ex = exercise ?: return
    val sessions = Progression.sessions(rows)
    val unit = settings.unit

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = { app.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                title = { Text(ex.name) },
                actions = {
                    IconButton(onClick = { edit = true }) { Icon(Icons.Filled.Edit, "Edit") }
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "More") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Delete exercise") }, onClick = { menu = false; delete = true })
                    }
                },
            )
        },
    ) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (ex.notes.isNotBlank()) item {
                Text(ex.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (ex.type == ExerciseType.RUN) {
                val withData = runs.filter { (it.distance ?: 0.0) > 0 && (it.durationSec ?: 0) > 0 }
                item {
                    SectionCard {
                        Text("Pace (min/mi)", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        LineChart(
                            withData.map { ChartPoint(it.epochDay.toFloat(), it.durationSec!! / it.distance!!.toFloat(), fmtShortDay(it.epochDay)) },
                            formatY = { fmtDuration(it.roundToInt()) }, invertY = true,
                            targetY = settings.targetRunSec / settings.targetRunDistance.toFloat(),
                        )
                        Text("Dashed line = test pace. Lower is faster.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                item {
                    SectionCard {
                        Text("Distance (mi)", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        LineChart(withData.map { ChartPoint(it.epochDay.toFloat(), it.distance!!.toFloat(), fmtShortDay(it.epochDay)) }, color = MaterialTheme.colorScheme.secondary)
                    }
                }
                item { SectionTitle("Run log") }
                if (runs.isEmpty()) item { EmptyState(Icons.Filled.ShowChart, "No runs yet", "Mark a run done in a workout and it shows up here.") }
                items(runs.reversed(), key = { "${it.sessionId}-${it.epochDay}-${it.durationSec}" }) { r ->
                    SectionCard {
                        Text(fmtDay(r.epochDay), style = MaterialTheme.typography.titleSmall)
                        Text(
                            buildString {
                                append("Stage ${r.runStage ?: "–"}")
                                r.distance?.let { append(" · ${fmtMiles(it)} mi") }
                                r.durationSec?.let { append(" · ${fmtDuration(it)}") }
                                if (r.distance != null && r.durationSec != null && r.distance > 0) append(" · ${fmtPace(r.durationSec, r.distance)}")
                                r.effort?.let { append(" · " + listOf("Easy", "Moderate", "Hard")[it - 1]) }
                            },
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                val prs = Progression.prs(sessions)
                if (sessions.isEmpty()) {
                    item { EmptyState(Icons.Filled.ShowChart, "No history yet", "Check off sets of ${ex.name} in a workout and your progress shows up here.") }
                } else {
                    item {
                        val metrics = when (ex.type) {
                            ExerciseType.WEIGHT -> listOf("Est. 1RM", "Top weight", "Volume")
                            ExerciseType.BODYWEIGHT -> listOf("Best set", "Total reps")
                            else -> listOf("Assistance", "Best set")
                        }
                        val m = metric.coerceIn(0, metrics.lastIndex)
                        SectionCard {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                metrics.forEachIndexed { i, label -> FilterChip(selected = m == i, onClick = { metric = i }, label = { Text(label) }) }
                            }
                            Spacer(Modifier.height(8.dp))
                            val pts = sessions.map { s ->
                                val y = when (ex.type) {
                                    ExerciseType.WEIGHT -> when (m) {
                                        0 -> s.sets.maxOf { Progression.e1rm(it.weight, it.reps) }
                                        1 -> s.sets.maxOf { it.weight }
                                        else -> s.sets.sumOf { it.weight * it.reps }
                                    }
                                    ExerciseType.BODYWEIGHT -> if (m == 0) s.sets.maxOf { it.reps }.toDouble() else s.sets.sumOf { it.reps }.toDouble()
                                    else -> if (m == 0) s.sets.minOf { it.weight } else s.sets.maxOf { it.reps }.toDouble()
                                }
                                ChartPoint(s.epochDay.toFloat(), y.toFloat(), fmtShortDay(s.epochDay))
                            }
                            LineChart(pts, invertY = ex.type == ExerciseType.ASSISTED && m == 0)
                            if (ex.type == ExerciseType.ASSISTED && m == 0) {
                                Text("Less assistance = stronger. 0 = bodyweight.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (prs != null) item {
                        SectionCard {
                            Text("Personal records", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            if (ex.type == ExerciseType.WEIGHT) {
                                Row(Modifier.fillMaxWidth()) {
                                    Stat("Est. 1RM", "${fmt1(prs.bestE1rm.toFloat())} $unit", Modifier.weight(1f))
                                    Stat("Heaviest", "${fmtWeight(prs.heaviest)} $unit", Modifier.weight(1f))
                                    Stat("Best volume", fmtWeight(prs.bestVolume), Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(10.dp))
                                Text("Heaviest weight for each rep count", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                prs.bestByReps.forEach { (reps, w) ->
                                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                                        Text("$reps rep${if (reps == 1) "" else "s"}", Modifier.weight(1f))
                                        Text("${fmtWeight(w)} $unit", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            } else {
                                Row(Modifier.fillMaxWidth()) {
                                    Stat("Most reps (set)", "${prs.mostReps}", Modifier.weight(1f))
                                    if (ex.type == ExerciseType.ASSISTED) Stat("Least assistance", "${fmtWeight(sessions.minOf { s -> s.sets.minOf { it.weight } })} $unit", Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    item { SectionTitle("History") }
                    items(sessions.reversed(), key = { it.sessionId }) { s ->
                        SectionCard {
                            Text(fmtDay(s.epochDay), style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(4.dp))
                            s.sets.forEachIndexed { i, set ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                    Text("Set ${i + 1}", Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        when (ex.type) {
                                            ExerciseType.BODYWEIGHT -> "${set.reps} reps"
                                            ExerciseType.ASSISTED -> "${if (set.weight > 0) "−${fmtWeight(set.weight)} $unit" else "Bodyweight"} × ${set.reps}"
                                            else -> "${fmtWeight(set.weight)} $unit × ${set.reps}"
                                        },
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                            if (ex.type == ExerciseType.WEIGHT) {
                                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                                Text(
                                    "Volume ${fmtWeight(s.sets.sumOf { it.weight * it.reps })} $unit · Est. 1RM ${fmt1(s.sets.maxOf { Progression.e1rm(it.weight, it.reps) }.toFloat())}",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (edit) ExerciseEditDialog(ex, onSave = { app.launch { repo.saveExercise(it) } }, onDismiss = { edit = false })
    if (delete) ConfirmDialog(
        "Delete ${ex.name}?",
        "This also removes it from routines and deletes its logged sets. This can't be undone.",
        onConfirm = { app.launch { repo.deleteExercise(ex) }; app.back() },
        onDismiss = { delete = false },
    )
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
