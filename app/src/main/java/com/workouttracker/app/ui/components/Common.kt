package com.workouttracker.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Canvas
import com.workouttracker.app.data.Exercise
import com.workouttracker.app.data.ExerciseType
import com.workouttracker.app.ui.theme.NumberStyle
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

// ---------- Dates ----------

fun LocalDate.weekStart(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

fun fmtDay(epochDay: Long): String {
    val d = LocalDate.ofEpochDay(epochDay)
    val today = LocalDate.now()
    return when (d) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        today.plusDays(1) -> "Tomorrow"
        else -> d.format(
            DateTimeFormatter.ofPattern(if (d.year == today.year) "EEE, MMM d" else "MMM d, yyyy", Locale.getDefault())
        )
    }
}

fun fmtShortDay(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))

fun exerciseIcon(type: ExerciseType): ImageVector = when (type) {
    ExerciseType.WEIGHT -> Icons.Filled.FitnessCenter
    ExerciseType.BODYWEIGHT -> Icons.Filled.SelfImprovement
    ExerciseType.ASSISTED -> Icons.Filled.AccessibilityNew
    ExerciseType.RUN -> Icons.Filled.DirectionsRun
}

fun typeLabel(type: ExerciseType): String = when (type) {
    ExerciseType.WEIGHT -> "Weight × reps"
    ExerciseType.BODYWEIGHT -> "Bodyweight reps"
    ExerciseType.ASSISTED -> "Assisted (assist weight × reps)"
    ExerciseType.RUN -> "Run (distance & time)"
}

// ---------- Layout bits ----------

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    container: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CardDefaults.cardColors(containerColor = container)
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = colors) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    } else {
        Card(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = colors) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text.uppercase(), style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

@Composable
fun Pill(text: String, color: Color = MaterialTheme.colorScheme.primaryContainer, textColor: Color = MaterialTheme.colorScheme.onPrimaryContainer) {
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(color).padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = textColor, maxLines = 1)
    }
}

@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary, height: Dp = 8.dp) {
    Box(
        modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(height).clip(RoundedCornerShape(50)).background(color)
        )
    }
}

/** Compact numeric field used in set rows. */
@Composable
fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    decimal: Boolean = false,
    placeholder: String = "",
    highlight: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    BasicTextField(
        value = value,
        onValueChange = { new ->
            val filtered = new.filter { it.isDigit() || (decimal && it == '.') }
            if (filtered.count { it == '.' } <= 1 && filtered.length <= 6) onValueChange(filtered)
        },
        singleLine = true,
        textStyle = NumberStyle.copy(color = cs.onSurface, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(cs.primary),
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier,
        decorationBox = { inner ->
            Box(
                Modifier.clip(RoundedCornerShape(10.dp))
                    .background(if (highlight) cs.primary.copy(alpha = 0.14f) else cs.surfaceContainerHighest)
                    .padding(vertical = 9.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (value.isEmpty()) Text(placeholder, style = NumberStyle, color = cs.onSurfaceVariant.copy(alpha = 0.5f))
                inner()
            }
        },
    )
}

@Composable
fun Stepper(value: Int, onChange: (Int) -> Unit, min: Int = 0, max: Int = 99, label: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (label != null) Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 4.dp))
        IconButton(onClick = { if (value > min) onChange(value - 1) }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Filled.Remove, "Less")
        }
        Text("$value", style = NumberStyle, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
        IconButton(onClick = { if (value < max) onChange(value + 1) }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Filled.Add, "More")
        }
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, body: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer) }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

// ---------- Dialogs ----------

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String = "Delete", onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun TextInputDialog(
    title: String,
    initial: String = "",
    label: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    confirm: String = "Save",
    duration: Boolean = false,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            if (duration) DurationField(text, { text = it }, label.ifEmpty { "Time" }, Modifier.fillMaxWidth())
            else OutlinedTextField(
                value = text, onValueChange = { text = it }, label = { if (label.isNotEmpty()) Text(label) },
                singleLine = singleLine, minLines = if (singleLine) 1 else 3,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(text.trim()); onDismiss() }) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/**
 * Formats typed digits stopwatch-style so no colon key is needed:
 * "3" → "0:03", "300" → "3:00", "1359" → "13:59", "10203" → "1:02:03".
 */
fun formatDurationDigits(raw: String): String {
    val d = raw.filter(Char::isDigit).trimStart('0').take(6)
    if (d.isEmpty()) return if (raw.any(Char::isDigit)) "0:00" else ""
    val ss = d.takeLast(2).padStart(2, '0')
    val rest = d.dropLast(2)
    return if (rest.length > 2) "${rest.dropLast(2)}:${rest.takeLast(2)}:$ss" else "${rest.ifEmpty { "0" }}:$ss"
}

/** Time field for the number keypad: type digits, the colon fills in by itself. Value is "m:ss" text. */
@Composable
fun DurationField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    val shown = formatDurationDigits(value)
    OutlinedTextField(
        value = androidx.compose.ui.text.input.TextFieldValue(shown, androidx.compose.ui.text.TextRange(shown.length)),
        onValueChange = { v ->
            val next = formatDurationDigits(v.text)
            if (next != shown) onValueChange(next)
        },
        label = { Text(label) }, singleLine = true,
        placeholder = { Text("e.g. 2830 = 28:30") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

@Composable
fun PickDateDialog(initialEpochDay: Long, title: String = "Pick a date", onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = LocalDate.ofEpochDay(initialEpochDay).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(Math.floorDiv(it, 86_400_000L)) }
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        DatePicker(state = state, title = { Text(title, Modifier.padding(start = 24.dp, top = 16.dp)) })
    }
}

/** Searchable exercise list with "create new" shortcut. */
@Composable
fun ExercisePickerDialog(
    exercises: List<Exercise>,
    onPick: (Exercise) -> Unit,
    onCreate: (name: String, type: ExerciseType) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var newType by remember { mutableStateOf(ExerciseType.WEIGHT) }
    val filtered = exercises.filter { it.name.contains(query.trim(), ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add exercise") },
        text = {
            Column {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    placeholder = { Text("Search or type a new name") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 340.dp)) {
                    items(filtered, key = { it.id }) { ex ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onPick(ex); onDismiss() }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(exerciseIcon(ex.type), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(ex.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    val q = query.trim()
                    if (q.isNotEmpty() && exercises.none { it.name.equals(q, ignoreCase = true) }) {
                        item {
                            HorizontalDivider(Modifier.padding(vertical = 6.dp))
                            Text("Create \"$q\" as:", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ExerciseType.entries.forEach { t ->
                                    FilterChip(
                                        selected = newType == t, onClick = { newType = t },
                                        label = {
                                            Text(when (t) {
                                                ExerciseType.WEIGHT -> "Weight"; ExerciseType.BODYWEIGHT -> "Body"
                                                ExerciseType.ASSISTED -> "Assist"; ExerciseType.RUN -> "Run"
                                            })
                                        },
                                    )
                                }
                            }
                            TextButton(onClick = { onCreate(q, newType); onDismiss() }) {
                                Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text("Create and add")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

// ---------- Charts ----------

data class ChartPoint(val x: Float, val y: Float, val label: String = "")

/** Smooth-ish line chart with a gradient fill, min/max labels and the latest value highlighted. */
@Composable
fun LineChart(
    points: List<ChartPoint>,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    formatY: (Float) -> String = { fmt1(it) },
    targetY: Float? = null,
    invertY: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    if (points.size < 2) {
        Box(modifier.fillMaxWidth().height(height / 2), contentAlignment = Alignment.Center) {
            Text(
                if (points.isEmpty()) "No data yet" else "One entry so far: ${formatY(points[0].y)}. Log another to see a trend.",
                style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, textAlign = TextAlign.Center,
            )
        }
        return
    }
    val ys = points.map { it.y } + listOfNotNull(targetY)
    var minY = ys.min(); var maxY = ys.max()
    if (maxY - minY < 1e-3f) { minY -= 1f; maxY += 1f }
    val pad = (maxY - minY) * 0.12f
    minY -= pad; maxY += pad
    val minX = points.minOf { it.x }; val maxX = points.maxOf { it.x }.let { if (it == minX) minX + 1 else it }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            Text(formatY(if (invertY) points.minOf { it.y } else points.maxOf { it.y }), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Text("Latest ${formatY(points.last().y)}", style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.SemiBold)
        }
        Canvas(Modifier.fillMaxWidth().height(height).padding(vertical = 8.dp)) {
            fun px(x: Float) = (x - minX) / (maxX - minX) * size.width
            fun py(y: Float): Float {
                val f = (y - minY) / (maxY - minY)
                return if (invertY) f * size.height else size.height - f * size.height
            }
            for (i in 0..3) {
                val y = size.height * i / 3f
                drawLine(cs.outlineVariant, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }
            if (targetY != null) {
                val ty = py(targetY)
                var x = 0f
                while (x < size.width) {
                    drawLine(cs.tertiary, Offset(x, ty), Offset((x + 12f).coerceAtMost(size.width), ty), strokeWidth = 3f)
                    x += 22f
                }
            }
            val line = Path()
            points.forEachIndexed { i, p ->
                val o = Offset(px(p.x), py(p.y))
                if (i == 0) line.moveTo(o.x, o.y) else line.lineTo(o.x, o.y)
            }
            val fill = Path().apply {
                addPath(line)
                lineTo(px(points.last().x), size.height)
                lineTo(px(points.first().x), size.height)
                close()
            }
            drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), Color.Transparent)))
            drawPath(line, color, style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            points.forEachIndexed { i, p ->
                val o = Offset(px(p.x), py(p.y))
                val last = i == points.lastIndex
                drawCircle(cs.surfaceContainer, radius = if (last) 12f else 8f, center = o)
                drawCircle(color, radius = if (last) 9f else 5f, center = o)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Text(points.first().label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Text(points.last().label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
    }
}

@Composable
fun BarChart(values: List<Pair<String, Int>>, target: Int, modifier: Modifier = Modifier, height: Dp = 110.dp) {
    val cs = MaterialTheme.colorScheme
    val maxV = maxOf(target, values.maxOfOrNull { it.second } ?: 0, 1)
    Row(modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        values.forEachIndexed { i, (label, v) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (v > 0) "$v" else "", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                val f = v / maxV.toFloat()
                Box(
                    Modifier.fillMaxWidth().height((height - 36.dp) * f.coerceAtLeast(0.04f))
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(
                            when {
                                v >= target -> cs.primary
                                v > 0 -> cs.primary.copy(alpha = 0.55f)
                                else -> cs.surfaceVariant
                            }
                        )
                        .then(if (i == values.lastIndex) Modifier.border(1.dp, cs.primary, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)) else Modifier)
                )
                Spacer(Modifier.height(4.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

fun fmt1(v: Float): String =
    if (v % 1f == 0f) v.toInt().toString() else String.format(Locale.US, "%.1f", v)
