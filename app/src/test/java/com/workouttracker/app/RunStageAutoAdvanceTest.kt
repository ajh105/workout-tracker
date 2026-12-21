package com.workouttracker.app

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.workouttracker.app.data.AppDatabase
import com.workouttracker.app.data.ExerciseType
import com.workouttracker.app.data.Prefs
import com.workouttracker.app.data.Repository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RunStageAutoAdvanceTest {
    @Test
    fun twoEasyRunsMoveYouUpAStage() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
        val repo = Repository(db, Prefs(ctx))
        com.workouttracker.app.data.Seed.run(db.dao())
        repo.prefs.update { it.copy(runStage = 1) }
        val run = db.dao().allExercises().firstOrNull { it.type == ExerciseType.RUN }
            ?: error("seeded Run exercise missing")

        suspend fun runWorkout(effort: Int): Int? {
            val id = repo.startEmpty()
            repo.addExerciseToSession(id, run.id)
            val se = db.dao().sessionExercises(id).single()
            assertEquals(repo.prefs.value.runStage, se.runStage)
            repo.runEffort(se.id, effort)
            repo.runCompleted(se.id, true)
            return repo.finish(id)
        }

        assertNull(runWorkout(1))          // one easy run: not yet
        val planned = repo.startEmpty(Repository.today() + 2)
        repo.addExerciseToSession(planned, run.id)
        db.dao().getSession(planned)!!.let { db.dao().updateSession(it.copy(status = com.workouttracker.app.data.SessionStatus.PLANNED)) }
        assertEquals(2, runWorkout(1))     // second easy run: up to Stage 2
        assertEquals(2, repo.prefs.value.runStage)
        assertEquals(2, db.dao().sessionExercises(planned).single().runStage) // planned run updated too
        assertNull(runWorkout(2))          // a moderate run doesn't advance
        db.close()
    }
}
