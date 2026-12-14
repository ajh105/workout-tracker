package com.workouttracker.app.data

import java.time.LocalDate

/** Preloads the user's current A/B/C plan, the 5-day split templates, and the Dec 10 baseline. */
object Seed {
    private data class Ex(val name: String, val type: ExerciseType, val rest: Int, val step: Double)

    private val exercises = listOf(
        Ex("Barbell bench press", ExerciseType.WEIGHT, 150, 5.0),
        Ex("Pull-ups", ExerciseType.ASSISTED, 120, 5.0),
        Ex("Incline dumbbell press", ExerciseType.WEIGHT, 120, 5.0),
        Ex("Chest-supported row", ExerciseType.WEIGHT, 120, 5.0),
        Ex("Cable lateral raise", ExerciseType.WEIGHT, 60, 2.5),
        Ex("Push-ups", ExerciseType.BODYWEIGHT, 90, 0.0),
        Ex("Sit-ups", ExerciseType.BODYWEIGHT, 60, 0.0),
        Ex("Back squat", ExerciseType.WEIGHT, 180, 5.0),
        Ex("Romanian deadlift", ExerciseType.WEIGHT, 150, 5.0),
        Ex("Leg press", ExerciseType.WEIGHT, 120, 10.0),
        Ex("Seated leg curl", ExerciseType.WEIGHT, 90, 5.0),
        Ex("Standing calf raise", ExerciseType.WEIGHT, 60, 5.0),
        Ex("Tibialis raise", ExerciseType.WEIGHT, 60, 2.5),
        Ex("Incline barbell bench press", ExerciseType.WEIGHT, 150, 5.0),
        Ex("Neutral-grip lat pulldown", ExerciseType.WEIGHT, 120, 5.0),
        Ex("Seated cable row", ExerciseType.WEIGHT, 120, 5.0),
        Ex("Cable curl", ExerciseType.WEIGHT, 60, 2.5),
        Ex("Triceps pushdown", ExerciseType.WEIGHT, 60, 2.5),
        Ex("Run", ExerciseType.RUN, 0, 0.0),
    )

    /** name, sets, repMin, repMax, rest, note */
    private data class It(val ex: String, val sets: Int, val min: Int, val max: Int, val rest: Int, val note: String = "")

    private val run = { note: String -> It("Run", 1, 0, 0, 0, note) }

    private val plan = listOf(
        Triple("A · Push + Pull", true, listOf(
            It("Barbell bench press", 3, 5, 8, 150),
            It("Pull-ups", 3, 6, 10, 120, "Log assistance weight. 0 = bodyweight."),
            It("Incline dumbbell press", 2, 8, 12, 120),
            It("Chest-supported row", 2, 8, 12, 120),
            It("Cable lateral raise", 2, 12, 20, 60),
            It("Push-ups", 2, 8, 12, 90),
            It("Sit-ups", 2, 12, 15, 60),
            run("Easy aerobic development using your stage progression."),
        )),
        Triple("B · Lower body", true, listOf(
            run("Easy aerobic run before lifting. Keep it light."),
            It("Back squat", 2, 5, 8, 180),
            It("Romanian deadlift", 2, 6, 10, 150),
            It("Leg press", 2, 8, 12, 120),
            It("Seated leg curl", 2, 10, 15, 90),
            It("Standing calf raise", 2, 10, 15, 60),
            It("Tibialis raise", 2, 15, 20, 60),
        )),
        Triple("C · Upper body", true, listOf(
            It("Incline barbell bench press", 3, 6, 10, 150),
            It("Neutral-grip lat pulldown", 3, 6, 10, 120),
            It("Seated cable row", 2, 8, 12, 120),
            It("Cable lateral raise", 2, 12, 20, 60),
            It("Cable curl", 2, 8, 12, 60),
            It("Triceps pushdown", 2, 10, 15, 60),
            It("Push-ups", 2, 8, 12, 90),
            It("Sit-ups", 2, 12, 15, 60),
            run("Your longer easy aerobic session."),
        )),
        Triple("5-day · Push", false, listOf(
            It("Barbell bench press", 3, 5, 8, 150),
            It("Incline dumbbell press", 3, 8, 12, 120),
            It("Cable lateral raise", 3, 12, 20, 60),
            It("Triceps pushdown", 3, 10, 15, 60),
            It("Push-ups", 2, 10, 15, 90),
        )),
        Triple("5-day · Legs", false, listOf(
            It("Back squat", 3, 5, 8, 180),
            It("Romanian deadlift", 3, 6, 10, 150),
            It("Leg press", 3, 8, 12, 120),
            It("Seated leg curl", 3, 10, 15, 90),
            It("Standing calf raise", 3, 10, 15, 60),
        )),
        Triple("5-day · Pull", false, listOf(
            It("Pull-ups", 3, 6, 10, 120),
            It("Chest-supported row", 3, 8, 12, 120),
            It("Neutral-grip lat pulldown", 3, 8, 12, 120),
            It("Cable curl", 3, 8, 12, 60),
            It("Sit-ups", 2, 12, 15, 60),
        )),
        Triple("5-day · Lower", false, listOf(
            It("Romanian deadlift", 3, 6, 10, 150),
            It("Leg press", 3, 10, 15, 120),
            It("Seated leg curl", 3, 10, 15, 90),
            It("Standing calf raise", 3, 12, 15, 60),
            It("Tibialis raise", 2, 15, 20, 60),
        )),
        Triple("5-day · Upper", false, listOf(
            It("Incline barbell bench press", 3, 6, 10, 150),
            It("Seated cable row", 3, 8, 12, 120),
            It("Cable lateral raise", 3, 12, 20, 60),
            It("Cable curl", 2, 10, 15, 60),
            It("Triceps pushdown", 2, 10, 15, 60),
        )),
    )

    suspend fun run(dao: AppDao) {
        val ids = exercises.associate { e ->
            e.name to dao.insertExercise(
                Exercise(name = e.name, type = e.type, defaultRestSec = e.rest, weightStep = e.step)
            )
        }
        plan.forEachIndexed { idx, (name, rotation, items) ->
            val rid = dao.insertRoutine(
                Routine(
                    name = name,
                    position = idx,
                    inRotation = rotation,
                    notes = if (rotation) "" else "Template for returning to your 5-day split. Edit freely.",
                )
            )
            dao.insertRoutineItems(items.mapIndexed { i, it ->
                RoutineItem(
                    routineId = rid, exerciseId = ids.getValue(it.ex), position = i,
                    sets = it.sets, repMin = it.min, repMax = it.max, restSec = it.rest, note = it.note,
                )
            })
        }
        val baseline = LocalDate.of(2026, 12, 10).toEpochDay()
        dao.insertTest(
            TestResult(
                epochDay = baseline, pushups = 20, situps = 30, runDistance = 1.03, runSec = 9 * 60 + 19,
                notes = "Baseline",
            )
        )
        dao.insertBodyWeight(BodyWeight(epochDay = baseline, weight = 195.0))
    }
}
