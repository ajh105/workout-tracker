package com.workouttracker.app

import com.workouttracker.app.data.ExerciseType
import com.workouttracker.app.data.SetHistoryRow
import com.workouttracker.app.domain.PastSession
import com.workouttracker.app.domain.Progression
import com.workouttracker.app.domain.RunStages
import com.workouttracker.app.domain.parseDuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionTest {
    private fun session(vararg sets: Pair<Double, Int>) =
        PastSession(1, 0, sets.mapIndexed { i, (w, r) -> SetHistoryRow(1, 0, w, r, false, i) })

    @Test fun addsWeightWhenTopOfRangeHitOnEverySet() {
        val s = Progression.suggest(ExerciseType.WEIGHT, session(135.0 to 8, 135.0 to 8, 135.0 to 8), 5, 8, 5.0, "lb")!!
        assertTrue(s.increase)
        assertEquals(140.0, s.weight, 0.0)
        assertEquals(5, s.reps)
    }

    @Test fun staysAndAddsRepWhenRangeNotFinished() {
        val s = Progression.suggest(ExerciseType.WEIGHT, session(135.0 to 8, 135.0 to 7, 135.0 to 6), 5, 8, 5.0, "lb")!!
        assertFalse(s.increase)
        assertEquals(135.0, s.weight, 0.0)
        assertEquals(8, s.reps)
    }

    @Test fun assistedDropsAssistance() {
        val s = Progression.suggest(ExerciseType.ASSISTED, session(40.0 to 10, 40.0 to 10, 40.0 to 10), 6, 10, 5.0, "lb")!!
        assertEquals(35.0, s.weight, 0.0)
    }

    @Test fun riegelEstimateFromBaseline() {
        // 1.03 mi in 9:19 -> roughly 13:5x for 1.5 mi
        val sec = Progression.predictSec(1.03, 559, 1.5)
        assertTrue(sec in 820..845)
    }

    @Test fun stagePhaseTotals() {
        assertEquals(28 * 60, RunStages.phases(1, 20).sumOf { it.seconds })
        assertEquals(30 * 60, RunStages.phases(2, 20).sumOf { it.seconds })
        assertEquals(30 * 60, RunStages.phases(3, 20).sumOf { it.seconds })
    }

    @Test fun parsesDurations() {
        assertEquals(839, parseDuration("13:59"))
        assertEquals(600, parseDuration("10"))
        assertEquals(3723, parseDuration("1:02:03"))
    }
}
