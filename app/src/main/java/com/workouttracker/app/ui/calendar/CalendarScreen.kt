package com.workouttracker.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workouttracker.app.data.SessionStatus
import com.workouttracker.app.data.WorkoutSession
import com.workouttracker.app.ui.LocalApp
import com.workouttracker.app.ui.components.ConfirmDialog
import com.workouttracker.app.ui.components.EmptyState
import com.workouttracker.app.ui.components.PickDateDialog
import com.workouttracker.app.ui.components.SectionCard
import com.workouttracker.app.ui.components.fmtDay
import com.workouttracker.app.ui.home.RoutinePickerDialog
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen() {
    val app = LocalApp.current
    val repo = app.repo
    val sessions by repo.dao.observeSessions().collectAsStateWithLifecycle(emptyList())
    val routines by repo.dao.observeRoutines().collectAsStateWithLifecycle(emptyList())
    val settings by repo.prefs.state.collectAsStateWithLifecycle()

    val todayEpoch = LocalDate.now().toEpochDay()
    var selected by rememberSaveable { mutableLongStateOf(todayEpoch) }
    var monthOffset by rememberSaveable { mutableStateOf(0L) }
    val month = YearMonth.now().plusMonths(monthOffset)
    val byDay = sessions.groupBy { it.epochDay }
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Calendar") },
                actions = {
                    TextButton(onClick = { monthOffset = 0; selected = todayEpoch }) { Text("Today") }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text(if (selected == todayEpoch) "Add workout" else if (selected > todayEpoch) "Schedule" else "Log workout") },
            )
        },
    ) { inner ->
        LazyColumn(
            Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                SectionCard(contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { monthOffset-- }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month") }
                        Text(
                            month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                            style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                        IconButton(onClick = { monthOffset++ }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month") }
                    }
                    MonthGrid(month, byDay, selected, todayEpoch, settings.testEpochDay) { selected = it }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(start = 6.dp)) {
                        Legend(MaterialTheme.colorScheme.primary, "Done", filled = true)
                        Legend(MaterialTheme.colorScheme.secondary, "Planned", filled = false)
                        Legend(MaterialTheme.colorScheme.tertiary, "Test day", filled = true)
                    }
                }
            }
            item {
                Text(
                    fmtDay(selected), style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                )
            }
            val daySessions = byDay[selected].orEmpty()
            if (selected == settings.testEpochDay) {
                item {
                    SectionCard(container = MaterialTheme.colorScheme.tertiaryContainer) {
                        Text("${settings.testName} day", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
            }
            if (daySessions.isEmpty()) {
                item {
                    EmptyState(
                        Icons.Filled.EventAvailable, "Nothing on this day",
                        if (selected >= todayEpoch) "Schedule a routine, or just start one when you get to the gym."
                        else "Rest days are part of training. You can still log a workout you forgot to record.",
                    )
                }
            }
            items(daySessions, key = { it.id }) { s -> SessionRow(s) }
        }
    }

    if (showAdd) {
        RoutinePickerDialog(
            routines = routines,
            title = if (selected > todayEpoch) "Schedule a routine" else "Add a workout",
            onPick = { r ->
                app.launch {
                    if (selected > todayEpoch) repo.schedule(r.id, selected)
                    else app.openWorkout(repo.startFromRoutine(r.id, selected))
                }
            },
            onEmpty = if (selected > todayEpoch) null else ({ app.launch { app.openWorkout(repo.startEmpty(selected)) } }),
            onDismiss = { showAdd = false },
        )
    }
}

@Composable
private fun Legend(color: androidx.compose.ui.graphics.Color, label: String, filled: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(8.dp).clip(CircleShape)
                .then(if (filled) Modifier.background(color) else Modifier.border(1.5.dp, color, CircleShape))
        )
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth, byDay: Map<Long, List<WorkoutSession>>, selected: Long, today: Long, testDay: Long,
    onSelect: (Long) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val first = month.atDay(1)
    val lead = (first.dayOfWeek.value - 1) // Monday-first
    val cells = lead + month.lengthOfMonth()
    val rows = (cells + 6) / 7
    Row(Modifier.fillMaxWidth()) {
        (1..7).forEach { d ->
            Text(
                java.time.DayOfWeek.of(d).getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
    Spacer(Modifier.height(4.dp))
    for (r in 0 until rows) {
        Row(Modifier.fillMaxWidth()) {
            for (c in 0 until 7) {
                val idx = r * 7 + c
                val dayNum = idx - lead + 1
                Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                    if (dayNum in 1..month.lengthOfMonth()) {
                        val date = month.atDay(dayNum).toEpochDay()
                        val list = byDay[date].orEmpty()
                        val done = list.any { it.status == SessionStatus.DONE }
                        val planned = list.any { it.status != SessionStatus.DONE }
                        val isSel = date == selected
                        val isToday = date == today
                        Box(
                            Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isSel -> cs.primary
                                        done -> cs.primary.copy(alpha = 0.16f)
                                        else -> androidx.compose.ui.graphics.Color.Transparent
                                    }
                                )
                                .then(if (isToday && !isSel) Modifier.border(1.5.dp, cs.primary, RoundedCornerShape(12.dp)) else Modifier)
                                .clickable { onSelect(date) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "$dayNum",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isToday || done) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSel) cs.onPrimary else cs.onSurface,
                            )
                            Row(
                                Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                if (done) Box(Modifier.size(5.dp).clip(CircleShape).background(if (isSel) cs.onPrimary else cs.primary))
                                if (planned) Box(Modifier.size(5.dp).clip(CircleShape).border(1.dp, if (isSel) cs.onPrimary else cs.secondary, CircleShape))
                                if (date == testDay) Box(Modifier.size(5.dp).clip(CircleShape).background(cs.tertiary))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionRow(s: WorkoutSession) {
    val app = LocalApp.current
    val repo = app.repo
    val cs = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    var move by remember { mutableStateOf(false) }
    var dup by remember { mutableStateOf(false) }
    var delete by remember { mutableStateOf(false) }

    SectionCard(onClick = { app.openWorkout(s.id) }, contentPadding = PaddingValues(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                when (s.status) {
                    SessionStatus.DONE -> Icons.Filled.CheckCircle
                    SessionStatus.ACTIVE -> Icons.Filled.PlayCircle
                    SessionStatus.PLANNED -> Icons.Filled.Schedule
                },
                null,
                tint = when (s.status) {
                    SessionStatus.DONE -> cs.primary
                    SessionStatus.ACTIVE -> cs.tertiary
                    SessionStatus.PLANNED -> cs.secondary
                },
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(s.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    when (s.status) {
                        SessionStatus.DONE -> "Completed" + (if (s.startedAt != null && s.finishedAt != null) " · ${(s.finishedAt - s.startedAt) / 60000} min" else "")
                        SessionStatus.ACTIVE -> "In progress"
                        SessionStatus.PLANNED -> "Planned · tap to start"
                    },
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                )
            }
            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Options") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Open") }, onClick = { menu = false; app.openWorkout(s.id) })
                DropdownMenuItem(text = { Text("Move to another day") }, onClick = { menu = false; move = true })
                DropdownMenuItem(text = { Text("Duplicate to a day") }, onClick = { menu = false; dup = true })
                DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; delete = true })
            }
        }
    }
    if (move) PickDateDialog(s.epochDay, "Move to", onPick = { d -> app.launch { repo.moveSession(s.id, d) } }, onDismiss = { move = false })
    if (dup) PickDateDialog(s.epochDay + 1, "Duplicate to", onPick = { d -> app.launch { repo.duplicateSession(s.id, d) } }, onDismiss = { dup = false })
    if (delete) ConfirmDialog("Delete ${s.name}?", "This can't be undone.", onConfirm = { app.launch { repo.deleteSession(s.id) } }, onDismiss = { delete = false })
}
