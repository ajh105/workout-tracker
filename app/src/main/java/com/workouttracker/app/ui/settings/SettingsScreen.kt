package com.workouttracker.app.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workouttracker.app.domain.fmtDuration
import com.workouttracker.app.domain.fmtMiles
import com.workouttracker.app.domain.parseDuration
import com.workouttracker.app.ui.LocalApp
import com.workouttracker.app.ui.components.ConfirmDialog
import com.workouttracker.app.ui.components.PickDateDialog
import com.workouttracker.app.ui.components.SectionCard
import com.workouttracker.app.ui.components.SectionTitle
import com.workouttracker.app.ui.components.Stepper
import com.workouttracker.app.ui.components.TextInputDialog
import com.workouttracker.app.ui.components.fmtDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun SettingsScreen() {
    val app = LocalApp.current
    val repo = app.repo
    val prefs = repo.prefs
    val s by prefs.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pickTestDate by remember { mutableStateOf(false) }
    var editField by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<android.net.Uri?>(null) }

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) app.launch {
            val ok = runCatching {
                val json = repo.exportJson()
                withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) } }
            }.isSuccess
            Toast.makeText(context, if (ok) "Backup saved" else "Backup failed", Toast.LENGTH_SHORT).show()
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pendingImport = uri }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = { app.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                title = { Text("Settings") },
            )
        },
    ) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { SectionTitle("Training") }
            item {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Units", Modifier.weight(1f))
                        SingleChoiceSegmentedButtonRow {
                            listOf("lb", "kg").forEachIndexed { i, u ->
                                SegmentedButton(
                                    selected = s.unit == u, onClick = { prefs.update { it.copy(unit = u) } },
                                    shape = SegmentedButtonDefaults.itemShape(i, 2),
                                ) { Text(u) }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Weekly goal")
                            Text("Workouts per week", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Stepper(s.weeklyTarget, { v -> prefs.update { it.copy(weeklyTarget = v) } }, min = 1, max = 7)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Welcome-back after")
                            Text("Days off before suggesting an easy session", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Stepper(s.returnGapDays, { v -> prefs.update { it.copy(returnGapDays = v) } }, min = 3, max = 30)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Run stage")
                            Text("Used for new workouts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Stepper(s.runStage, { v -> prefs.update { it.copy(runStage = v) } }, min = 1, max = 4)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Stage 3 run length")
                            Text("Minutes of continuous running", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Stepper(s.stage3Minutes, { v -> prefs.update { it.copy(stage3Minutes = v) } }, min = 5, max = 60)
                    }
                }
            }

            item { SectionTitle("Goal test") }
            item {
                SectionCard {
                    SettingRow("Name", s.testName) { editField = "name" }
                    SettingRow("Date", fmtDay(s.testEpochDay)) { pickTestDate = true }
                    SettingRow("Push-ups target", "${s.targetPushups}") { editField = "push" }
                    SettingRow("Sit-ups target (60 s)", "${s.targetSitups}") { editField = "sit" }
                    SettingRow("Run distance", "${fmtMiles(s.targetRunDistance)} mi") { editField = "dist" }
                    SettingRow("Run time target", fmtDuration(s.targetRunSec)) { editField = "time" }
                }
            }

            item { SectionTitle("Backup") }
            item {
                SectionCard {
                    Text(
                        "All data lives only on this phone. Export a backup now and then (save it to Google Drive) so a lost or new phone doesn't wipe your history.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.padding(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { exporter.launch("workouts-${LocalDate.now()}.json") }) {
                            Icon(Icons.Filled.Download, null); Spacer(Modifier.width(6.dp)); Text("Export")
                        }
                        OutlinedButton(onClick = { importer.launch(arrayOf("application/json", "*/*")) }) {
                            Icon(Icons.Filled.Upload, null); Spacer(Modifier.width(6.dp)); Text("Restore")
                        }
                    }
                }
            }
        }
    }

    if (pickTestDate) PickDateDialog(s.testEpochDay, "Test date", onPick = { d -> prefs.update { it.copy(testEpochDay = d) } }, onDismiss = { pickTestDate = false })
    when (editField) {
        "name" -> TextInputDialog("Test name", s.testName, onConfirm = { v -> if (v.isNotBlank()) prefs.update { it.copy(testName = v) } }, onDismiss = { editField = null })
        "push" -> TextInputDialog("Push-ups target", "${s.targetPushups}", keyboardType = KeyboardType.Number, onConfirm = { v -> v.toIntOrNull()?.let { n -> prefs.update { it.copy(targetPushups = n) } } }, onDismiss = { editField = null })
        "sit" -> TextInputDialog("Sit-ups target", "${s.targetSitups}", keyboardType = KeyboardType.Number, onConfirm = { v -> v.toIntOrNull()?.let { n -> prefs.update { it.copy(targetSitups = n) } } }, onDismiss = { editField = null })
        "dist" -> TextInputDialog("Run distance (mi)", fmtMiles(s.targetRunDistance), keyboardType = KeyboardType.Decimal, onConfirm = { v -> v.toDoubleOrNull()?.let { n -> prefs.update { it.copy(targetRunDistance = n) } } }, onDismiss = { editField = null })
        "time" -> TextInputDialog("Run time (m:ss)", fmtDuration(s.targetRunSec), duration = true, onConfirm = { v -> parseDuration(v)?.let { n -> prefs.update { it.copy(targetRunSec = n) } } }, onDismiss = { editField = null })
    }
    pendingImport?.let { uri ->
        ConfirmDialog(
            "Restore backup?", "This replaces everything in the app with the backup's contents.", "Restore",
            onConfirm = {
                app.launch {
                    val ok = runCatching {
                        val text = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } }
                        repo.importJson(text ?: error("empty"))
                    }.isSuccess
                    Toast.makeText(context, if (ok) "Backup restored" else "Couldn't read that file", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { pendingImport = null },
        )
    }
}

@Composable
private fun SettingRow(label: String, value: String, onClick: () -> Unit) {
    androidx.compose.material3.TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
        Text(value, color = MaterialTheme.colorScheme.primary)
    }
}
