package com.workouttracker.app.ui.routines

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workouttracker.app.data.ExerciseType
import com.workouttracker.app.data.Routine
import com.workouttracker.app.data.RoutineItemFull
import com.workouttracker.app.ui.LocalApp
import com.workouttracker.app.ui.components.ConfirmDialog
import com.workouttracker.app.ui.components.EmptyState
import com.workouttracker.app.ui.components.PickDateDialog
import com.workouttracker.app.ui.components.Pill
import com.workouttracker.app.ui.components.SectionTitle
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.time.LocalDate

@Composable
fun RoutinesScreen() {
    val app = LocalApp.current
    val repo = app.repo
    val routines by repo.dao.observeRoutines().collectAsStateWithLifecycle(emptyList())
    val items by repo.dao.observeAllRoutineItems().collectAsStateWithLifecycle(emptyList())
    val byRoutine = items.groupBy { it.item.routineId }

    var local by remember { mutableStateOf(routines) }
    LaunchedEffect(routines) { local = routines }
    val listState = rememberLazyListState()
    val reorder = rememberReorderableLazyListState(listState) { from, to ->
        val f = local.indexOfFirst { it.id == from.key }
        val t = local.indexOfFirst { it.id == to.key }
        if (f >= 0 && t >= 0) local = local.toMutableList().apply { add(t, removeAt(f)) }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Routines") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { app.launch { app.openRoutine(repo.createRoutine()) } },
                icon = { Icon(Icons.Filled.Add, null) }, text = { Text("New routine") },
            )
        },
    ) { inner ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "hint") {
                SectionTitle("Drag to reorder · Rotation = your A → B → C cycle")
            }
            if (local.isEmpty()) item(key = "empty") {
                EmptyState(Icons.Filled.ListAlt, "No routines yet", "Create a routine, then start it from Today or schedule it on the calendar.")
            }
            items(local, key = { it.id }) { r ->
                ReorderableItem(reorder, key = r.id) { dragging ->
                    RoutineCard(
                        r, byRoutine[r.id].orEmpty(), dragging,
                        Modifier.draggableHandle(onDragStopped = { app.launch { repo.reorderRoutines(local) } }),
                    )
                }
            }
        }
    }
}

@Composable
private fun RoutineCard(r: Routine, items: List<RoutineItemFull>, dragging: Boolean, handle: Modifier) {
    val app = LocalApp.current
    val repo = app.repo
    val cs = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    var schedule by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf(false) }

    Surface(
        onClick = { app.openRoutine(r.id) },
        shape = MaterialTheme.shapes.large,
        color = if (dragging) cs.surfaceContainerHighest else cs.surfaceContainer,
        shadowElevation = if (dragging) 8.dp else 0.dp,
    ) {
        Row(Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.DragIndicator, "Drag to reorder", tint = cs.onSurfaceVariant.copy(alpha = 0.6f), modifier = handle.padding(8.dp).size(20.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(r.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (r.inRotation) { Spacer(Modifier.width(8.dp)); Pill("Rotation") }
                }
                val lifts = items.count { it.exercise.type != ExerciseType.RUN }
                val hasRun = items.any { it.exercise.type == ExerciseType.RUN }
                Text(
                    "$lifts exercises" + (if (hasRun) " + run" else "") + " · " + items.filter { it.exercise.type != ExerciseType.RUN }.sumOf { it.item.sets } + " sets",
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                )
                Text(
                    items.joinToString(", ") { it.exercise.name },
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            FilledTonalIconButton(onClick = { app.launch { app.openWorkout(repo.startFromRoutine(r.id)) } }) {
                Icon(Icons.Filled.PlayArrow, "Start now")
            }
            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Options") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Edit") }, onClick = { menu = false; app.openRoutine(r.id) })
                DropdownMenuItem(text = { Text("Schedule on a day") }, onClick = { menu = false; schedule = true })
                DropdownMenuItem(text = { Text("Duplicate") }, onClick = { menu = false; app.launch { repo.duplicateRoutine(r.id) } })
                DropdownMenuItem(
                    text = { Text(if (r.inRotation) "Remove from rotation" else "Add to rotation") },
                    onClick = { menu = false; app.launch { repo.routineRotation(r.id, !r.inRotation) } },
                )
                DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; delete = true })
            }
        }
    }
    if (schedule) PickDateDialog(LocalDate.now().toEpochDay(), "Schedule ${r.name}", onPick = { d -> app.launch { repo.schedule(r.id, d) } }, onDismiss = { schedule = false })
    if (delete) ConfirmDialog("Delete ${r.name}?", "Past workouts made from it are kept.", onConfirm = { app.launch { repo.deleteRoutine(r) } }, onDismiss = { delete = false })
}
