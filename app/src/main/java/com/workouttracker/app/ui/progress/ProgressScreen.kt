package com.workouttracker.app.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workouttracker.app.data.SessionStatus
import com.workouttracker.app.data.TestResult
import com.workouttracker.app.domain.Goals
import com.workouttracker.app.domain.fmtDuration
import com.workouttracker.app.domain.fmtMiles
import com.workouttracker.app.domain.fmtWeight
import com.workouttracker.app.ui.LocalApp
import com.workouttracker.app.ui.components.BarChart
import com.workouttracker.app.ui.components.ChartPoint
import com.workouttracker.app.ui.components.ConfirmDialog
import com.workouttracker.app.ui.components.LineChart
import com.workouttracker.app.ui.components.LogBodyWeightDialog
import com.workouttracker.app.ui.components.LogTestDialog
import com.workouttracker.app.ui.components.SectionCard
import com.workouttracker.app.ui.components.SectionTitle
import com.workouttracker.app.ui.components.fmtDay
import com.workouttracker.app.ui.components.fmtShortDay
import com.workouttracker.app.ui.components.weekStart
import com.workouttracker.app.ui.home.AssessmentCard
import java.time.LocalDate

@Composable
fun ProgressScreen() {
    val app = LocalApp.current
    val repo = app.repo
    val settings by repo.prefs.state.collectAsStateWithLifecycle()
    val tests by repo.dao.observeTests().collectAsStateWithLifecycle(emptyList())
    val runs by repo.dao.observeRuns().collectAsStateWithLifecycle(emptyList())
    val weights by repo.dao.observeBodyWeights().collectAsStateWithLifecycle(emptyList())
    val sessions by repo.dao.observeSessions().collectAsStateWithLifecycle(emptyList())
    val exercises by repo.dao.observeExercises().collectAsStateWithLifecycle(emptyList())
    var showTest by remember { mutableStateOf(false) }
    var showWeight by remember { mutableStateOf(false) }
    var deleteTest by remember { mutableStateOf<TestResult?>(null) }
    val today = LocalDate.now()
    val status = Goals.status(tests, runs, settings, today.toEpochDay())

    Scaffold(topBar = { TopAppBar(title = { Text("Progress") }) }) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { AssessmentCard(status, settings) }

            item {
                SectionTitle("Mock tests") {
                    TextButton(onClick = { showTest = true }) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Log test") }
                }
            }
            item {
                SectionCard {
                    Text("Push-ups", style = MaterialTheme.typography.titleSmall)
                    LineChart(
                        tests.filter { it.pushups != null }.map { ChartPoint(it.epochDay.toFloat(), it.pushups!!.toFloat(), fmtShortDay(it.epochDay)) },
                        height = 120.dp, targetY = settings.targetPushups.toFloat(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Sit-ups (60 s)", style = MaterialTheme.typography.titleSmall)
                    LineChart(
                        tests.filter { it.situps != null }.map { ChartPoint(it.epochDay.toFloat(), it.situps!!.toFloat(), fmtShortDay(it.epochDay)) },
                        height = 120.dp, targetY = settings.targetSitups.toFloat(), color = MaterialTheme.colorScheme.secondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("${fmtMiles(settings.targetRunDistance)} mi time (actual or estimated)", style = MaterialTheme.typography.titleSmall)
                    val runPts = tests.filter { it.runSec != null && (it.runDistance ?: 0.0) > 0 }.map {
                        val sec = com.workouttracker.app.domain.Progression.predictSec(it.runDistance!!, it.runSec!!, settings.targetRunDistance)
                        ChartPoint(it.epochDay.toFloat(), sec.toFloat(), fmtShortDay(it.epochDay))
                    }
                    LineChart(
                        runPts, height = 120.dp, targetY = settings.targetRunSec.toFloat(), invertY = true,
                        color = MaterialTheme.colorScheme.tertiary, formatY = { fmtDuration(it.toInt()) },
                    )
                    Text("Dashed lines are your targets.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(tests.reversed(), key = { "t${it.id}" }) { t ->
                SectionCard(contentPadding = PaddingValues(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(fmtDay(t.epochDay) + if (t.notes.isNotBlank()) " · ${t.notes}" else "", style = MaterialTheme.typography.titleSmall)
                            Text(
                                listOfNotNull(
                                    t.pushups?.let { "$it push-ups" },
                                    t.situps?.let { "$it sit-ups" },
                                    if (t.runSec != null && t.runDistance != null) "${fmtMiles(t.runDistance)} mi in ${fmtDuration(t.runSec)}" else null,
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { deleteTest = t }) { Icon(Icons.Filled.Close, "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }

            item {
                SectionTitle("Consistency") {}
            }
            item {
                val start = today.weekStart()
                val weeks = (7 downTo 0).map { w ->
                    val ws = start.minusWeeks(w.toLong())
                    val n = sessions.count { it.status == SessionStatus.DONE && it.epochDay >= ws.toEpochDay() && it.epochDay < ws.plusDays(7).toEpochDay() }
                    fmtShortDay(ws.toEpochDay()).substringAfter(' ').let { if (w == 0) "Now" else fmtShortDay(ws.toEpochDay()) } to n
                }
                val total = sessions.count { it.status == SessionStatus.DONE }
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Workouts per week", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text("$total total", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(8.dp))
                    BarChart(weeks, settings.weeklyTarget)
                    Text(
                        "Goal: ${settings.weeklyTarget} a week. Long-term consistency beats perfect weeks.",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                SectionTitle("Body weight") {
                    TextButton(onClick = { showWeight = true }) { Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Log") }
                }
            }
            item {
                SectionCard {
                    val latest = weights.lastOrNull()
                    if (latest != null) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("${fmtWeight(latest.weight)} ${settings.unit}", style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.width(8.dp))
                            val first = weights.first()
                            val diff = latest.weight - first.weight
                            if (weights.size > 1) Text(
                                (if (diff >= 0) "+" else "") + fmtWeight(Math.round(diff * 10) / 10.0) + " since ${fmtShortDay(first.epochDay)}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }
                    }
                    LineChart(
                        weights.map { ChartPoint(it.epochDay.toFloat(), it.weight.toFloat(), fmtShortDay(it.epochDay)) },
                        height = 140.dp, color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }

            item { SectionTitle("Exercises") }
            item {
                SectionCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                    exercises.forEach { ex ->
                        TextButton(onClick = { app.openExercise(ex.id) }, modifier = Modifier.fillMaxWidth()) {
                            Text(ex.name, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                            Text("View", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (showTest) LogTestDialog(settings, onSave = { t -> app.launch { repo.logTest(t) } }, onDismiss = { showTest = false })
    if (showWeight) LogBodyWeightDialog(settings.unit, weights.lastOrNull()?.weight, onSave = { w -> app.launch { repo.logBodyWeight(w) } }, onDismiss = { showWeight = false })
    deleteTest?.let { t ->
        ConfirmDialog("Delete this test?", "Logged ${fmtDay(t.epochDay)}.", onConfirm = { app.launch { repo.deleteTest(t) } }, onDismiss = { deleteTest = null })
    }
}
