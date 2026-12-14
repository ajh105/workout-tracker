package com.workouttracker.app.domain

import com.workouttracker.app.data.Routine
import com.workouttracker.app.data.RunRow
import com.workouttracker.app.data.SessionStatus
import com.workouttracker.app.data.Settings
import com.workouttracker.app.data.TestResult
import com.workouttracker.app.data.WorkoutSession

data class RunEstimate(val sec: Int, val source: String, val epochDay: Long)

data class AssessmentStatus(
    val daysLeft: Long,
    val pushups: Int?,
    val situps: Int?,
    val run: RunEstimate?,
)

object Goals {
    fun runEstimate(tests: List<TestResult>, runs: List<RunRow>, settings: Settings, today: Long): RunEstimate? {
        val target = settings.targetRunDistance
        val candidates = buildList {
            tests.filter { (it.runDistance ?: 0.0) > 0 && (it.runSec ?: 0) > 0 }.forEach {
                val exact = kotlin.math.abs(it.runDistance!! - target) < 0.01
                add(
                    RunEstimate(
                        if (exact) it.runSec!! else Progression.predictSec(it.runDistance, it.runSec!!, target),
                        if (exact) "Timed test" else "Estimated from a ${fmtMiles(it.runDistance)} mi test",
                        it.epochDay,
                    )
                )
            }
            // Only continuous-ish runs (stage 3+, or no stage) of at least half a mile predict race pace well.
            runs.filter { (it.distance ?: 0.0) >= 0.5 && (it.durationSec ?: 0) > 0 && (it.runStage ?: 3) >= 3 }.forEach {
                add(
                    RunEstimate(
                        Progression.predictSec(it.distance!!, it.durationSec!!, target),
                        "Estimated from a ${fmtMiles(it.distance)} mi run", it.epochDay,
                    )
                )
            }
        }
        if (candidates.isEmpty()) return null
        val recent = candidates.filter { today - it.epochDay <= 28 }
        return (recent.ifEmpty { candidates }).let { list ->
            if (recent.isNotEmpty()) list.minBy { it.sec } else list.maxBy { it.epochDay }
        }
    }

    fun status(tests: List<TestResult>, runs: List<RunRow>, settings: Settings, today: Long) = AssessmentStatus(
        daysLeft = settings.testEpochDay - today,
        pushups = tests.lastOrNull { it.pushups != null }?.pushups,
        situps = tests.lastOrNull { it.situps != null }?.situps,
        run = runEstimate(tests, runs, settings, today),
    )

    /** The next routine in the A → B → C rotation, based on the last one you finished. Missed days don't matter. */
    fun nextUp(routines: List<Routine>, sessions: List<WorkoutSession>): Routine? {
        val rotation = routines.filter { it.inRotation }.sortedBy { it.position }
        if (rotation.isEmpty()) return routines.firstOrNull()
        val ids = rotation.map { it.id }.toSet()
        val last = sessions.filter { it.status == SessionStatus.DONE && it.routineId in ids }
            .maxWithOrNull(compareBy({ it.epochDay }, { it.finishedAt ?: 0L }, { it.id }))
            ?: return rotation.first()
        val idx = rotation.indexOfFirst { it.id == last.routineId }
        return rotation[(idx + 1) % rotation.size]
    }

    fun daysSinceLastWorkout(sessions: List<WorkoutSession>, today: Long): Long? =
        sessions.filter { it.status == SessionStatus.DONE }.maxOfOrNull { it.epochDay }?.let { today - it }
}

fun fmtMiles(d: Double): String =
    if (d % 1.0 == 0.0) d.toInt().toString() else String.format(java.util.Locale.US, "%.2f", d).trimEnd('0').trimEnd('.')
