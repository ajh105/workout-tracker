package com.workouttracker.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // Exercises
    @Query("SELECT * FROM exercises ORDER BY name COLLATE NOCASE")
    fun observeExercises(): Flow<List<Exercise>>

    @Query("SELECT * FROM exercises WHERE id = :id")
    fun observeExercise(id: Long): Flow<Exercise?>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getExercise(id: Long): Exercise?

    @Query("SELECT * FROM exercises")
    suspend fun allExercises(): List<Exercise>

    @Insert
    suspend fun insertExercise(e: Exercise): Long

    @Update
    suspend fun updateExercise(e: Exercise)

    @Delete
    suspend fun deleteExercise(e: Exercise)

    // Routines
    @Query("SELECT * FROM routines ORDER BY position, id")
    fun observeRoutines(): Flow<List<Routine>>

    @Query("SELECT * FROM routines ORDER BY position, id")
    suspend fun allRoutines(): List<Routine>

    @Query("SELECT * FROM routines WHERE id = :id")
    fun observeRoutine(id: Long): Flow<Routine?>

    @Query("SELECT * FROM routines WHERE id = :id")
    suspend fun getRoutine(id: Long): Routine?

    @Insert
    suspend fun insertRoutine(r: Routine): Long

    @Update
    suspend fun updateRoutine(r: Routine)

    @Update
    suspend fun updateRoutines(r: List<Routine>)

    @Delete
    suspend fun deleteRoutine(r: Routine)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM routines")
    suspend fun nextRoutinePosition(): Int

    // Routine items
    @Transaction
    @Query("SELECT * FROM routine_items WHERE routineId = :routineId ORDER BY position, id")
    fun observeRoutineItems(routineId: Long): Flow<List<RoutineItemFull>>

    @Transaction
    @Query("SELECT * FROM routine_items ORDER BY position, id")
    fun observeAllRoutineItems(): Flow<List<RoutineItemFull>>

    @Query("SELECT * FROM routine_items WHERE routineId = :routineId ORDER BY position, id")
    suspend fun routineItems(routineId: Long): List<RoutineItem>

    @Query("SELECT * FROM routine_items")
    suspend fun allRoutineItems(): List<RoutineItem>

    @Insert
    suspend fun insertRoutineItem(i: RoutineItem): Long

    @Insert
    suspend fun insertRoutineItems(i: List<RoutineItem>)

    @Update
    suspend fun updateRoutineItem(i: RoutineItem)

    @Update
    suspend fun updateRoutineItems(i: List<RoutineItem>)

    @Delete
    suspend fun deleteRoutineItem(i: RoutineItem)

    // Sessions
    @Query("SELECT * FROM sessions ORDER BY epochDay DESC, id DESC")
    fun observeSessions(): Flow<List<WorkoutSession>>

    @Query("SELECT * FROM sessions")
    suspend fun allSessions(): List<WorkoutSession>

    @Query("SELECT * FROM sessions WHERE id = :id")
    fun observeSession(id: Long): Flow<WorkoutSession?>

    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun getSession(id: Long): WorkoutSession?

    @Insert
    suspend fun insertSession(s: WorkoutSession): Long

    @Update
    suspend fun updateSession(s: WorkoutSession)

    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    // Session exercises
    @Transaction
    @Query("SELECT * FROM session_exercises WHERE sessionId = :sessionId ORDER BY position, id")
    fun observeSessionExercises(sessionId: Long): Flow<List<SessionExerciseFull>>

    @Query("SELECT * FROM session_exercises WHERE sessionId = :sessionId ORDER BY position, id")
    suspend fun sessionExercises(sessionId: Long): List<SessionExercise>

    @Query("SELECT * FROM session_exercises")
    suspend fun allSessionExercises(): List<SessionExercise>

    @Query("SELECT * FROM session_exercises WHERE id = :id")
    suspend fun getSessionExercise(id: Long): SessionExercise?

    @Insert
    suspend fun insertSessionExercise(se: SessionExercise): Long

    @Update
    suspend fun updateSessionExercise(se: SessionExercise)

    @Update
    suspend fun updateSessionExercises(se: List<SessionExercise>)

    @Query("DELETE FROM session_exercises WHERE id = :id")
    suspend fun deleteSessionExercise(id: Long)

    // Sets
    @Query("SELECT * FROM sets WHERE sessionExerciseId = :seId ORDER BY position, id")
    suspend fun setsFor(seId: Long): List<SetEntry>

    @Query("SELECT * FROM sets")
    suspend fun allSets(): List<SetEntry>

    @Insert
    suspend fun insertSet(s: SetEntry): Long

    @Insert
    suspend fun insertSets(s: List<SetEntry>)

    @Update
    suspend fun updateSet(s: SetEntry)

    @Update
    suspend fun updateSets(s: List<SetEntry>)

    @Query("UPDATE sets SET weight = :w WHERE id = :id") suspend fun setWeight(id: Long, w: Double)
    @Query("UPDATE sets SET reps = :r WHERE id = :id") suspend fun setReps(id: Long, r: Int)
    @Query("UPDATE sets SET warmup = :v WHERE id = :id") suspend fun setWarmup(id: Long, v: Boolean)
    @Query("UPDATE sets SET done = :done, weight = :w, reps = :r WHERE id = :id")
    suspend fun setDone(id: Long, done: Boolean, w: Double, r: Int)
    @Query("UPDATE sets SET weight = :w WHERE sessionExerciseId = :seId AND position > :afterPos AND done = 0 AND weight = 0")
    suspend fun fillBlankWeightsAfter(seId: Long, afterPos: Int, w: Double)

    @Query("UPDATE session_exercises SET distance = :v WHERE id = :id") suspend fun seDistance(id: Long, v: Double?)
    @Query("UPDATE session_exercises SET durationSec = :v WHERE id = :id") suspend fun seDuration(id: Long, v: Int?)
    @Query("UPDATE session_exercises SET effort = :v WHERE id = :id") suspend fun seEffort(id: Long, v: Int?)
    @Query("UPDATE session_exercises SET runStage = :v WHERE id = :id") suspend fun seStage(id: Long, v: Int)
    @Query("UPDATE session_exercises SET completed = :v WHERE id = :id") suspend fun seCompleted(id: Long, v: Boolean)
    @Query("UPDATE session_exercises SET note = :v WHERE id = :id") suspend fun seNote(id: Long, v: String)

    @Query("UPDATE routine_items SET sets = :v WHERE id = :id") suspend fun riSets(id: Long, v: Int)
    @Query("UPDATE routine_items SET repMin = :v WHERE id = :id") suspend fun riMin(id: Long, v: Int)
    @Query("UPDATE routine_items SET repMax = :v WHERE id = :id") suspend fun riMax(id: Long, v: Int)
    @Query("UPDATE routine_items SET restSec = :v WHERE id = :id") suspend fun riRest(id: Long, v: Int)
    @Query("UPDATE routine_items SET note = :v WHERE id = :id") suspend fun riNote(id: Long, v: String)

    @Query("UPDATE routines SET name = :v WHERE id = :id") suspend fun routineName(id: Long, v: String)
    @Query("UPDATE routines SET notes = :v WHERE id = :id") suspend fun routineNotes(id: Long, v: String)
    @Query("UPDATE routines SET inRotation = :v WHERE id = :id") suspend fun routineRotation(id: Long, v: Boolean)

    @Query("DELETE FROM sets WHERE id = :id")
    suspend fun deleteSet(id: Long)

    // History
    @Query(
        """
        SELECT s.id AS sessionId, s.epochDay AS epochDay, st.weight AS weight, st.reps AS reps,
               st.warmup AS warmup, st.position AS position
        FROM sets st
        JOIN session_exercises se ON st.sessionExerciseId = se.id
        JOIN sessions s ON se.sessionId = s.id
        WHERE se.exerciseId = :exerciseId AND st.done = 1 AND s.status = 'DONE'
        ORDER BY s.epochDay, s.id, se.position, st.position
        """
    )
    fun observeSetHistory(exerciseId: Long): Flow<List<SetHistoryRow>>

    @Query(
        """
        SELECT s.id AS sessionId, s.epochDay AS epochDay, st.weight AS weight, st.reps AS reps,
               st.warmup AS warmup, st.position AS position
        FROM sets st
        JOIN session_exercises se ON st.sessionExerciseId = se.id
        JOIN sessions s ON se.sessionId = s.id
        WHERE se.exerciseId = :exerciseId AND st.done = 1 AND s.status = 'DONE'
        ORDER BY s.epochDay, s.id, se.position, st.position
        """
    )
    suspend fun setHistory(exerciseId: Long): List<SetHistoryRow>

    @Query(
        """
        SELECT s.id AS sessionId, s.epochDay AS epochDay, se.distance AS distance,
               se.durationSec AS durationSec, se.runStage AS runStage, se.effort AS effort
        FROM session_exercises se
        JOIN sessions s ON se.sessionId = s.id
        JOIN exercises e ON se.exerciseId = e.id
        WHERE e.type = 'RUN' AND se.completed = 1 AND s.status = 'DONE'
        ORDER BY s.epochDay, s.id
        """
    )
    fun observeRuns(): Flow<List<RunRow>>

    @Query(
        """
        SELECT s.id AS sessionId, s.epochDay AS epochDay, se.distance AS distance,
               se.durationSec AS durationSec, se.runStage AS runStage, se.effort AS effort
        FROM session_exercises se
        JOIN sessions s ON se.sessionId = s.id
        JOIN exercises e ON se.exerciseId = e.id
        WHERE e.type = 'RUN' AND se.completed = 1 AND s.status = 'DONE'
        ORDER BY s.epochDay, s.id
        """
    )
    suspend fun runs(): List<RunRow>

    @Query(
        """
        UPDATE session_exercises SET runStage = :stage
        WHERE completed = 0 AND runStage IS NOT NULL
          AND sessionId IN (SELECT id FROM sessions WHERE status = 'PLANNED')
        """
    )
    suspend fun setPlannedRunStage(stage: Int)

    // Body weight
    @Query("SELECT * FROM body_weights ORDER BY epochDay, id")
    fun observeBodyWeights(): Flow<List<BodyWeight>>

    @Query("SELECT * FROM body_weights")
    suspend fun allBodyWeights(): List<BodyWeight>

    @Insert
    suspend fun insertBodyWeight(b: BodyWeight): Long

    @Delete
    suspend fun deleteBodyWeight(b: BodyWeight)

    // Tests
    @Query("SELECT * FROM test_results ORDER BY epochDay, id")
    fun observeTests(): Flow<List<TestResult>>

    @Query("SELECT * FROM test_results")
    suspend fun allTests(): List<TestResult>

    @Insert
    suspend fun insertTest(t: TestResult): Long

    @Delete
    suspend fun deleteTest(t: TestResult)

    // Restore
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun restoreExercises(x: List<Exercise>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun restoreRoutines(x: List<Routine>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun restoreRoutineItems(x: List<RoutineItem>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun restoreSessions(x: List<WorkoutSession>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun restoreSessionExercises(x: List<SessionExercise>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun restoreSets(x: List<SetEntry>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun restoreBodyWeights(x: List<BodyWeight>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun restoreTests(x: List<TestResult>)

    @Query("DELETE FROM sets") suspend fun clearSets()
    @Query("DELETE FROM session_exercises") suspend fun clearSessionExercises()
    @Query("DELETE FROM sessions") suspend fun clearSessions()
    @Query("DELETE FROM routine_items") suspend fun clearRoutineItems()
    @Query("DELETE FROM routines") suspend fun clearRoutines()
    @Query("DELETE FROM exercises") suspend fun clearExercises()
    @Query("DELETE FROM body_weights") suspend fun clearBodyWeights()
    @Query("DELETE FROM test_results") suspend fun clearTests()
}
