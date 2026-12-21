package com.workouttracker.app.ui.workout

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workouttracker.app.data.ExerciseType
import com.workouttracker.app.data.SessionExerciseFull
import com.workouttracker.app.data.SessionStatus
import com.workouttracker.app.data.SetEntry
import com.workouttracker.app.data.Settings
import com.workouttracker.app.domain.PastSession
import com.workouttracker.app.domain.Progression
import com.workouttracker.app.domain.RunStages
import com.workouttracker.app.domain.fmtDuration
import com.workouttracker.app.domain.fmtMiles
import com.workouttracker.app.domain.fmtPace
import com.workouttracker.app.domain.fmtWeight
import com.workouttracker.app.domain.parseDuration
import com.workouttracker.app.timer.TimerBus
import com.workouttracker.app.ui.AppCtx
import com.workouttracker.app.ui.LocalApp
import com.workouttracker.app.ui.components.ConfirmDialog
import com.workouttracker.app.ui.components.ExercisePickerDialog
import com.workouttracker.app.ui.components.NumberField
import com.workouttracker.app.ui.components.PickDateDialog
import com.workouttracker.app.ui.components.Pill
import com.workouttracker.app.ui.components.TextInputDialog
import com.workouttracker.app.ui.components.exerciseIcon
import com.workouttracker.app.ui.components.fmtDay
import com.workouttracker.app.ui.components.fmtShortDay
import kotlinx.coroutines.delay
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private fun formatSets(type: ExerciseType, s: PastSession, unit: String): String = s.sets.joinToString(" · ") {
    when (type) {
        ExerciseType.BODYWEIGHT -> "${it.reps}"
        ExerciseType.ASSISTED -> if (it.weight > 0) "−${fmtWeight(it.weight)}×${it.reps}" else "BW×${it.reps}"
        else -> "${fmtWeight(it.weight)}×${it.reps}"
    }
}

@Composable
fun WorkoutScreen(sessionId: Long) {
    val app = LocalApp.current
    val repo = app.repo
    val session by repo.dao.observeSession(sessionId).collectAsStateWithLifecycle(null)
    val loadedExercises by repo.dao.observeSessionExercises(sessionId).collectAsStateWithLifecycle(null)
    val exercises = loadedExercises.orEmpty()
    val allExercises by repo.dao.observeExercises().collectAsStateWithLifecycle(emptyList())
    val settings by repo.prefs.state.collectAsStateWithLifecycle()

    // History for every exercise in this workout (excluding this workout), for "last time" + PRs.
    val exerciseIds = exercises.map { it.exercise.id }.toSet()
    val history by produceState(emptyMap<Long, List<PastSession>>(), exerciseIds) {
        value = exerciseIds.associateWith { Progression.sessions(repo.dao.setHistory(it), excludeSessionId = sessionId) }
    }

    var menu by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var showFinish by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showRestart by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showSaveRoutine by remember { mutableStateOf(false) }
    var showMove by remember { mutableStateOf(false) }

    val s = session
    // Wait for the first load so the list opens at the top instead of anchoring on "Add exercise".
    if (s == null || loadedExercises == null) {
        Box(Modifier.fillMaxSize())
        return
    }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(s.status) {
        while (s.status == SessionStatus.ACTIVE) { now = System.currentTimeMillis(); delay(1000) }
    }

    // Local copy for smooth drag-and-drop; DB order is saved when the drag ends.
    var local by remember { mutableStateOf(exercises) }
    LaunchedEffect(exercises) { local = exercises }
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        val fromIdx = local.indexOfFirst { it.se.id == from.key }
        val toIdx = local.indexOfFirst { it.se.id == to.key }
        if (fromIdx >= 0 && toIdx >= 0) local = local.toMutableList().apply { add(toIdx, removeAt(fromIdx)) }
    }

    val doneSets = exercises.sumOf { e -> e.sets.count { it.done && !it.warmup } } + exercises.count { it.exercise.type == ExerciseType.RUN && it.se.completed }
    val totalSets = exercises.sumOf { e -> if (e.exercise.type == ExerciseType.RUN) 1 else e.sets.count { !it.warmup } }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = { IconButton(onClick = { app.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                title = {
                    Column {
                        Text(s.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val sub = buildString {
                            append(fmtDay(s.epochDay))
                            if (s.status == SessionStatus.ACTIVE && s.startedAt != null) append(" · ${fmtDuration(((now - s.startedAt) / 1000).toInt())}")
                            if (s.status == SessionStatus.DONE && s.startedAt != null && s.finishedAt != null) append(" · ${fmtDuration(((s.finishedAt - s.startedAt) / 1000).toInt())}")
                            if (s.easyMode) append(" · easy")
                        }
                        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                actions = {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "More") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Add exercise") }, onClick = { menu = false; showPicker = true })
                        DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; showRename = true })
                        DropdownMenuItem(text = { Text("Move to another day") }, onClick = { menu = false; showMove = true })
                        DropdownMenuItem(text = { Text("Save as routine") }, onClick = { menu = false; showSaveRoutine = true })
                        if (s.status == SessionStatus.DONE) {
                            DropdownMenuItem(text = { Text("Reopen workout") }, onClick = { menu = false; app.launch { repo.reopen(s.id) } })
                        }
                        if (s.status == SessionStatus.ACTIVE) {
                            DropdownMenuItem(text = { Text("Restart workout") }, onClick = { menu = false; showRestart = true })
                        }
                        DropdownMenuItem(
                            text = { Text(if (s.status == SessionStatus.ACTIVE) "Discard workout" else "Delete workout") },
                            onClick = { menu = false; showDelete = true },
                        )
                    }
                },
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 2.dp) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    when (s.status) {
                        SessionStatus.PLANNED -> {
                            Text("Planned for ${fmtDay(s.epochDay)}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Button(onClick = { app.launch { repo.startPlanned(s.id) } }, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Start")
                            }
                        }
                        SessionStatus.ACTIVE -> {
                            Column(Modifier.weight(1f)) {
                                Text("$doneSets / $totalSets sets", style = MaterialTheme.typography.titleMedium)
                                com.workouttracker.app.ui.components.ProgressBar(
                                    if (totalSets == 0) 0f else doneSets / totalSets.toFloat(),
                                    Modifier.padding(top = 4.dp, end = 16.dp), height = 5.dp,
                                )
                            }
                            Button(onClick = { showFinish = true }, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Filled.Check, null); Spacer(Modifier.width(6.dp)); Text("Finish")
                            }
                        }
                        SessionStatus.DONE -> {
                            Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Completed · edits save automatically", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
    ) { inner ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (s.easyMode && s.status != SessionStatus.DONE) {
                item(key = "easy") {
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.medium) {
                        Text(
                            "Easy session: weights are set to about 90% of last time. Finishing is the goal today.",
                            Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }
            items(local, key = { it.se.id }) { full ->
                ReorderableItem(reorderState, key = full.se.id) { dragging ->
                    val handle = Modifier.draggableHandle(
                        onDragStopped = { app.launch { repo.reorderSessionExercises(local.map { it.se }) } }
                    )
                    ExerciseCard(
                        app = app, full = full, past = history[full.exercise.id].orEmpty(), settings = settings,
                        status = s.status, dragging = dragging, handleModifier = handle,
                    )
                }
            }
            item(key = "add") {
                OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text("Add exercise")
                }
            }
            item(key = "notes") {
                var notes by remember(s.id) { mutableStateOf(s.notes) }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it; app.launch { repo.updateSessionNotes(s.id, it) } },
                    label = { Text("Workout notes") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
            }
        }
    }

    if (showPicker) {
        ExercisePickerDialog(
            exercises = allExercises,
            onPick = { ex -> app.launch { repo.addExerciseToSession(s.id, ex.id) } },
            onCreate = { name, type ->
                app.launch {
                    val id = repo.saveExercise(com.workouttracker.app.data.Exercise(name = name, type = type, defaultRestSec = if (type == ExerciseType.RUN) 0 else 90))
                    repo.addExerciseToSession(s.id, id)
                }
            },
            onDismiss = { showPicker = false },
        )
    }
    if (showRename) {
        TextInputDialog("Rename workout", s.name, onConfirm = { if (it.isNotBlank()) app.launch { repo.renameSession(s.id, it) } }, onDismiss = { showRename = false })
    }
    if (showSaveRoutine) {
        TextInputDialog("Save as routine", s.name, label = "Routine name", onConfirm = {
            if (it.isNotBlank()) app.launch { repo.saveSessionAsRoutine(s.id, it) }
        }, onDismiss = { showSaveRoutine = false })
    }
    if (showMove) {
        PickDateDialog(s.epochDay, "Move workout to", onPick = { d -> app.launch { repo.moveSession(s.id, d) } }, onDismiss = { showMove = false })
    }
    if (showDelete) {
        val active = s.status == SessionStatus.ACTIVE
        ConfirmDialog(
            if (active) "Discard workout?" else "Delete workout?",
            if (active) "Nothing from this workout is saved. Next up stays the same." else "This removes the workout and every set in it.",
            if (active) "Discard" else "Delete",
            onConfirm = {
                TimerBus.stop()
                app.launch { repo.deleteSession(s.id) }
                app.back()
            }, onDismiss = { showDelete = false },
        )
    }
    if (showRestart) {
        ConfirmDialog(
            "Restart workout?", "Clears everything you've checked off and starts the clock over.", "Restart",
            onConfirm = {
                TimerBus.stop()
                app.launch {
                    val newId = repo.restartSession(s.id)
                    if (newId != s.id) {
                        app.nav.popBackStack()
                        app.openWorkout(newId)
                    }
                }
            }, onDismiss = { showRestart = false },
        )
    }
    if (showFinish) {
        FinishDialog(exercises, history, settings, doneSets, totalSets, onFinish = {
            TimerBus.stop()
            app.launch {
                repo.finish(s.id)?.let { stage ->
                    android.widget.Toast.makeText(
                        app.context, "Last two runs felt easy. Moved up to run Stage $stage", android.widget.Toast.LENGTH_LONG,
                    ).show()
                }
            }
            app.back()
        }, onDismiss = { showFinish = false })
    }
}

private data class Pr(val name: String, val text: String)

private fun findPrs(exercises: List<SessionExerciseFull>, history: Map<Long, List<PastSession>>, unit: String): List<Pr> =
    exercises.mapNotNull { e ->
        val done = e.sets.filter { it.done && !it.warmup }
        if (done.isEmpty()) return@mapNotNull null
        val past = history[e.exercise.id].orEmpty()
        if (past.isEmpty()) return@mapNotNull null // first time isn't a "record"
        val prev = Progression.prs(past) ?: return@mapNotNull null
        when (e.exercise.type) {
            ExerciseType.WEIGHT -> {
                val best = done.maxBy { Progression.e1rm(it.weight, it.reps) }
                if (Progression.e1rm(best.weight, best.reps) > prev.bestE1rm + 0.01) Pr(e.exercise.name, "${fmtWeight(best.weight)} $unit × ${best.reps}") else null
            }
            ExerciseType.BODYWEIGHT -> {
                val best = done.maxOf { it.reps }
                if (best > prev.mostReps) Pr(e.exercise.name, "$best reps") else null
            }
            else -> null
        }
    }

@Composable
private fun FinishDialog(
    exercises: List<SessionExerciseFull>, history: Map<Long, List<PastSession>>, settings: Settings,
    doneSets: Int, totalSets: Int, onFinish: () -> Unit, onDismiss: () -> Unit,
) {
    val prs = findPrs(exercises, history, settings.unit)
    val volume = exercises.filter { it.exercise.type == ExerciseType.WEIGHT }
        .sumOf { e -> e.sets.filter { it.done && !it.warmup }.sumOf { it.weight * it.reps } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Finish workout?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("$doneSets of $totalSets sets done" + if (volume > 0) " · ${fmtWeight(volume)} ${settings.unit} lifted" else "")
                if (doneSets < totalSets) {
                    Text(
                        "Short session? It still counts. Showing up is what builds the habit.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (prs.isNotEmpty()) {
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.EmojiEvents, null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(Modifier.width(6.dp))
                        Text("New personal records", fontWeight = FontWeight.SemiBold)
                    }
                    prs.forEach { Text("${it.name}: ${it.text}", style = MaterialTheme.typography.bodyMedium) }
                }
            }
        },
        confirmButton = { Button(onClick = { onDismiss(); onFinish() }) { Text("Finish") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Keep going") } },
    )
}

@Composable
private fun ExerciseCard(
    app: AppCtx,
    full: SessionExerciseFull,
    past: List<PastSession>,
    settings: Settings,
    status: SessionStatus,
    dragging: Boolean,
    handleModifier: Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val ex = full.exercise
    val se = full.se
    var menu by remember { mutableStateOf(false) }
    var showTargets by remember { mutableStateOf(false) }
    var showNote by remember { mutableStateOf(false) }
    var showRemove by remember { mutableStateOf(false) }
    val allDone = if (ex.type == ExerciseType.RUN) se.completed else full.sets.isNotEmpty() && full.sets.all { it.done }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (dragging) cs.surfaceContainerHighest else cs.surfaceContainer,
        tonalElevation = if (dragging) 8.dp else 0.dp,
        shadowElevation = if (dragging) 8.dp else 0.dp,
    ) {
        Column(Modifier.padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.DragIndicator, "Drag to reorder", tint = cs.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = handleModifier.padding(8.dp).size(20.dp),
                )
                Icon(exerciseIcon(ex.type), null, tint = if (allDone) cs.primary else cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        ex.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { app.openExercise(ex.id) },
                    )
                    if (ex.type != ExerciseType.RUN) {
                        val range = if (se.repMin == se.repMax || se.repMax == 0) "${se.repMin}" else "${se.repMin}–${se.repMax}"
                        Text(
                            "${se.targetSets} × $range" + if (se.restSec > 0) " · rest ${fmtDuration(se.restSec)}" else "",
                            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                        )
                    }
                }
                if (allDone) Pill("Done")
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Exercise options") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (ex.type != ExerciseType.RUN) {
                        DropdownMenuItem(text = { Text("Add set") }, onClick = { menu = false; app.launch { app.repo.addSet(se.id) } })
                        DropdownMenuItem(text = { Text("Edit targets & rest") }, onClick = { menu = false; showTargets = true })
                    }
                    DropdownMenuItem(text = { Text(if (se.note.isBlank()) "Add note" else "Edit note") }, onClick = { menu = false; showNote = true })
                    DropdownMenuItem(text = { Text("History & progress") }, onClick = { menu = false; app.openExercise(ex.id) })
                    DropdownMenuItem(text = { Text("Remove from workout") }, onClick = { menu = false; showRemove = true })
                }
            }
            if (se.note.isNotBlank()) {
                Text(
                    se.note, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(start = 40.dp, end = 8.dp, bottom = 4.dp),
                )
            }

            if (ex.type == ExerciseType.RUN) {
                RunSection(app, full, settings, status)
            } else {
                val last = past.lastOrNull()
                if (last != null) {
                    Row(Modifier.padding(start = 40.dp, end = 8.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.History, null, Modifier.size(14.dp), tint = cs.onSurfaceVariant)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Last (${fmtShortDay(last.epochDay)}): ${formatSets(ex.type, last, settings.unit)}",
                            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2,
                        )
                    }
                    val sug = Progression.suggest(ex.type, last, se.repMin, se.repMax, ex.weightStep, settings.unit)
                    if (sug != null) {
                        Row(Modifier.padding(start = 40.dp, end = 8.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.TrendingUp, null, Modifier.size(14.dp), tint = if (sug.increase) cs.tertiary else cs.primary)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                sug.message, style = MaterialTheme.typography.bodySmall,
                                color = if (sug.increase) cs.tertiary else cs.primary, fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                } else {
                    Text(
                        "First time logging this. Pick a weight that leaves 2 reps in the tank.",
                        style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(start = 40.dp, end = 8.dp, top = 2.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                SetHeader(ex.type, settings.unit)
                val prev = Progression.prs(past)
                val sorted = full.sortedSets
                var workingIdx = 0
                sorted.forEach { set ->
                    val label = if (set.warmup) "W" else "${++workingIdx}"
                    SetRow(app, ex.type, set, label, se.restSec, ex.name, prev, status)
                }
                TextButton(onClick = { app.launch { app.repo.addSet(se.id) } }, modifier = Modifier.padding(start = 32.dp)) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Add set")
                }
            }
        }
    }

    if (showTargets) TargetsDialog(full, onSave = { app.launch { app.repo.updateSessionExercise(it) } }, onDismiss = { showTargets = false })
    if (showNote) TextInputDialog("Note for ${ex.name}", se.note, singleLine = false, onConfirm = { n ->
        app.launch { app.repo.sessionExerciseNote(se.id, n) }
    }, onDismiss = { showNote = false })
    if (showRemove) ConfirmDialog("Remove ${ex.name}?", "Its sets in this workout will be removed.", "Remove", onConfirm = {
        app.launch { app.repo.removeSessionExercise(se.id) }
    }, onDismiss = { showRemove = false })
}

@Composable
private fun SetHeader(type: ExerciseType, unit: String) {
    val style = MaterialTheme.typography.labelSmall
    val c = MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("SET", style = style, color = c, modifier = Modifier.width(40.dp), textAlign = TextAlign.Center)
        if (type != ExerciseType.BODYWEIGHT) {
            Text(if (type == ExerciseType.ASSISTED) "ASSIST ${unit.uppercase()}" else unit.uppercase(), style = style, color = c, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Spacer(Modifier.width(20.dp))
        }
        Text("REPS", style = style, color = c, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        Spacer(Modifier.width(56.dp))
    }
}

@Composable
private fun SetRow(
    app: AppCtx, type: ExerciseType, set: SetEntry, label: String, restSec: Int, exerciseName: String,
    prev: Progression.Prs?, status: SessionStatus,
) {
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    var weight by remember(set.id) { mutableStateOf(if (set.weight == 0.0 && type == ExerciseType.WEIGHT) "" else fmtWeight(set.weight)) }
    var reps by remember(set.id) { mutableStateOf(if (set.reps == 0) "" else set.reps.toString()) }
    // Pick up changes made elsewhere (e.g. weight carried down from the set above) without fighting the keyboard.
    LaunchedEffect(set.weight) {
        if ((weight.toDoubleOrNull() ?: 0.0) != set.weight) weight = if (set.weight == 0.0 && type == ExerciseType.WEIGHT) "" else fmtWeight(set.weight)
    }
    LaunchedEffect(set.reps) {
        if ((reps.toIntOrNull() ?: 0) != set.reps) reps = if (set.reps == 0) "" else set.reps.toString()
    }
    var menu by remember { mutableStateOf(false) }
    val bg by animateColorAsState(if (set.done) cs.primary.copy(alpha = 0.10f) else androidx.compose.ui.graphics.Color.Transparent, label = "rowbg")

    val isPr = set.done && !set.warmup && prev != null && when (type) {
        ExerciseType.WEIGHT -> Progression.e1rm(set.weight, set.reps) > prev.bestE1rm + 0.01
        ExerciseType.BODYWEIGHT -> set.reps > prev.mostReps
        else -> false
    }

    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp)).background(bg)
            .padding(start = 8.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(40.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(30.dp).clip(CircleShape)
                    .background(if (set.warmup) cs.tertiaryContainer else cs.surfaceVariant)
                    .clickable { menu = true },
                contentAlignment = Alignment.Center,
            ) {
                if (isPr) Icon(Icons.Filled.EmojiEvents, "Personal record", tint = cs.tertiary, modifier = Modifier.size(16.dp))
                else Text(label, style = MaterialTheme.typography.labelLarge, color = if (set.warmup) cs.onTertiaryContainer else cs.onSurface)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text(if (set.warmup) "Mark as working set" else "Mark as warm-up") }, onClick = {
                    menu = false; app.launch { app.repo.setWarmup(set.id, !set.warmup) }
                })
                DropdownMenuItem(text = { Text("Duplicate set") }, onClick = { menu = false; app.launch { app.repo.duplicateSet(set) } })
                DropdownMenuItem(text = { Text("Delete set") }, onClick = { menu = false; app.launch { app.repo.deleteSet(set.id) } })
            }
        }
        if (type != ExerciseType.BODYWEIGHT) {
            NumberField(
                value = weight, decimal = true, placeholder = if (type == ExerciseType.ASSISTED) "0" else "–",
                onValueChange = { v ->
                    weight = v
                    app.launch { app.repo.setWeight(set.id, v.toDoubleOrNull() ?: 0.0) }
                },
                modifier = Modifier.weight(1f), highlight = set.done,
            )
            Text("×", Modifier.width(20.dp), textAlign = TextAlign.Center, color = cs.onSurfaceVariant)
        }
        NumberField(
            value = reps, placeholder = "–",
            onValueChange = { v ->
                reps = v
                app.launch { app.repo.setReps(set.id, v.toIntOrNull() ?: 0) }
            },
            modifier = Modifier.weight(1f), highlight = set.done,
        )
        Spacer(Modifier.width(8.dp))
        val checkBg by animateColorAsState(if (set.done) cs.primary else cs.surfaceContainerHighest, label = "check")
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(checkBg).clickable {
                val nowDone = !set.done
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                val w = weight.toDoubleOrNull() ?: 0.0
                val r = reps.toIntOrNull() ?: 0
                app.launch { app.repo.setDone(set, nowDone, w, r) }
                if (nowDone && status != SessionStatus.DONE) TimerBus.startRest(app.context, restSec, "Next: $exerciseName")
            },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Check, if (set.done) "Done" else "Mark done", tint = if (set.done) cs.onPrimary else cs.onSurfaceVariant)
        }
    }
}

@Composable
private fun TargetsDialog(full: SessionExerciseFull, onSave: (com.workouttracker.app.data.SessionExercise) -> Unit, onDismiss: () -> Unit) {
    var sets by remember { mutableStateOf(full.se.targetSets.toString()) }
    var min by remember { mutableStateOf(full.se.repMin.toString()) }
    var max by remember { mutableStateOf(full.se.repMax.toString()) }
    var rest by remember { mutableStateOf(full.se.restSec.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(full.exercise.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField("Sets", sets, { sets = it }, Modifier.weight(1f))
                    NumField("Reps min", min, { min = it }, Modifier.weight(1f))
                    NumField("Reps max", max, { max = it }, Modifier.weight(1f))
                }
                NumField("Rest (seconds)", rest, { rest = it }, Modifier.fillMaxWidth())
                Text("Changes apply to this workout only. Edit the routine to change it for next time.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val mn = min.toIntOrNull() ?: full.se.repMin
                onSave(full.se.copy(
                    targetSets = sets.toIntOrNull() ?: full.se.targetSets, repMin = mn,
                    repMax = (max.toIntOrNull() ?: full.se.repMax).coerceAtLeast(mn), restSec = rest.toIntOrNull() ?: full.se.restSec,
                ))
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun NumField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value, onValueChange = { onChange(it.filter(Char::isDigit)) }, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = modifier,
    )
}

@Composable
private fun RunSection(app: AppCtx, full: SessionExerciseFull, settings: Settings, status: SessionStatus) {
    val cs = MaterialTheme.colorScheme
    val se = full.se
    val stage = se.runStage ?: settings.runStage
    var dist by remember(se.id) { mutableStateOf(se.distance?.let { fmtMiles(it) } ?: "") }
    var time by remember(se.id) { mutableStateOf(se.durationSec?.let { fmtDuration(it) } ?: "") }
    val phases = RunStages.phases(stage, settings.stage3Minutes)
    val total = phases.sumOf { it.seconds }

    Column(Modifier.padding(start = 12.dp, end = 4.dp)) {
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RunStages.stages.forEach { st ->
                FilterChip(
                    selected = st.number == stage,
                    onClick = {
                        app.launch { app.repo.runStage(se.id, st.number) }
                        app.repo.prefs.update { it.copy(runStage = st.number) }
                    },
                    label = { Text("Stage ${st.number}") },
                )
            }
        }
        val st = RunStages.stage(stage)
        Text(st.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
        Text(
            st.description + " · ${fmtDuration(total)} total",
            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
        )
        if (stage == 4) {
            Text(
                "Test pace: ${fmtPace(settings.targetRunSec, settings.targetRunDistance)}",
                style = MaterialTheme.typography.bodySmall, color = cs.tertiary,
            )
        }
        // Phase strip preview
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).height(10.dp).clip(RoundedCornerShape(50)), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            phases.forEach { p ->
                Box(Modifier.weight(p.seconds.toFloat()).height(10.dp).background(if (p.hard) cs.primary else cs.surfaceVariant))
            }
        }
        if (status != SessionStatus.PLANNED) {
            FilledTonalButton(
                onClick = {
                    TimerBus.startRun(app.context, "Stage $stage run", phases)
                    if (time.isBlank()) {
                        time = fmtDuration(total)
                        app.launch { app.repo.runDuration(se.id, total) }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Timer, null); Spacer(Modifier.width(6.dp)); Text("Start interval timer")
            }
            Text(
                "Vibrates and beeps at every switch, even with the screen off.",
                style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = dist,
                onValueChange = { v ->
                    dist = v.filter { it.isDigit() || it == '.' }
                    app.launch { app.repo.runDistance(se.id, dist.toDoubleOrNull()) }
                },
                label = { Text("Distance (mi)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = time,
                onValueChange = { v ->
                    time = v.filter { it.isDigit() || it == ':' }
                    app.launch { app.repo.runDuration(se.id, parseDuration(time)) }
                },
                label = { Text("Time (m:ss)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f),
            )
        }
        val d = dist.toDoubleOrNull(); val t = parseDuration(time)
        if (d != null && d > 0 && t != null && t > 0) {
            Text("Pace ${fmtPace(t, d)}", style = MaterialTheme.typography.bodySmall, color = cs.primary, modifier = Modifier.padding(top = 4.dp))
        }
        Text("How did it feel?", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
        val efforts = listOf("Easy", "Moderate", "Hard")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            efforts.forEachIndexed { i, label ->
                SegmentedButton(
                    selected = se.effort == i + 1,
                    onClick = { app.launch { app.repo.runEffort(se.id, i + 1) } },
                    shape = SegmentedButtonDefaults.itemShape(i, efforts.size),
                ) { Text(label) }
            }
        }
        Spacer(Modifier.height(8.dp))
        val haptics = LocalHapticFeedback.current
        if (se.completed) {
            OutlinedButton(onClick = { app.launch { app.repo.runCompleted(se.id, false) } }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Check, null, tint = cs.primary); Spacer(Modifier.width(6.dp)); Text("Run logged · tap to undo")
            }
        } else {
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    val d = dist.toDoubleOrNull(); val t = parseDuration(time)
                    app.launch {
                        app.repo.runDistance(se.id, d); app.repo.runDuration(se.id, t); app.repo.runCompleted(se.id, true)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Icon(Icons.Filled.Check, null); Spacer(Modifier.width(6.dp)); Text("Mark run done") }
        }
    }
}
