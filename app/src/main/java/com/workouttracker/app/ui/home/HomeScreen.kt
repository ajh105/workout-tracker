package com.workouttracker.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workouttracker.app.data.Repository
import com.workouttracker.app.data.Routine
import com.workouttracker.app.data.RoutineItemFull
import com.workouttracker.app.data.SessionStatus
import com.workouttracker.app.data.Settings
import com.workouttracker.app.data.WorkoutSession
import com.workouttracker.app.domain.AssessmentStatus
import com.workouttracker.app.domain.Goals
import com.workouttracker.app.domain.RunStages
import com.workouttracker.app.domain.fmtDuration
import com.workouttracker.app.ui.LocalApp
import com.workouttracker.app.ui.components.ConfirmDialog
import com.workouttracker.app.ui.components.LogBodyWeightDialog
import com.workouttracker.app.ui.components.LogTestDialog
import com.workouttracker.app.ui.components.ProgressBar
import com.workouttracker.app.ui.components.SectionCard
import com.workouttracker.app.ui.components.SectionTitle
import com.workouttracker.app.ui.components.weekStart
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen() {
    val app = LocalApp.current
    val repo = app.repo
    val settings by repo.prefs.state.collectAsStateWithLifecycle()
    val routines by repo.dao.observeRoutines().collectAsStateWithLifecycle(emptyList())
    val items by repo.dao.observeAllRoutineItems().collectAsStateWithLifecycle(emptyList())
    val sessions by repo.dao.observeSessions().collectAsStateWithLifecycle(emptyList())
    val tests by repo.dao.observeTests().collectAsStateWithLifecycle(emptyList())
    val runs by repo.dao.observeRuns().collectAsStateWithLifecycle(emptyList())
    val weights by repo.dao.observeBodyWeights().collectAsStateWithLifecycle(emptyList())

    val today = LocalDate.now()
    val todayEpoch = today.toEpochDay()
    val active = sessions.firstOrNull { it.status == SessionStatus.ACTIVE }
    val plannedToday = sessions.filter { it.status == SessionStatus.PLANNED && it.epochDay == todayEpoch }
    val next = Goals.nextUp(routines, sessions)
    val gap = Goals.daysSinceLastWorkout(sessions, todayEpoch)
    val welcomeBack = active == null && gap != null && gap >= settings.returnGapDays
    val status = Goals.status(tests, runs, settings, todayEpoch)

    // Stage hint: your last 2 runs at the current stage felt easy.
    val stageRuns = runs.filter { it.runStage == settings.runStage }.takeLast(2)
    val readyForNextStage = settings.runStage < 4 && stageRuns.size == 2 && stageRuns.all { it.effort == 1 }

    var showPicker by remember { mutableStateOf(false) }
    var showWeight by remember { mutableStateOf(false) }
    var showTest by remember { mutableStateOf(false) }
    var discard by remember { mutableStateOf<WorkoutSession?>(null) }

    fun startRoutine(r: Routine, easy: Boolean = false) = app.launch {
        app.openWorkout(repo.startFromRoutine(r.id, easy = easy))
    }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault())),
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                    )
                    Text(greeting(), style = MaterialTheme.typography.headlineMedium)
                }
                IconButton(onClick = { app.nav.navigate("settings") }) { Icon(Icons.Filled.Settings, "Settings") }
            }
        }

        if (active != null) {
            item {
                SectionCard(container = MaterialTheme.colorScheme.primaryContainer, onClick = { app.openWorkout(active.id) }) {
                    Text("IN PROGRESS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(active.name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    active.startedAt?.let { started ->
                        var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
                        LaunchedEffect(started) { while (true) { now = System.currentTimeMillis(); delay(20_000) } }
                        Text(
                            "Started at ${startedClock(started)} · ${agoText(now - started)}",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = { app.openWorkout(active.id) }) {
                            Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Resume")
                        }
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = { discard = active }) {
                            Text("Discard", color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }
        }

        if (welcomeBack && next != null) {
            item {
                SectionCard(container = MaterialTheme.colorScheme.tertiaryContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WavingHand, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                        Spacer(Modifier.width(8.dp))
                        Text("Welcome back", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "It's been $gap days. That's fine, you're here now. Start with a lighter ${next.name} " +
                            "at about 90% of your last weights and rebuild from there.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { startRoutine(next, easy = true) }) { Text("Start easy session") }
                        TextButton(onClick = { startRoutine(next) }) { Text("Full session") }
                    }
                }
            }
        }

        plannedToday.forEach { s ->
            item(key = "planned-${s.id}") {
                PlannedCard(s) {
                    app.launch { repo.startPlanned(s.id, easy = welcomeBack); app.openWorkout(s.id) }
                }
            }
        }

        if (active == null && !welcomeBack && plannedToday.isEmpty() && next != null) {
            item {
                NextUpCard(next, items.filter { it.item.routineId == next.id }, onStart = { startRoutine(next) }, onOther = { showPicker = true })
            }
        } else if (active == null) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showPicker = true }) { Text("Choose a different workout") }
                }
            }
        }

        if (readyForNextStage) {
            item {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.DirectionsRun, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Stage ${settings.runStage} feels easy", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Your last two runs were marked easy. Move to Stage ${settings.runStage + 1}: " +
                            RunStages.stage(settings.runStage + 1).description + ".",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    FilledTonalButton(onClick = { repo.prefs.update { it.copy(runStage = it.runStage + 1) } }) {
                        Text("Move to Stage ${settings.runStage + 1}")
                    }
                }
            }
        }

        item { WeekCard(sessions, settings) }
        item { AssessmentCard(status, settings, onClick = { app.nav.navigate("progress") { launchSingleTop = true } }) }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = { showWeight = true }, label = { Text("Log body weight") }, leadingIcon = { Icon(Icons.Filled.MonitorWeight, null, Modifier.size(18.dp)) })
                AssistChip(onClick = { showTest = true }, label = { Text("Log mock test") }, leadingIcon = { Icon(Icons.Filled.EmojiEvents, null, Modifier.size(18.dp)) })
            }
        }
    }

    if (showPicker) {
        RoutinePickerDialog(
            routines = routines,
            onPick = { startRoutine(it) },
            onEmpty = { app.launch { app.openWorkout(repo.startEmpty()) } },
            onDismiss = { showPicker = false },
        )
    }
    discard?.let { s ->
        ConfirmDialog(
            "Discard ${s.name}?", "Nothing from this workout is saved. Next up stays the same.", "Discard",
            onConfirm = { com.workouttracker.app.timer.TimerBus.stop(); app.launch { repo.deleteSession(s.id) } },
            onDismiss = { discard = null },
        )
    }
    if (showWeight) {
        LogBodyWeightDialog(settings.unit, weights.lastOrNull()?.weight, onSave = { w -> app.launch { repo.logBodyWeight(w) } }, onDismiss = { showWeight = false })
    }
    if (showTest) {
        LogTestDialog(settings, onSave = { t -> app.launch { repo.logTest(t) } }, onDismiss = { showTest = false })
    }
}

private fun startedClock(millis: Long): String =
    java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault()).toLocalTime()
        .format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))

private fun agoText(ms: Long): String {
    val min = (ms / 60_000).coerceAtLeast(0)
    return when {
        min < 1 -> "just now"
        min < 60 -> "$min min ago"
        min < 24 * 60 -> "${min / 60} hr ${min % 60} min ago".replace(" 0 min", "")
        else -> "${min / (24 * 60)} days ago"
    }
}

private fun greeting(): String {
    val h = LocalTime.now().hour
    return when {
        h < 5 -> "Late session?"
        h < 12 -> "Good morning"
        h < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}

@Composable
private fun PlannedCard(s: WorkoutSession, onStart: () -> Unit) {
    SectionCard(container = MaterialTheme.colorScheme.primaryContainer) {
        Text("SCHEDULED TODAY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(s.name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onStart) { Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Start") }
    }
}

@Composable
private fun NextUpCard(routine: Routine, items: List<RoutineItemFull>, onStart: () -> Unit, onOther: () -> Unit) {
    SectionCard(container = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Text("NEXT UP", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(routine.name, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.forEach {
                Box(
                    Modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(it.exercise.name, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = onStart, modifier = Modifier.weight(1f).height(48.dp)) {
                Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Start workout")
            }
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = onOther) { Text("Other") }
        }
    }
}

@Composable
private fun WeekCard(sessions: List<WorkoutSession>, settings: Settings) {
    val start = LocalDate.now().weekStart()
    val doneDays = sessions.filter { it.status == SessionStatus.DONE }.map { it.epochDay }.toSet()
    val count = sessions.count { it.status == SessionStatus.DONE && it.epochDay >= start.toEpochDay() && it.epochDay < start.plusDays(7).toEpochDay() }
    val cs = MaterialTheme.colorScheme
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("This week", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text("$count of ${settings.weeklyTarget}", style = MaterialTheme.typography.titleMedium, color = cs.primary)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            (0..6).forEach { i ->
                val d = start.plusDays(i.toLong())
                val done = d.toEpochDay() in doneDays
                val isToday = d == LocalDate.now()
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        d.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isToday) cs.primary else cs.onSurfaceVariant,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier.size(30.dp).clip(CircleShape)
                            .background(if (done) cs.primary else if (isToday) cs.primary.copy(alpha = 0.15f) else cs.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (done) Icon(Icons.Filled.Check, null, tint = cs.onPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            when {
                count >= settings.weeklyTarget -> "Weekly goal hit. Anything extra is a bonus."
                count == 0 -> "Any workout counts, even a short one."
                else -> "${settings.weeklyTarget - count} more to hit your week. Short sessions count."
            },
            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
        )
    }
}

@Composable
fun AssessmentCard(status: AssessmentStatus, settings: Settings, onClick: (() -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
    SectionCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(settings.testName, style = MaterialTheme.typography.titleMedium)
                Text(
                    LocalDate.ofEpochDay(settings.testEpochDay).format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())),
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    if (status.daysLeft >= 0) "${status.daysLeft}" else "Done",
                    style = MaterialTheme.typography.headlineMedium, color = cs.primary,
                )
                if (status.daysLeft >= 0) Text("days left", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(12.dp))
        GoalRow("Push-ups", status.pushups?.toString(), settings.targetPushups.toString(),
            status.pushups?.let { it / settings.targetPushups.toFloat() }, status.pushups?.let { it >= settings.targetPushups } == true)
        GoalRow("Sit-ups (60 s)", status.situps?.toString(), settings.targetSitups.toString(),
            status.situps?.let { it / settings.targetSitups.toFloat() }, status.situps?.let { it >= settings.targetSitups } == true)
        val run = status.run
        GoalRow(
            "${com.workouttracker.app.domain.fmtMiles(settings.targetRunDistance)} mi run",
            run?.let { fmtDuration(it.sec) }, fmtDuration(settings.targetRunSec),
            run?.let { (settings.targetRunSec / it.sec.toFloat()) },
            run?.let { it.sec <= settings.targetRunSec } == true,
            sub = run?.source,
        )
    }
}

@Composable
private fun GoalRow(label: String, value: String?, target: String, fraction: Float?, met: Boolean, sub: String? = null) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.padding(vertical = 5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(value ?: "–", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = if (met) cs.primary else cs.onSurface)
            Text(" / $target", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            if (met) {
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Filled.Check, "Met", tint = cs.primary, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        ProgressBar(fraction ?: 0f, color = if (met) cs.primary else cs.tertiary, height = 6.dp)
        if (sub != null) Text(sub, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
fun RoutinePickerDialog(routines: List<Routine>, onPick: (Routine) -> Unit, onEmpty: (() -> Unit)?, onDismiss: () -> Unit, title: String = "Start a workout") {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn {
                items(routines, key = { it.id }) { r ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onPick(r); onDismiss() }
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (r.inRotation) MaterialTheme.colorScheme.primary else Color.Transparent))
                        Spacer(Modifier.width(10.dp))
                        Text(r.name)
                    }
                }
                if (onEmpty != null) item {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onEmpty(); onDismiss() }
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Add, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Empty workout")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
