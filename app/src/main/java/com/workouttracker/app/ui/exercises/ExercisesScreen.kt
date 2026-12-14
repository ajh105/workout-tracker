package com.workouttracker.app.ui.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workouttracker.app.data.Exercise
import com.workouttracker.app.data.ExerciseType
import com.workouttracker.app.domain.fmtWeight
import com.workouttracker.app.ui.LocalApp
import com.workouttracker.app.ui.components.exerciseIcon
import com.workouttracker.app.ui.components.typeLabel

@Composable
fun ExercisesScreen() {
    val app = LocalApp.current
    val exercises by app.repo.dao.observeExercises().collectAsStateWithLifecycle(emptyList())
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Exercise?>(null) }
    val filtered = exercises.filter { it.name.contains(query.trim(), ignoreCase = true) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Exercises") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { editing = Exercise(name = "") }, icon = { Icon(Icons.Filled.Add, null) }, text = { Text("New exercise") })
        },
    ) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, null) }, placeholder = { Text("Search exercises") },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                )
            }
            items(filtered, key = { it.id }) { ex ->
                Surface(onClick = { app.openExercise(ex.id) }, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(exerciseIcon(ex.type), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(ex.name, style = MaterialTheme.typography.titleMedium)
                            Text(typeLabel(ex.type), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    editing?.let { ex ->
        ExerciseEditDialog(ex, onSave = { app.launch { app.repo.saveExercise(it) } }, onDismiss = { editing = null })
    }
}

@Composable
fun ExerciseEditDialog(initial: Exercise, onSave: (Exercise) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var type by remember { mutableStateOf(initial.type) }
    var rest by remember { mutableStateOf(initial.defaultRestSec.toString()) }
    var step by remember { mutableStateOf(fmtWeight(initial.weightStep)) }
    var notes by remember { mutableStateOf(initial.notes) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "New exercise" else "Edit exercise") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Type", style = MaterialTheme.typography.labelLarge)
                Column {
                    ExerciseType.entries.forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(typeLabel(t)) })
                    }
                }
                if (type != ExerciseType.RUN) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            rest, { rest = it.filter(Char::isDigit) }, label = { Text("Rest (sec)") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f),
                        )
                        if (type != ExerciseType.BODYWEIGHT) OutlinedTextField(
                            step, { step = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Weight step") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f),
                        )
                    }
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes (seat height, grip…)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) onSave(
                    initial.copy(
                        name = name.trim(), type = type, defaultRestSec = rest.toIntOrNull() ?: 0,
                        weightStep = step.toDoubleOrNull() ?: initial.weightStep, notes = notes,
                    )
                )
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
