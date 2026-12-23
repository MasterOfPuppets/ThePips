package com.masterofpuppets.thepips.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.masterofpuppets.thepips.feature.dashboard.DashboardScreen
import com.masterofpuppets.thepips.feature.dashboard.ScheduleEditorScreen
import com.masterofpuppets.thepips.feature.editor.EditorScreen
import com.masterofpuppets.thepips.feature.info.InfoScreen
import com.masterofpuppets.thepips.feature.library.LibraryScreen

@Composable
fun AppNavigation(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Dashboard.route,
        modifier = modifier
    ) {
        composable(route = Screen.Dashboard.route) {
            DashboardScreen(
                onNavigateToInfo = {
                    navController.navigate(Screen.Info.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onOpenScheduleEditor = { scheduleId ->
                    navController.navigate(EditorRoutes.scheduleEditor(scheduleId)) {
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(route = Screen.Library.route) {
            LibraryScreen(
                onOpenPipEditor = { pipId ->
                    navController.navigate(EditorRoutes.pipEditor(pipId)) {
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(route = Screen.Info.route) {
            InfoScreen()
        }
        composable(
            route = EditorRoutes.SCHEDULE_EDITOR_PATTERN,
            arguments = listOf(
                navArgument(EditorRoutes.ARG_SCHEDULE_ID) {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) {
            ScheduleEditorScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(
            route = EditorRoutes.PIP_EDITOR_PATTERN,
            arguments = listOf(
                navArgument(EditorRoutes.ARG_PIP_ID) {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) {
            EditorScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}