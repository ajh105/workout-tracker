package com.workouttracker.app.domain

import com.workouttracker.app.data.ExerciseType
import com.workouttracker.app.data.SetHistoryRow
import kotlin.math.pow
import kotlin.math.roundToInt

/** Working sets from one past session. */
data class PastSession(val sessionId: Long, val epochDay: Long, val sets: List<SetHistoryRow>)

data class Suggestion(
    val weight: Double,
    val reps: Int,
    val message: String,
    val increase: Boolean,
)

object Progression {

    fun e1rm(weight: Double, reps: Int): Double =
        if (reps <= 0 || weight <= 0) 0.0 else if (reps == 1) weight else weight * (1 + reps / 30.0)

    fun roundToStep(value: Double, step: Double): Double {
        if (step <= 0) return (value * 2).roundToInt() / 2.0
        return (value / step).roundToInt() * step
    }

    /** Groups history rows into sessions (working sets only), oldest first. */
    fun sessions(rows: List<SetHistoryRow>, excludeSessionId: Long? = null): List<PastSession> =
        rows.filter { !it.warmup && it.sessionId != excludeSessionId }
            .groupBy { it.sessionId }
            .map { (id, sets) -> PastSession(id, sets.first().epochDay, sets) }
            .sortedWith(compareBy({ it.epochDay }, { it.sessionId }))

    /**
     * Double progression: work inside the rep range; once every working set reaches the top of the range,
     * add weight (or remove assistance) and drop back to the bottom of the range.
     */
    fun suggest(
        type: ExerciseType,
        last: PastSession?,
        repMin: Int,
        repMax: Int,
        step: Double,
        unit: String,
    ): Suggestion? {
        if (last == null || last.sets.isEmpty() || type == ExerciseType.RUN) return null
        val top = if (repMax > 0) repMax else repMin
        val allTop = top > 0 && last.sets.all { it.reps >= top }
        val topWeight = last.sets.maxOf { it.weight }
        return when (type) {
            ExerciseType.WEIGHT -> if (allTop && step > 0) {
                val w = topWeight + step
                Suggestion(w, repMin.coerceAtLeast(1), "Hit $top on every set. Go up to ${fmtWeight(w)} $unit", true)
            } else {
                val bestReps = last.sets.filter { it.weight == topWeight }.maxOf { it.reps }
                val target = (bestReps + 1).coerceAtMost(top.coerceAtLeast(1)).coerceAtLeast(repMin)
                Suggestion(topWeight, target, "Stay at ${fmtWeight(topWeight)} $unit and aim for $target reps", false)
            }
            ExerciseType.ASSISTED -> {
                val minAssist = last.sets.minOf { it.weight }
                if (allTop && minAssist > 0) {
                    val w = (minAssist - step).coerceAtLeast(0.0)
                    Suggestion(w, repMin, if (w == 0.0) "Try them unassisted" else "Drop assistance to ${fmtWeight(w)} $unit", true)
                } else {
                    val best = last.sets.maxOf { it.reps }
                    val target = (best + 1).coerceAtMost(top.coerceAtLeast(1))
                    Suggestion(minAssist, target, "Aim for $target reps", false)
                }
            }
            ExerciseType.BODYWEIGHT -> {
                val best = last.sets.maxOf { it.reps }
                if (allTop) Suggestion(0.0, best + 1, "Top of range on every set. Push for ${best + 1}", true)
                else Suggestion(0.0, (best + 1).coerceAtMost(top), "Aim for ${(best + 1).coerceAtMost(top)} reps", false)
            }
            ExerciseType.RUN -> null
        }
    }

    data class Prs(
        val bestE1rm: Double,
        val heaviest: Double,
        val mostReps: Int,
        val bestByReps: Map<Int, Double>, // reps -> heaviest weight
        val bestVolume: Double,
    )

    fun prs(sessions: List<PastSession>): Prs? {
        val sets = sessions.flatMap { it.sets }
        if (sets.isEmpty()) return null
        val byReps = sets.filter { it.reps in 1..20 }.groupBy { it.reps }
            .mapValues { (_, v) -> v.maxOf { it.weight } }.toSortedMap()
        return Prs(
            bestE1rm = sets.maxOf { e1rm(it.weight, it.reps) },
            heaviest = sets.maxOf { it.weight },
            mostReps = sets.maxOf { it.reps },
            bestByReps = byReps,
            bestVolume = sessions.maxOf { s -> s.sets.sumOf { it.weight * it.reps } },
        )
    }

    /** Riegel race-time prediction. */
    fun predictSec(distance: Double, sec: Int, targetDistance: Double): Int =
        (sec * (targetDistance / distance).pow(1.06)).roundToInt()
}

fun fmtWeight(w: Double): String =
    if (w % 1.0 == 0.0) w.toInt().toString() else String.format(java.util.Locale.US, "%.1f", w).trimEnd('0').trimEnd('.')

fun fmtDuration(totalSec: Int): String {
    val s = totalSec.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}

/** Parses "13:59", "1:02:03" or plain minutes "14". */
fun parseDuration(text: String): Int? {
    val t = text.trim()
    if (t.isEmpty()) return null
    val parts = t.split(":").map { it.trim().toIntOrNull() ?: return null }
    return when (parts.size) {
        1 -> parts[0] * 60
        2 -> parts[0] * 60 + parts[1]
        3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
        else -> null
    }
}

fun fmtPace(sec: Int, distance: Double): String =
    if (distance <= 0) "–" else fmtDuration((sec / distance).roundToInt()) + " /mi"
