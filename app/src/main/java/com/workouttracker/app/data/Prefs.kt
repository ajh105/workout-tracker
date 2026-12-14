package com.workouttracker.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

data class Settings(
    val unit: String = "lb",
    val weeklyTarget: Int = 3,
    val returnGapDays: Int = 7,
    val testEpochDay: Long = LocalDate.of(2027, 1, 16).toEpochDay(),
    val testName: String = "PD physical assessment",
    val targetPushups: Int = 19,
    val targetSitups: Int = 28,
    val targetRunDistance: Double = 1.5,
    val targetRunSec: Int = 13 * 60 + 59,
    val runStage: Int = 1,
    val stage3Minutes: Int = 20,
    val seeded: Boolean = false,
)

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<Settings> = _state.asStateFlow()
    val value: Settings get() = _state.value

    private fun load(): Settings {
        val d = Settings()
        return Settings(
            unit = sp.getString("unit", d.unit) ?: d.unit,
            weeklyTarget = sp.getInt("weeklyTarget", d.weeklyTarget),
            returnGapDays = sp.getInt("returnGapDays", d.returnGapDays),
            testEpochDay = sp.getLong("testEpochDay", d.testEpochDay),
            testName = sp.getString("testName", d.testName) ?: d.testName,
            targetPushups = sp.getInt("targetPushups", d.targetPushups),
            targetSitups = sp.getInt("targetSitups", d.targetSitups),
            targetRunDistance = sp.getFloat("targetRunDistance", d.targetRunDistance.toFloat()).toDouble(),
            targetRunSec = sp.getInt("targetRunSec", d.targetRunSec),
            runStage = sp.getInt("runStage", d.runStage),
            stage3Minutes = sp.getInt("stage3Minutes", d.stage3Minutes),
            seeded = sp.getBoolean("seeded", d.seeded),
        )
    }

    fun update(transform: (Settings) -> Settings) {
        val s = transform(_state.value)
        sp.edit()
            .putString("unit", s.unit)
            .putInt("weeklyTarget", s.weeklyTarget)
            .putInt("returnGapDays", s.returnGapDays)
            .putLong("testEpochDay", s.testEpochDay)
            .putString("testName", s.testName)
            .putInt("targetPushups", s.targetPushups)
            .putInt("targetSitups", s.targetSitups)
            .putFloat("targetRunDistance", s.targetRunDistance.toFloat())
            .putInt("targetRunSec", s.targetRunSec)
            .putInt("runStage", s.runStage)
            .putInt("stage3Minutes", s.stage3Minutes)
            .putBoolean("seeded", s.seeded)
            .apply()
        _state.value = s
    }
}
