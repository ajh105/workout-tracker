package com.workouttracker.app.ui

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.workouttracker.app.data.Repository
import com.workouttracker.app.timer.TimerBus
import com.workouttracker.app.ui.calendar.CalendarScreen
import com.workouttracker.app.ui.components.TimerPanel
import com.workouttracker.app.ui.exercises.ExerciseDetailScreen
import com.workouttracker.app.ui.exercises.ExercisesScreen
import com.workouttracker.app.ui.home.HomeScreen
import com.workouttracker.app.ui.progress.ProgressScreen
import com.workouttracker.app.ui.routines.RoutineEditScreen
import com.workouttracker.app.ui.routines.RoutinesScreen
import com.workouttracker.app.ui.settings.SettingsScreen
import com.workouttracker.app.ui.workout.WorkoutScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AppCtx(val repo: Repository, val scope: CoroutineScope, val nav: NavHostController, val context: Context) {
    fun launch(block: suspend CoroutineScope.() -> Unit) = scope.launch(Dispatchers.Main.immediate, block = block)
    fun openWorkout(id: Long) = nav.navigate("workout/$id") { launchSingleTop = true }
    fun openRoutine(id: Long) = nav.navigate("routine/$id") { launchSingleTop = true }
    fun openExercise(id: Long) = nav.navigate("exercise/$id") { launchSingleTop = true }
    fun back() = nav.popBackStack()
}

val LocalApp = staticCompositionLocalOf<AppCtx> { error("AppCtx not provided") }

private data class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val tabs = listOf(
    Tab("home", "Today", Icons.Outlined.Home, Icons.Filled.Home),
    Tab("calendar", "Calendar", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    Tab("routines", "Routines", Icons.Outlined.ListAlt, Icons.Filled.ListAlt),
    Tab("exercises", "Exercises", Icons.Outlined.FitnessCenter, Icons.Filled.FitnessCenter),
    Tab("progress", "Progress", Icons.Outlined.ShowChart, Icons.Filled.ShowChart),
)

@Composable
fun AppRoot(repo: Repository) {
    val nav = rememberNavController()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val ctx = remember(nav) { AppCtx(repo, scope, nav, context.applicationContext) }
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val isTab = tabs.any { it.route == route }
    val timer by TimerBus.state.collectAsStateWithLifecycle()

    CompositionLocalProvider(LocalApp provides ctx) {
        Scaffold(
            contentWindowInsets = WindowInsets(0),
            bottomBar = {
                Column {
                    AnimatedVisibility(
                        visible = timer != null,
                        enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut(),
                    ) {
                        timer?.let {
                            TimerPanel(it, Modifier.then(if (isTab) Modifier else Modifier.navigationBarsPadding()))
                        }
                    }
                    if (isTab) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                            tabs.forEach { tab ->
                                val selected = route == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        nav.navigate(tab.route) {
                                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(if (selected) tab.selectedIcon else tab.icon, tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                )
                            }
                        }
                    }
                }
            },
        ) { inner ->
            val bottom = PaddingValues(bottom = inner.calculateBottomPadding())
            NavHost(
                navController = nav,
                startDestination = "home",
                modifier = Modifier.fillMaxSize().padding(bottom).consumeWindowInsets(bottom),
            ) {
                composable("home") { HomeScreen() }
                composable("calendar") { CalendarScreen() }
                composable("routines") { RoutinesScreen() }
                composable("exercises") { ExercisesScreen() }
                composable("progress") { ProgressScreen() }
                composable("settings") { SettingsScreen() }
                composable("routine/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                    RoutineEditScreen(it.arguments!!.getLong("id"))
                }
                composable("workout/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                    WorkoutScreen(it.arguments!!.getLong("id"))
                }
                composable("exercise/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                    ExerciseDetailScreen(it.arguments!!.getLong("id"))
                }
            }
        }
    }
}
