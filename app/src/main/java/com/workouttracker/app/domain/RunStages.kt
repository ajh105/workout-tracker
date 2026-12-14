package com.workouttracker.app.domain

data class Phase(val label: String, val seconds: Int, val hard: Boolean)

data class RunStage(val number: Int, val title: String, val description: String)

object RunStages {
    val stages = listOf(
        RunStage(1, "Rebuilding tolerance", "Walk 5 min · 6 × (jog 1, walk 2) · walk 5"),
        RunStage(2, "Longer intervals", "Walk 5 min · 5 × (jog 3, walk 1) · walk 5"),
        RunStage(3, "Continuous", "Walk 5 · easy continuous run · walk 5"),
        RunStage(4, "Test prep", "Walk 5 · 6 × (1 min at test pace, 2 min easy) · walk 5"),
    )

    fun stage(n: Int) = stages.firstOrNull { it.number == n } ?: stages.first()

    fun phases(stage: Int, stage3Minutes: Int): List<Phase> {
        val walk5 = Phase("Warm-up walk", 300, false)
        val cool = Phase("Cool-down walk", 300, false)
        fun reps(n: Int, a: Phase, b: Phase) = (1..n).flatMap { i ->
            listOf(a.copy(label = "${a.label} $i/$n"), b.copy(label = "${b.label} $i/$n"))
        }
        return when (stage) {
            1 -> listOf(walk5) + reps(6, Phase("Jog", 60, true), Phase("Walk", 120, false)) + cool
            2 -> listOf(walk5) + reps(5, Phase("Jog", 180, true), Phase("Walk", 60, false)) + cool
            3 -> listOf(walk5, Phase("Easy run", stage3Minutes * 60, true), cool)
            else -> listOf(walk5) + reps(6, Phase("Test pace", 60, true), Phase("Easy", 120, false)) + cool
        }
    }
}
