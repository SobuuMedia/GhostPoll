package com.sobuu.ghostpoll.features.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.dp
import com.sobuu.ghostpoll.ui.IconSettings
import com.sobuu.ghostpoll.ui.LoginForm
import com.sobuu.ghostpoll.ui.LoginLogo

/**
 * Full-screen login page.
 *
 * Layout adapts to screen height:
 * - **Tall screens (≥ 500 dp)** — logo occupies the upper 45 %, form is centred below.
 * - **Short screens (< 500 dp)** — vertically scrollable column with logo on top and form below.
 */
@Composable
fun LoginScreen(viewModel: LoginViewModel, onSettings: () -> Unit) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary)
    ) {
        val isTall = maxHeight >= 500.dp

        if (isTall) {
            TallLayout(viewModel = viewModel)
        } else {
            ShortLayout(viewModel = viewModel)
        }

        IconButton(
            onClick = onSettings,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .pointerHoverIcon(PointerIcon.Hand)
        ) {
            Icon(
                imageVector = IconSettings,
                contentDescription = "Settings",
                tint = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

@Composable
private fun TallLayout(viewModel: LoginViewModel) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxWidth().weight(0.2f),
            contentAlignment = Alignment.BottomCenter
        ) {
            LoginLogo()
        }
        Box(
            modifier = Modifier.fillMaxWidth().weight(0.6f),
            contentAlignment = Alignment.Center
        ) {
            LoginFormWrapper(viewModel = viewModel)
        }
        Spacer(modifier = Modifier.weight(0.2f))
    }
}

@Composable
private fun ShortLayout(viewModel: LoginViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LoginLogo()
        Spacer(Modifier.height(32.dp))
        LoginFormWrapper(viewModel = viewModel)
    }
}

@Composable
private fun LoginFormWrapper(viewModel: LoginViewModel) {
    LoginForm(
        username = viewModel.state.username,
        password = viewModel.state.password,
        isLoading = viewModel.state.isLoading,
        error = viewModel.state.error,
        onUsernameChanged = { viewModel.onEvent(LoginUIEvents.UsernameChanged(it)) },
        onPasswordChanged = { viewModel.onEvent(LoginUIEvents.PasswordChanged(it)) },
        onLoginClicked = { viewModel.onEvent(LoginUIEvents.Login) }
    )
}
