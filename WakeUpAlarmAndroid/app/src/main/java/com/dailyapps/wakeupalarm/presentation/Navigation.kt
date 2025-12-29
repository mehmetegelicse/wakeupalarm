package com.dailyapps.wakeupalarm.presentation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

sealed class Screen(val route: String) {
    object AlarmList : Screen("alarm_list")
    object WakeUpSummary : Screen("wake_up_summary")
    object AlarmEdit : Screen("alarm_edit/{alarmId}") {
        fun createRoute(alarmId: Long) = "alarm_edit/$alarmId"
    }
}

@Composable
fun PureWakeNavigation(startDestination: String = Screen.AlarmList.route) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.AlarmList.route) {
            AlarmListScreen(
                onNavigateToEdit = { alarmId ->
                    navController.navigate(Screen.AlarmEdit.createRoute(alarmId))
                }
            )
        }

        composable(Screen.WakeUpSummary.route) {
            WakeUpSummaryScreen(
                onDismiss = {
                    navController.navigate(Screen.AlarmList.route) {
                        popUpTo(Screen.WakeUpSummary.route) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.AlarmEdit.route,
            arguments = listOf(
                navArgument("alarmId") {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) { backStackEntry ->
            val alarmId = backStackEntry.arguments?.getLong("alarmId") ?: -1L
            AlarmEditScreen(
                alarmId = alarmId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
