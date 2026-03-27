package com.sobuu.ghostpoll

import Screen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.sobuu.ghostpoll.features.archive.ArchiveScreen
import com.sobuu.ghostpoll.features.archive.ArchiveViewModel
import com.sobuu.ghostpoll.features.createpoll.CreatePollScreen
import com.sobuu.ghostpoll.features.createpoll.CreatePollViewModel
import com.sobuu.ghostpoll.features.home.HomeScreen
import com.sobuu.ghostpoll.features.home.HomeViewModel
import com.sobuu.ghostpoll.features.login.LoginScreen
import com.sobuu.ghostpoll.features.login.LoginViewModel
import com.sobuu.ghostpoll.features.settings.SettingsScreen
import com.sobuu.ghostpoll.features.settings.SettingsViewModel
import com.sobuu.ghostpoll.theme.GhostPollTheme
import org.jetbrains.compose.resources.LanguageQualifier
import org.jetbrains.compose.resources.LocalResourceEnvironment
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.rememberResourceEnvironment

@Composable
fun App(
    onNavHostReady: suspend (NavController) -> Unit = {}
) {
    val settingsViewModel = remember { SettingsViewModel() }

    val baseEnv = rememberResourceEnvironment()
    CompositionLocalProvider(
        LocalResourceEnvironment provides ResourceEnvironment(
            language = LanguageQualifier(settingsViewModel.locale),
            region = baseEnv.region,
            theme = baseEnv.theme,
            density = baseEnv.density
        )
    ) {
        GhostPollTheme(locale = settingsViewModel.locale) {
            val navController = rememberNavController()
            val loginViewModel = remember { LoginViewModel() }

            LaunchedEffect(Unit) {
                onNavHostReady(navController)
            }

            LaunchedEffect(loginViewModel.state.loggedIn) {
                if (loginViewModel.state.loggedIn) {
                    navController.navigate(Screen.Home.route) { popUpTo(0) }
                } else {
                    navController.navigate(Screen.Login.route) { popUpTo(0) }
                }
            }

            NavHost(navController = navController, startDestination = Screen.Login.route) {
                composable(Screen.Login.route) {
                    LoginScreen(
                        viewModel = loginViewModel,
                        onSettings = { navController.navigate(Screen.Settings.route) }
                    )
                }
                composable(Screen.Home.route) {
                    val homeViewModel = remember { HomeViewModel() }
                    HomeScreen(
                        viewModel = homeViewModel,
                        onCreatePoll = { navController.navigate(Screen.CreatePoll.route) },
                        onViewResults = {},
                        onLogout = {
                            loginViewModel.logout()
                            navController.navigate(Screen.Login.route) { popUpTo(0) }
                        },
                        onSettings = { navController.navigate(Screen.Settings.route) },
                        onViewArchive = { navController.navigate(Screen.Archive.route) }
                    )
                }
                composable(Screen.CreatePoll.route) {
                    val createPollViewModel = remember { CreatePollViewModel() }
                    CreatePollScreen(
                        viewModel = createPollViewModel,
                        onBack = { navController.popBackStack() },
                        onPollCreated = { navController.popBackStack() }
                    )
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Screen.Archive.route) {
                    val archiveViewModel = remember { ArchiveViewModel() }
                    ArchiveScreen(
                        viewModel = archiveViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
