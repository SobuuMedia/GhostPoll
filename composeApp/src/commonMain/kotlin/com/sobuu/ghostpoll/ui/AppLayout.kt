package com.sobuu.ghostpoll.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sobuu.ghostpoll.features.login.LoginState
import kotlinx.coroutines.launch

@Composable
fun AppLayout(
    currentRoute: String,
    currentUser: LoginState,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit,
    content: @Composable (isWide: Boolean, onMenuClick: () -> Unit) -> Unit
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val onMenuClick: () -> Unit = { scope.launch { drawerState.open() } }

    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 900.dp
        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                AppSidebar(
                    currentRoute = currentRoute,
                    currentUser = currentUser,
                    onNavigate = onNavigate,
                    onLogout = onLogout,
                    modifier = Modifier.width(240.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    content(true) {}
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    AppSidebar(
                        currentRoute = currentRoute,
                        currentUser = currentUser,
                        onNavigate = { route ->
                            scope.launch { drawerState.close() }
                            onNavigate(route)
                        },
                        onLogout = {
                            scope.launch { drawerState.close() }
                            onLogout()
                        },
                        modifier = Modifier.fillMaxHeight().width(280.dp)
                    )
                }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    content(false, onMenuClick)
                }
            }
        }
    }
}
