package com.workouttracker.app.data

import androidx.room.withTransaction
import com.workouttracker.app.domain.Progression
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
data class Backup(
    val version: Int = 1,
    val exercises: List<Exercise>,
    val routines: List<Routine>,
    val routineItems: List<RoutineItem>,
    val sessions: List<WorkoutSession>,
    val sessionExercises: List<SessionExercise>,
    val sets: List<SetEntry>,
    val bodyWeights: List<BodyWeight>,
    val tests: List<TestResult>,
)

class Repository(private val db: AppDatabase, val prefs: Prefs) {
    val dao = db.dao()
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }

    suspend fun seedIfNeeded() {
        if (prefs.value.seeded) return
        Seed.run(dao)
        prefs.update { it.copy(seeded = true) }
    }

    // ---------- Sessions ----------

    /** Creates a session from a routine and starts it right away. */
    suspend fun startFromRoutine(routineId: Long, epochDay: Long = today(), easy: Boolean = false): Long =
        db.withTransaction {
            val r = dao.getRoutine(routineId)
            val id = dao.insertSession(
                WorkoutSession(
                    epochDay = epochDay, routineId = routineId, name = r?.name ?: "Workout",
                    status = SessionStatus.ACTIVE, startedAt = System.currentTimeMillis(), easyMode = easy,
                )
            )
            buildFromRoutine(id, routineId, easy)
            id
        }

    suspend fun startEmpty(epochDay: Long = today()): Long = dao.insertSession(
        WorkoutSession(
            epochDay = epochDay, name = "Workout", status = SessionStatus.ACTIVE,
            startedAt = System.currentTimeMillis(),
        )
    )

    suspend fun schedule(routineId: Long, epochDay: Long): Long {
        val r = dao.getRoutine(routineId)
        return dao.insertSession(WorkoutSession(epochDay = epochDay, routineId = routineId, name = r?.name ?: "Workout"))
    }

    /** Starts a planned session. Fresh targets are filled in now, so they use your latest numbers. */
    suspend fun startPlanned(sessionId: Long, easy: Boolean = false) = db.withTransaction {
        val s = dao.getSession(sessionId) ?: return@withTransaction
        if (dao.sessionExercises(sessionId).isEmpty() && s.routineId != null) {
            buildFromRoutine(sessionId, s.routineId, easy)
        }
        dao.updateSession(
            s.copy(status = SessionStatus.ACTIVE, startedAt = System.currentTimeMillis(), easyMode = easy || s.easyMode)
        )
    }

    private suspend fun buildFromRoutine(sessionId: Long, routineId: Long, easy: Boolean) {
        dao.routineItems(routineId).forEachIndexed { i, item ->
            val ex = dao.getExercise(item.exerciseId) ?: return@forEachIndexed
            addExerciseInternal(sessionId, ex, i, item.sets, item.repMin, item.repMax, item.restSec, item.note, easy)
        }
    }

    private suspend fun addExerciseInternal(
        sessionId: Long, ex: Exercise, position: Int, sets: Int, repMin: Int, repMax: Int,
        rest: Int, note: String, easy: Boolean,
    ) {
        val seId = dao.insertSessionExercise(
            SessionExercise(
                sessionId = sessionId, exerciseId = ex.id, position = position, targetSets = sets,
                repMin = repMin, repMax = repMax, restSec = rest, note = note,
                runStage = if (ex.type == ExerciseType.RUN) prefs.value.runStage else null,
            )
        )
        if (ex.type == ExerciseType.RUN) return
        val last = Progression.sessions(dao.setHistory(ex.id), excludeSessionId = sessionId).lastOrNull()
        val sug = Progression.suggest(ex.type, last, repMin, repMax, ex.weightStep, prefs.value.unit)
        val count = sets.coerceAtLeast(1)
        val entries = (0 until count).map { i ->
            val lastSet = last?.sets?.getOrNull(i) ?: last?.sets?.lastOrNull()
            var weight = sug?.weight ?: lastSet?.weight ?: 0.0
            val reps = sug?.reps ?: lastSet?.reps ?: if (repMin > 0) repMin else 0
            if (easy && weight > 0) {
                weight = when (ex.type) {
                    // Easier = less load, or more assistance for assisted movements.
                    ExerciseType.ASSISTED -> Progression.roundToStep(weight + ex.weightStep, ex.weightStep)
                    else -> Progression.roundToStep(weight * 0.9, ex.weightStep)
                }
            }
            SetEntry(sessionExerciseId = seId, position = i, weight = weight, reps = reps)
        }
        dao.insertSets(entries)
    }

    suspend fun addExerciseToSession(sessionId: Long, exerciseId: Long) {
        val ex = dao.getExercise(exerciseId) ?: return
        val pos = dao.sessionExercises(sessionId).size
        val isRun = ex.type == ExerciseType.RUN
        addExerciseInternal(
            sessionId, ex, pos, if (isRun) 1 else 3, if (isRun) 0 else 8, if (isRun) 0 else 12,
            ex.defaultRestSec, "", dao.getSession(sessionId)?.easyMode == true,
        )
    }

    suspend fun removeSessionExercise(seId: Long) = dao.deleteSessionExercise(seId)

    suspend fun reorderSessionExercises(ordered: List<SessionExercise>) =
        dao.updateSessionExercises(ordered.mapIndexed { i, se -> se.copy(position = i) })

    suspend fun updateSessionExercise(se: SessionExercise) = dao.updateSessionExercise(se)

    suspend fun addSet(seId: Long) {
        val sets = dao.setsFor(seId)
        val last = sets.lastOrNull()
        dao.insertSet(
            SetEntry(
                sessionExerciseId = seId, position = (sets.maxOfOrNull { it.position } ?: -1) + 1,
                weight = last?.weight ?: 0.0, reps = last?.reps ?: 0,
            )
        )
    }

    suspend fun duplicateSet(set: SetEntry) {
        val sets = dao.setsFor(set.sessionExerciseId)
        val shifted = sets.filter { it.position > set.position }.map { it.copy(position = it.position + 1) }
        dao.updateSets(shifted)
        dao.insertSet(set.copy(id = 0, position = set.position + 1, done = false))
    }

    suspend fun updateSet(set: SetEntry) = dao.updateSet(set)

    // Field-level writes, so quick typing + tapping can never overwrite a newer value with an older copy.
    suspend fun setWeight(id: Long, w: Double) = dao.setWeight(id, w)
    suspend fun setReps(id: Long, r: Int) = dao.setReps(id, r)
    suspend fun setWarmup(id: Long, v: Boolean) = dao.setWarmup(id, v)

    /** Checks a set on/off. Checking one off also fills in blank weights on the sets after it. */
    suspend fun setDone(set: SetEntry, done: Boolean, weight: Double, reps: Int) = db.withTransaction {
        dao.setDone(set.id, done, weight, reps)
        if (done && weight > 0) dao.fillBlankWeightsAfter(set.sessionExerciseId, set.position, weight)
    }

    suspend fun runDistance(id: Long, v: Double?) = dao.seDistance(id, v)
    suspend fun runDuration(id: Long, v: Int?) = dao.seDuration(id, v)
    suspend fun runEffort(id: Long, v: Int?) = dao.seEffort(id, v)
    suspend fun runStage(id: Long, v: Int) = dao.seStage(id, v)
    suspend fun runCompleted(id: Long, v: Boolean) = dao.seCompleted(id, v)
    suspend fun sessionExerciseNote(id: Long, v: String) = dao.seNote(id, v)

    suspend fun itemSets(id: Long, v: Int) = dao.riSets(id, v)
    suspend fun itemRepMin(id: Long, v: Int) = dao.riMin(id, v)
    suspend fun itemRepMax(id: Long, v: Int) = dao.riMax(id, v)
    suspend fun itemRest(id: Long, v: Int) = dao.riRest(id, v)
    suspend fun itemNote(id: Long, v: String) = dao.riNote(id, v)

    suspend fun routineName(id: Long, v: String) = dao.routineName(id, v)
    suspend fun routineNotes(id: Long, v: String) = dao.routineNotes(id, v)
    suspend fun routineRotation(id: Long, v: Boolean) = dao.routineRotation(id, v)

    suspend fun deleteSet(id: Long) = dao.deleteSet(id)

    /**
     * Finishes a workout. If this workout's run and the one before it at the current stage were both
     * rated Easy, moves you up a run stage automatically and returns the new stage (else null).
     */
    suspend fun finish(sessionId: Long): Int? {
        val s = dao.getSession(sessionId) ?: return null
        dao.updateSession(s.copy(status = SessionStatus.DONE, finishedAt = System.currentTimeMillis()))
        val stage = prefs.value.runStage
        if (stage >= 4) return null
        val lastTwo = dao.runs().filter { it.runStage == stage }.takeLast(2)
        val ready = lastTwo.size == 2 && lastTwo.all { it.effort == 1 } && lastTwo.any { it.sessionId == sessionId }
        if (!ready) return null
        prefs.update { it.copy(runStage = stage + 1) }
        dao.setPlannedRunStage(stage + 1)
        return stage + 1
    }

    suspend fun reopen(sessionId: Long) {
        val s = dao.getSession(sessionId) ?: return
        dao.updateSession(s.copy(status = SessionStatus.ACTIVE))
    }

    suspend fun renameSession(sessionId: Long, name: String) {
        val s = dao.getSession(sessionId) ?: return
        dao.updateSession(s.copy(name = name))
    }

    suspend fun updateSessionNotes(sessionId: Long, notes: String) {
        val s = dao.getSession(sessionId) ?: return
        dao.updateSession(s.copy(notes = notes))
    }

    suspend fun moveSession(sessionId: Long, epochDay: Long) {
        val s = dao.getSession(sessionId) ?: return
        dao.updateSession(s.copy(epochDay = epochDay))
    }

    /** Copies a workout (exercises and set targets, nothing checked off) to another day as a planned workout. */
    suspend fun duplicateSession(sessionId: Long, epochDay: Long): Long = db.withTransaction {
        val s = dao.getSession(sessionId)!!
        val newId = dao.insertSession(
            s.copy(id = 0, epochDay = epochDay, status = SessionStatus.PLANNED, startedAt = null, finishedAt = null)
        )
        for (se in dao.sessionExercises(sessionId)) {
            val newSe = dao.insertSessionExercise(
                se.copy(id = 0, sessionId = newId, completed = false, distance = null, durationSec = null, effort = null)
            )
            dao.insertSets(dao.setsFor(se.id).map { it.copy(id = 0, sessionExerciseId = newSe, done = false) })
        }
        newId
    }

    suspend fun deleteSession(sessionId: Long) = dao.deleteSession(sessionId)

    /**
     * Starts a workout over. Routine-based workouts are rebuilt fresh from the routine (latest targets);
     * a custom workout keeps its exercises but every set is unchecked. Returns the id to open.
     */
    suspend fun restartSession(sessionId: Long): Long = db.withTransaction {
        val s = dao.getSession(sessionId) ?: return@withTransaction sessionId
        if (s.routineId != null && dao.getRoutine(s.routineId) != null) {
            dao.deleteSession(sessionId)
            startFromRoutine(s.routineId, s.epochDay, s.easyMode)
        } else {
            for (se in dao.sessionExercises(sessionId)) {
                dao.updateSets(dao.setsFor(se.id).map { it.copy(done = false) })
                dao.seCompleted(se.id, false)
            }
            dao.updateSession(s.copy(status = SessionStatus.ACTIVE, startedAt = System.currentTimeMillis(), finishedAt = null))
            sessionId
        }
    }

    // ---------- Routines ----------

    suspend fun createRoutine(name: String = "New routine"): Long =
        dao.insertRoutine(Routine(name = name, position = dao.nextRoutinePosition()))

    suspend fun duplicateRoutine(routineId: Long): Long = db.withTransaction {
        val r = dao.getRoutine(routineId)!!
        val id = dao.insertRoutine(
            r.copy(id = 0, name = "${r.name} (copy)", position = dao.nextRoutinePosition(), inRotation = false)
        )
        dao.insertRoutineItems(dao.routineItems(routineId).map { it.copy(id = 0, routineId = id) })
        id
    }

    /** Saves a finished workout's exercises as a new routine. */
    suspend fun saveSessionAsRoutine(sessionId: Long, name: String): Long = db.withTransaction {
        val id = dao.insertRoutine(Routine(name = name, position = dao.nextRoutinePosition()))
        dao.insertRoutineItems(dao.sessionExercises(sessionId).mapIndexed { i, se ->
            RoutineItem(
                routineId = id, exerciseId = se.exerciseId, position = i,
                sets = dao.setsFor(se.id).count { !it.warmup }.coerceAtLeast(1),
                repMin = se.repMin, repMax = se.repMax, restSec = se.restSec, note = se.note,
            )
        })
        id
    }

    suspend fun updateRoutine(r: Routine) = dao.updateRoutine(r)
    suspend fun deleteRoutine(r: Routine) = dao.deleteRoutine(r)
    suspend fun reorderRoutines(ordered: List<Routine>) =
        dao.updateRoutines(ordered.mapIndexed { i, r -> r.copy(position = i) })

    suspend fun addRoutineItem(routineId: Long, exerciseId: Long) {
        val ex = dao.getExercise(exerciseId) ?: return
        val isRun = ex.type == ExerciseType.RUN
        dao.insertRoutineItem(
            RoutineItem(
                routineId = routineId, exerciseId = exerciseId, position = dao.routineItems(routineId).size,
                sets = if (isRun) 1 else 3, repMin = if (isRun) 0 else 8, repMax = if (isRun) 0 else 12,
                restSec = ex.defaultRestSec,
            )
        )
    }

    suspend fun duplicateRoutineItem(item: RoutineItem) {
        val items = dao.routineItems(item.routineId)
        dao.updateRoutineItems(items.filter { it.position > item.position }.map { it.copy(position = it.position + 1) })
        dao.insertRoutineItem(item.copy(id = 0, position = item.position + 1))
    }

    suspend fun updateRoutineItem(i: RoutineItem) = dao.updateRoutineItem(i)
    suspend fun deleteRoutineItem(i: RoutineItem) = dao.deleteRoutineItem(i)
    suspend fun reorderRoutineItems(ordered: List<RoutineItem>) =
        dao.updateRoutineItems(ordered.mapIndexed { i, it -> it.copy(position = i) })

    // ---------- Exercises ----------

    suspend fun saveExercise(e: Exercise): Long =
        if (e.id == 0L) dao.insertExercise(e) else { dao.updateExercise(e); e.id }

    suspend fun deleteExercise(e: Exercise) = dao.deleteExercise(e)

    // ---------- Body weight & tests ----------

    suspend fun logBodyWeight(weight: Double, epochDay: Long = today()) =
        dao.insertBodyWeight(BodyWeight(epochDay = epochDay, weight = weight))

    suspend fun deleteBodyWeight(b: BodyWeight) = dao.deleteBodyWeight(b)

    suspend fun logTest(t: TestResult) = dao.insertTest(t)
    suspend fun deleteTest(t: TestResult) = dao.deleteTest(t)

    // ---------- Backup ----------

    suspend fun exportJson(): String = json.encodeToString(
        Backup.serializer(),
        Backup(
            exercises = dao.allExercises(), routines = dao.allRoutines(), routineItems = dao.allRoutineItems(),
            sessions = dao.allSessions(), sessionExercises = dao.allSessionExercises(), sets = dao.allSets(),
            bodyWeights = dao.allBodyWeights(), tests = dao.allTests(),
        )
    )

    suspend fun importJson(text: String) {
        val b = json.decodeFromString(Backup.serializer(), text)
        db.withTransaction {
            dao.clearSets(); dao.clearSessionExercises(); dao.clearSessions(); dao.clearRoutineItems()
            dao.clearRoutines(); dao.clearExercises(); dao.clearBodyWeights(); dao.clearTests()
            dao.restoreExercises(b.exercises); dao.restoreRoutines(b.routines)
            dao.restoreRoutineItems(b.routineItems); dao.restoreSessions(b.sessions)
            dao.restoreSessionExercises(b.sessionExercises); dao.restoreSets(b.sets)
            dao.restoreBodyWeights(b.bodyWeights); dao.restoreTests(b.tests)
        }
    }

    companion object {
        fun today(): Long = LocalDate.now().toEpochDay()
    }
}
