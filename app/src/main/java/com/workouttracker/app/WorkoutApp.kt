package com.workouttracker.app

import android.app.Application
import com.workouttracker.app.data.AppDatabase
import com.workouttracker.app.data.Prefs
import com.workouttracker.app.data.Repository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WorkoutApp : Application() {
    lateinit var repo: Repository
        private set
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        repo = Repository(AppDatabase.build(this), Prefs(this))
        appScope.launch { repo.seedIfNeeded() }
    }
}
