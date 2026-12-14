package com.workouttracker.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.workouttracker.app.data.Repository
import com.workouttracker.app.data.Settings
import com.workouttracker.app.data.TestResult
import com.workouttracker.app.domain.fmtMiles
import com.workouttracker.app.domain.parseDuration

@Composable
fun LogBodyWeightDialog(unit: String, lastWeight: Double?, onSave: (Double) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(lastWeight?.let { com.workouttracker.app.domain.fmtWeight(it) } ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log body weight") },
        text = {
            OutlinedTextField(
                value = text, onValueChange = { text = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Weight ($unit)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { text.toDoubleOrNull()?.let(onSave); onDismiss() }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Log a mock assessment. Every field is optional, so you can log just the part you tested. */
@Composable
fun LogTestDialog(settings: Settings, onSave: (TestResult) -> Unit, onDismiss: () -> Unit) {
    var push by remember { mutableStateOf("") }
    var sit by remember { mutableStateOf("") }
    var dist by remember { mutableStateOf(fmtMiles(settings.targetRunDistance)) }
    var time by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log a mock test") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Fill in only what you tested today.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        push, { push = it.filter(Char::isDigit) }, label = { Text("Push-ups") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        sit, { sit = it.filter(Char::isDigit) }, label = { Text("Sit-ups/60s") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        dist, { dist = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Run (mi)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        time, { time = it.filter { c -> c.isDigit() || c == ':' } }, label = { Text("Time (m:ss)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val sec = parseDuration(time)
                val d = dist.toDoubleOrNull()
                val t = TestResult(
                    epochDay = Repository.today(), pushups = push.toIntOrNull(), situps = sit.toIntOrNull(),
                    runDistance = if (sec != null) d else null, runSec = if (d != null) sec else null,
                )
                if (t.pushups != null || t.situps != null || t.runSec != null) onSave(t)
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
