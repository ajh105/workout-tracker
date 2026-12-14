package com.workouttracker.app.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import kotlinx.serialization.Serializable

enum class ExerciseType { WEIGHT, BODYWEIGHT, ASSISTED, RUN }

enum class SessionStatus { PLANNED, ACTIVE, DONE }

@Serializable
@Entity(tableName = "exercises")
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: ExerciseType = ExerciseType.WEIGHT,
    val defaultRestSec: Int = 90,
    val weightStep: Double = 5.0,
    val notes: String = "",
)

@Serializable
@Entity(tableName = "routines")
data class Routine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val notes: String = "",
    val position: Int = 0,
    val inRotation: Boolean = false,
)

@Serializable
@Entity(
    tableName = "routine_items",
    foreignKeys = [
        ForeignKey(Routine::class, ["id"], ["routineId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Exercise::class, ["id"], ["exerciseId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("routineId"), Index("exerciseId")],
)
data class RoutineItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val exerciseId: Long,
    val position: Int = 0,
    val sets: Int = 3,
    val repMin: Int = 8,
    val repMax: Int = 12,
    val restSec: Int = 90,
    val note: String = "",
)

@Serializable
@Entity(tableName = "sessions", indices = [Index("epochDay")])
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val routineId: Long? = null,
    val name: String,
    val status: SessionStatus = SessionStatus.PLANNED,
    val startedAt: Long? = null,
    val finishedAt: Long? = null,
    val notes: String = "",
    val easyMode: Boolean = false,
)

@Serializable
@Entity(
    tableName = "session_exercises",
    foreignKeys = [
        ForeignKey(WorkoutSession::class, ["id"], ["sessionId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Exercise::class, ["id"], ["exerciseId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("sessionId"), Index("exerciseId")],
)
data class SessionExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    val position: Int = 0,
    val targetSets: Int = 3,
    val repMin: Int = 8,
    val repMax: Int = 12,
    val restSec: Int = 90,
    val note: String = "",
    // Run fields
    val runStage: Int? = null,
    val distance: Double? = null,
    val durationSec: Int? = null,
    val effort: Int? = null, // 1 easy, 2 moderate, 3 hard
    val completed: Boolean = false,
)

@Serializable
@Entity(
    tableName = "sets",
    foreignKeys = [
        ForeignKey(SessionExercise::class, ["id"], ["sessionExerciseId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("sessionExerciseId")],
)
data class SetEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionExerciseId: Long,
    val position: Int = 0,
    val weight: Double = 0.0,
    val reps: Int = 0,
    val done: Boolean = false,
    val warmup: Boolean = false,
)

@Serializable
@Entity(tableName = "body_weights")
data class BodyWeight(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val weight: Double,
)

@Serializable
@Entity(tableName = "test_results")
data class TestResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val pushups: Int? = null,
    val situps: Int? = null,
    val runDistance: Double? = null,
    val runSec: Int? = null,
    val notes: String = "",
)

// ---- Relations / query rows ----

data class RoutineItemFull(
    @Embedded val item: RoutineItem,
    @Relation(parentColumn = "exerciseId", entityColumn = "id")
    val exercise: Exercise,
)

data class SessionExerciseFull(
    @Embedded val se: SessionExercise,
    @Relation(parentColumn = "exerciseId", entityColumn = "id")
    val exercise: Exercise,
    @Relation(parentColumn = "id", entityColumn = "sessionExerciseId")
    val sets: List<SetEntry>,
) {
    val sortedSets: List<SetEntry> get() = sets.sortedBy { it.position }
}

/** One completed set with the date it was done. */
data class SetHistoryRow(
    val sessionId: Long,
    val epochDay: Long,
    val weight: Double,
    val reps: Int,
    val warmup: Boolean,
    val position: Int,
)

data class RunRow(
    val sessionId: Long,
    val epochDay: Long,
    val distance: Double?,
    val durationSec: Int?,
    val runStage: Int?,
    val effort: Int?,
)
