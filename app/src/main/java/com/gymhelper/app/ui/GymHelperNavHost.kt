package com.gymhelper.app.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gymhelper.app.ui.history.HistoryScreen
import com.gymhelper.app.ui.history.IntervalHistoryDetailScreen
import com.gymhelper.app.ui.history.WeightHistoryDetailScreen
import com.gymhelper.app.ui.home.HomeScreen
import com.gymhelper.app.ui.interval.IntervalDayEditScreen
import com.gymhelper.app.ui.interval.IntervalProgramDetailScreen
import com.gymhelper.app.ui.interval.IntervalProgramsScreen
import com.gymhelper.app.ui.interval.IntervalSessionScreen
import com.gymhelper.app.ui.settings.SettingsScreen
import com.gymhelper.app.ui.weight.WeightDayEditScreen
import com.gymhelper.app.ui.weight.WeightProgramDetailScreen
import com.gymhelper.app.ui.weight.WeightProgramsScreen
import com.gymhelper.app.ui.weight.WeightSessionScreen

@Composable
fun GymHelperNavHost() {
    val navController = rememberNavController()
    SystemBarAppearanceEffect()

    NavHost(navController = navController, startDestination = NavRoutes.Home) {
        composable(NavRoutes.Home) {
            HomeScreen(
                onIntervalTraining = { navController.navigate(NavRoutes.IntervalPrograms) },
                onWeightTraining = { navController.navigate(NavRoutes.WeightPrograms) },
                onHistory = { navController.navigate(NavRoutes.History) },
                onSettings = { navController.navigate(NavRoutes.Settings) },
                onStartInterval = { navController.navigate(NavRoutes.intervalSession(it)) },
                onStartWeight = { navController.navigate(NavRoutes.weightSession(it)) },
            )
        }
        composable(NavRoutes.Settings) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
        composable(NavRoutes.IntervalPrograms) {
            IntervalProgramsScreen(
                onBack = { navController.popBackStack() },
                onOpenProgram = { navController.navigate(NavRoutes.intervalProgram(it)) },
            )
        }
        composable(
            route = NavRoutes.IntervalProgram,
            arguments = listOf(navArgument("programId") { type = NavType.LongType }),
        ) { entry ->
            val programId = entry.arguments?.getLong("programId") ?: return@composable
            IntervalProgramDetailScreen(
                programId = programId,
                onBack = { navController.popBackStack() },
                onEditDay = { navController.navigate(NavRoutes.intervalDayEdit(it)) },
                onStartSession = { navController.navigate(NavRoutes.intervalSession(it)) },
            )
        }
        composable(
            route = NavRoutes.IntervalDayEdit,
            arguments = listOf(navArgument("dayId") { type = NavType.LongType }),
        ) { entry ->
            val dayId = entry.arguments?.getLong("dayId") ?: return@composable
            IntervalDayEditScreen(
                dayId = dayId,
                onBack = { navController.popBackStack() },
                onStartSession = { navController.navigate(NavRoutes.intervalSession(it)) },
            )
        }
        composable(
            route = NavRoutes.IntervalSession,
            arguments = listOf(navArgument("dayId") { type = NavType.LongType }),
        ) { entry ->
            val dayId = entry.arguments?.getLong("dayId") ?: return@composable
            IntervalSessionScreen(
                dayId = dayId,
                onBack = { navController.popBackStack() },
                onFinished = { sessionId ->
                    // Replace the session with its summary, so Back returns to the days list.
                    navController.navigate(NavRoutes.intervalHistoryDetail(sessionId)) {
                        popUpTo(NavRoutes.IntervalSession) { inclusive = true }
                    }
                },
            )
        }
        composable(NavRoutes.WeightPrograms) {
            WeightProgramsScreen(
                onBack = { navController.popBackStack() },
                onOpenProgram = { navController.navigate(NavRoutes.weightProgram(it)) },
            )
        }
        composable(
            route = NavRoutes.WeightProgram,
            arguments = listOf(navArgument("programId") { type = NavType.LongType }),
        ) { entry ->
            val programId = entry.arguments?.getLong("programId") ?: return@composable
            WeightProgramDetailScreen(
                programId = programId,
                onBack = { navController.popBackStack() },
                onEditDay = { navController.navigate(NavRoutes.weightDayEdit(it)) },
                onStartSession = { navController.navigate(NavRoutes.weightSession(it)) },
            )
        }
        composable(
            route = NavRoutes.WeightDayEdit,
            arguments = listOf(navArgument("dayId") { type = NavType.LongType }),
        ) { entry ->
            val dayId = entry.arguments?.getLong("dayId") ?: return@composable
            WeightDayEditScreen(
                dayId = dayId,
                onBack = { navController.popBackStack() },
                onStartSession = { navController.navigate(NavRoutes.weightSession(it)) },
            )
        }
        composable(
            route = NavRoutes.WeightSession,
            arguments = listOf(navArgument("dayId") { type = NavType.LongType }),
        ) { entry ->
            val dayId = entry.arguments?.getLong("dayId") ?: return@composable
            WeightSessionScreen(
                dayId = dayId,
                onBack = { navController.popBackStack() },
                onFinished = { sessionId ->
                    navController.navigate(NavRoutes.weightHistoryDetail(sessionId)) {
                        popUpTo(NavRoutes.WeightSession) { inclusive = true }
                    }
                },
            )
        }
        composable(NavRoutes.History) {
            HistoryScreen(
                onBack = { navController.popBackStack() },
                onOpenWeight = { navController.navigate(NavRoutes.weightHistoryDetail(it)) },
                onOpenInterval = { navController.navigate(NavRoutes.intervalHistoryDetail(it)) },
            )
        }
        composable(
            route = NavRoutes.WeightHistoryDetail,
            arguments = listOf(navArgument("sessionId") { type = NavType.LongType }),
        ) { entry ->
            val sessionId = entry.arguments?.getLong("sessionId") ?: return@composable
            WeightHistoryDetailScreen(sessionId = sessionId, onBack = { navController.popBackStack() })
        }
        composable(
            route = NavRoutes.IntervalHistoryDetail,
            arguments = listOf(navArgument("sessionId") { type = NavType.LongType }),
        ) { entry ->
            val sessionId = entry.arguments?.getLong("sessionId") ?: return@composable
            IntervalHistoryDetailScreen(sessionId = sessionId, onBack = { navController.popBackStack() })
        }
    }
}

/** Status and navigation bar icons follow the app's theme: light icons on dark screens. */
@Composable
private fun SystemBarAppearanceEffect() {
    val view = LocalView.current
    if (view.isInEditMode) return
    val dark = isSystemInDarkTheme()
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
}
