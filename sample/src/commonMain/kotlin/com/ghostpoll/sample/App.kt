package com.ghostpoll.sample

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

/**
 * Root composable.
 *
 * GhostPollHost is NOT placed here. It lives inside HomeScreen so polls only appear
 * when the user is on the home screen — not during login or other screens.
 */
@Composable
fun App() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "welcome") {
        composable("welcome") {
            WelcomeScreen(
                onEnter = { navController.navigate("home") }
            )
        }
        composable("home") {
            HomeScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
