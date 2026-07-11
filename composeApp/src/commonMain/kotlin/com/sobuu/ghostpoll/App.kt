package com.sobuu.ghostpoll

import Screen
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sobuu.ghostpoll.features.apps.AppsScreen
import com.sobuu.ghostpoll.features.apps.AppsViewModel
import com.sobuu.ghostpoll.features.archive.ArchiveScreen
import com.sobuu.ghostpoll.features.archive.ArchiveViewModel
import com.sobuu.ghostpoll.features.createpoll.CreatePollScreen
import com.sobuu.ghostpoll.features.createpoll.CreatePollViewModel
import com.sobuu.ghostpoll.features.home.HomeScreen
import com.sobuu.ghostpoll.features.home.HomeViewModel
import com.sobuu.ghostpoll.features.login.LoginScreen
import com.sobuu.ghostpoll.features.login.LoginViewModel
import com.sobuu.ghostpoll.features.quarantine.QuarantineScreen
import com.sobuu.ghostpoll.features.quarantine.QuarantineViewModel
import com.sobuu.ghostpoll.features.settings.SettingsScreen
import com.sobuu.ghostpoll.features.settings.SettingsViewModel
import com.sobuu.ghostpoll.features.users.UsersScreen
import com.sobuu.ghostpoll.features.users.UsersViewModel
import com.sobuu.ghostpoll.theme.GhostPollTheme
import com.sobuu.ghostpoll.ui.AppLayout

@Composable
fun App(
    onNavHostReady: suspend (NavController) -> Unit = {}
) {
    val settingsViewModel = remember { SettingsViewModel() }

    GhostPollTheme(locale = settingsViewModel.locale) {
        val navController = rememberNavController()
        val loginViewModel = remember { LoginViewModel() }
        val quarantineViewModel = remember { QuarantineViewModel() }

        LaunchedEffect(Unit) {
            onNavHostReady(navController)
        }

        // Eagerly restore the saved session on first composition so a hard
        // refresh keeps the user logged in when the token is still valid.
        LaunchedEffect(Unit) {
            loginViewModel.restoreSession()
        }

        // Watch for session expiry signalled by any ViewModel (e.g. HomeViewModel
        // receiving HTTP 401) and trigger a logout so the user returns to login.
        LaunchedEffect(SessionManager.expired) {
            if (SessionManager.expired) {
                loginViewModel.logout()
                SessionManager.reset()
            }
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
                    settingsViewModel = settingsViewModel
                )
            }
            composable(Screen.Home.route) {
                val homeViewModel = remember { HomeViewModel() }
                AuthScreen(navController, loginViewModel) { isWide, onMenuClick ->
                    HomeScreen(
                        viewModel = homeViewModel,
                        isWide = isWide,
                        onMenuClick = onMenuClick,
                        onCreatePoll = { navController.navigate(Screen.CreatePoll.route) },
                        onOpenQuarantine = { pollId ->
                            quarantineViewModel.loadForPoll(pollId)
                            navController.navigate(Screen.Quarantine.route)
                        }
                    )
                }
            }
            composable(Screen.Quarantine.route) {
                val quarantineViewModel = remember { QuarantineViewModel() }
                // Poll id is passed via the view model's load() call instead.
                AuthScreen(navController, loginViewModel) { isWide, onMenuClick ->
                    QuarantineScreen(
                        pollTitle = "",
                        onBack = { navController.popBackStack() },
                        viewModel = quarantineViewModel
                    )
                }
            }
            composable(Screen.CreatePoll.route) {
                val createPollViewModel = remember { CreatePollViewModel() }
                AuthScreen(navController, loginViewModel) { isWide, onMenuClick ->
                    CreatePollScreen(
                        viewModel = createPollViewModel,
                        isWide = isWide,
                        onMenuClick = onMenuClick,
                        onBack = { navController.popBackStack() },
                        onPollCreated = { navController.popBackStack() }
                    )
                }
            }
            composable(Screen.Settings.route) {
                AuthScreen(navController, loginViewModel) { isWide, onMenuClick ->
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        isWide = isWide,
                        onMenuClick = onMenuClick,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
            composable(Screen.Archive.route) {
                val archiveViewModel = remember { ArchiveViewModel() }
                AuthScreen(navController, loginViewModel) { isWide, onMenuClick ->
                    ArchiveScreen(
                        viewModel = archiveViewModel,
                        isWide = isWide,
                        onMenuClick = onMenuClick,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
            composable(Screen.Users.route) {
                val usersViewModel = remember { UsersViewModel() }
                AuthScreen(navController, loginViewModel) { isWide, onMenuClick ->
                    UsersScreen(
                        viewModel = usersViewModel,
                        isWide = isWide,
                        onMenuClick = onMenuClick,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
            composable(Screen.Apps.route) {
                val appsViewModel = remember { AppsViewModel() }
                AuthScreen(navController, loginViewModel) { isWide, onMenuClick ->
                    AppsScreen(
                        viewModel = appsViewModel,
                        modifier = androidx.compose.ui.Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthScreen(
    navController: NavController,
    loginViewModel: LoginViewModel,
    content: @Composable (isWide: Boolean, onMenuClick: () -> Unit) -> Unit
) {
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route ?: ""
    AppLayout(
        currentRoute = currentRoute,
        currentUser = loginViewModel.state,
        onNavigate = { route -> navController.navigate(route) },
        onLogout = {
            loginViewModel.logout()
            navController.navigate(Screen.Login.route) { popUpTo(0) }
        }
    ) { isWide, onMenuClick ->
        content(isWide, onMenuClick)
    }
}
