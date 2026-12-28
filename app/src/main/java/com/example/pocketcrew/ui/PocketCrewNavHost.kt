package com.example.pocketcrew.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.pocketcrew.home.HomeScreen
import com.example.pocketcrew.home.HomeViewModel

@Composable
fun PocketCrewNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Screen.HOME.name) {
        composable(Screen.HOME.name) {
            val viewModel = hiltViewModel<HomeViewModel>()
            val state by viewModel.state.collectAsStateWithLifecycle()
            LifecycleResumeEffect(Unit) {
                viewModel.refresh()
                onPauseOrDispose {}
            }
            HomeScreen(
                state = state,
                onDownloadNano = viewModel::downloadNano,
                onOpen = { navController.navigate(it.name) { launchSingleTop = true } },
            )
        }
        Screen.entries.filter { it != Screen.HOME }.forEach { screen ->
            composable(screen.name) {
                PlaceholderScreen(screen, onBack = { navController.popBackStack() })
            }
        }
    }
}
