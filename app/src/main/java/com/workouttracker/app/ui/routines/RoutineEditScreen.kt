package com.workouttracker.app.ui.routines

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workouttracker.app.data.Exercise
import com.workouttracker.app.data.ExerciseType
import com.workouttracker.app.data.RoutineItemFull
import com.workouttracker.app.domain.fmtDuration
import com.workouttracker.app.ui.LocalApp
import com.workouttracker.app.ui.components.ConfirmDialog
import com.workouttracker.app.ui.components.ExercisePickerDialog
import com.workouttracker.app.ui.components.NumberField
import com.workouttracker.app.ui.components.Stepper
import com.workouttracker.app.ui.components.TextInputDialog
import com.workouttracker.app.ui.components.exerciseIcon
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun RoutineEditScreen(routineId: Long) {
    val app = LocalApp.current
    val repo = app.repo
    val routine by repo.dao.observeRoutine(routineId).collectAsStateWithLifecycle(null)
    val items by repo.dao.observeRoutineItems(routineId).collectAsStateWithLifecycle(emptyList())
    val exercises by repo.dao.observeExercises().collectAsStateWithLifecycle(emptyList())
    var showPicker by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf(false) }

    var local by remember { mutableStateOf(items) }
    LaunchedEffect(items) { local = items }
    val listState = rememberLazyListState()
    val reorder = rememberReorderableLazyListState(listState) { from, to ->
        val f = local.indexOfFirst { it.item.id == from.key }
        val t = local.indexOfFirst { it.item.id == to.key }
        if (f >= 0 && t >= 0) local = local.toMutableList().apply { add(t, removeAt(f)) }
    }

    val r = routine ?: return

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = { app.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                title = { Text("Edit routine") },
                actions = {
                    IconButton(onClick = { app.launch { app.openWorkout(repo.startFromRoutine(r.id)) } }) {
                        Icon(Icons.Filled.PlayArrow, "Start now")
                    }
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "More") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Duplicate routine") }, onClick = {
                            menu = false; app.launch { val id = repo.duplicateRoutine(r.id); app.back(); app.openRoutine(id) }
                        })
                        DropdownMenuItem(text = { Text("Delete routine") }, onClick = { menu = false; delete = true })
                    }
                },
            )
        },
    ) { inner ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "header") {
                var name by remember(r.id) { mutableStateOf(r.name) }
                var notes by remember(r.id) { mutableStateOf(r.notes) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name, onValueChange = { name = it; app.launch { repo.routineName(r.id, it) } },
                        label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.titleMedium,
                    )
                    OutlinedTextField(
                        value = notes, onValueChange = { notes = it; app.launch { repo.routineNotes(r.id, it) } },
                        label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("In rotation", style = MaterialTheme.typography.titleSmall)
                            Text("Shows up as \"Next up\" on Today, in list order.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = r.inRotation, onCheckedChange = { on -> app.launch { repo.routineRotation(r.id, on) } })
                    }
                }
            }
            items(local, key = { it.item.id }) { full ->
                ReorderableItem(reorder, key = full.item.id) { dragging ->
                    ItemCard(full, dragging, Modifier.draggableHandle(onDragStopped = {
                        app.launch { repo.reorderRoutineItems(local.map { it.item }) }
                    }))
                }
            }
            item(key = "add") {
                OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text("Add exercise")
                }
            }
        }
    }

    if (showPicker) {
        ExercisePickerDialog(
            exercises = exercises,
            onPick = { ex -> app.launch { repo.addRoutineItem(r.id, ex.id) } },
            onCreate = { name, type ->
                app.launch {
                    val id = repo.saveExercise(Exercise(name = name, type = type, defaultRestSec = if (type == ExerciseType.RUN) 0 else 90))
                    repo.addRoutineItem(r.id, id)
                }
            },
            onDismiss = { showPicker = false },
        )
    }
    if (delete) ConfirmDialog("Delete ${r.name}?", "Past workouts made from it are kept.", onConfirm = {
        app.launch { repo.deleteRoutine(r) }; app.back()
    }, onDismiss = { delete = false })
}

@Composable
private fun ItemCard(full: RoutineItemFull, dragging: Boolean, handle: Modifier) {
    val app = LocalApp.current
    val repo = app.repo
    val cs = MaterialTheme.colorScheme
    val it = full.item
    var menu by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf(false) }
    var min by remember(it.id) { mutableStateOf(it.repMin.toString()) }
    var max by remember(it.id) { mutableStateOf(it.repMax.toString()) }
    var rest by remember(it.id) { mutableStateOf(it.restSec.toString()) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (dragging) cs.surfaceContainerHighest else cs.surfaceContainer,
        shadowElevation = if (dragging) 8.dp else 0.dp,
    ) {
        Column(Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.DragIndicator, "Drag to reorder", tint = cs.onSurfaceVariant.copy(alpha = 0.6f), modifier = handle.padding(8.dp).size(20.dp))
                Icon(exerciseIcon(full.exercise.type), null, tint = cs.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(full.exercise.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Options") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(if (it.note.isBlank()) "Add note" else "Edit note") }, onClick = { menu = false; note = true })
                    DropdownMenuItem(text = { Text("Duplicate") }, onClick = { menu = false; app.launch { repo.duplicateRoutineItem(it) } })
                    DropdownMenuItem(text = { Text("Remove") }, onClick = { menu = false; app.launch { repo.deleteRoutineItem(it) } })
                }
            }
            if (it.note.isNotBlank()) {
                Text(it.note, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 40.dp, end = 8.dp))
            }
            if (full.exercise.type == ExerciseType.RUN) {
                Text(
                    "Uses your current run stage. Change it any time during the workout.",
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(start = 40.dp, end = 8.dp, top = 2.dp),
                )
            } else {
                Row(Modifier.padding(start = 30.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Stepper(it.sets, { v -> app.launch { repo.itemSets(it.id, v) } }, min = 1, max = 10, label = "Sets")
                    Spacer(Modifier.width(8.dp))
                    Text("Reps", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(6.dp))
                    NumberField(min, { v -> min = v; v.toIntOrNull()?.let { n -> app.launch { repo.itemRepMin(it.id, n) } } }, Modifier.width(46.dp))
                    Text("–", Modifier.width(14.dp), textAlign = TextAlign.Center)
                    NumberField(max, { v -> max = v; v.toIntOrNull()?.let { n -> app.launch { repo.itemRepMax(it.id, n) } } }, Modifier.width(46.dp))
                }
                Row(Modifier.padding(start = 40.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Rest", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(8.dp))
                    NumberField(rest, { v -> rest = v; v.toIntOrNull()?.let { n -> app.launch { repo.itemRest(it.id, n) } } }, Modifier.width(64.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("sec (${fmtDuration(rest.toIntOrNull() ?: 0)})", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }
        }
    }
    if (note) TextInputDialog("Note", it.note, singleLine = false, onConfirm = { n -> app.launch { repo.itemNote(it.id, n) } }, onDismiss = { note = false })
}
