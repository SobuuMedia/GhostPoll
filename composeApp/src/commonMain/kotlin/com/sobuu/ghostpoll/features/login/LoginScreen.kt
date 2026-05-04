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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.dp
import com.sobuu.ghostpoll.ThemeConfig
import com.sobuu.ghostpoll.features.settings.SettingsViewModel
import com.sobuu.ghostpoll.ui.IconSettings
import com.sobuu.ghostpoll.ui.LoginForm
import com.sobuu.ghostpoll.ui.LoginLogo
import com.sobuu.ghostpoll.ui.LoginSettingsPopup
import ghostpoll.composeapp.generated.resources.Res
import ghostpoll.composeapp.generated.resources.cd_settings
import org.jetbrains.compose.resources.stringResource

/**
 * Full-screen login page.
 *
 * Layout adapts to screen height:
 * - **Tall screens (≥ 500 dp)** — logo occupies the upper 45 %, form is centred below.
 * - **Short screens (< 500 dp)** — vertically scrollable column with logo on top and form below.
 */
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    settingsViewModel: SettingsViewModel
) {
    var showSettingsPopup by remember { mutableStateOf(false) }
    val isDark = ThemeConfig.isDarkMode

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (isDark) MaterialTheme.colorScheme.background
                else MaterialTheme.colorScheme.primary
            )
    ) {
        val isTall = maxHeight >= 500.dp

        if (isTall) {
            TallLayout(viewModel = viewModel, isDark = isDark)
        } else {
            ShortLayout(viewModel = viewModel, isDark = isDark)
        }

        IconButton(
            onClick = { showSettingsPopup = true },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .pointerHoverIcon(PointerIcon.Hand)
        ) {
            Icon(
                imageVector = IconSettings,
                contentDescription = stringResource(Res.string.cd_settings),
                tint = if (isDark) MaterialTheme.colorScheme.onBackground
                else MaterialTheme.colorScheme.onPrimary
            )
        }

        if (showSettingsPopup) {
            LoginSettingsPopup(
                viewModel = settingsViewModel,
                onDismissRequest = { showSettingsPopup = false }
            )
        }
    }
}

@Composable
private fun TallLayout(viewModel: LoginViewModel, isDark: Boolean) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxWidth().weight(0.2f),
            contentAlignment = Alignment.BottomCenter
        ) {
            LoginLogo(isDark = isDark)
        }
        Box(
            modifier = Modifier.fillMaxWidth().weight(0.6f),
            contentAlignment = Alignment.Center
        ) {
            LoginFormWrapper(viewModel = viewModel, isDark = isDark)
        }
        Spacer(modifier = Modifier.weight(0.2f))
    }
}

@Composable
private fun ShortLayout(viewModel: LoginViewModel, isDark: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LoginLogo(isDark = isDark)
        Spacer(Modifier.height(32.dp))
        LoginFormWrapper(viewModel = viewModel, isDark = isDark)
    }
}

@Composable
private fun LoginFormWrapper(viewModel: LoginViewModel, isDark: Boolean) {
    LoginForm(
        username = viewModel.state.username,
        password = viewModel.state.password,
        isLoading = viewModel.state.isLoading,
        error = viewModel.state.error,
        isDark = isDark,
        onUsernameChanged = { viewModel.onEvent(LoginUIEvents.UsernameChanged(it)) },
        onPasswordChanged = { viewModel.onEvent(LoginUIEvents.PasswordChanged(it)) },
        onLoginClicked = { viewModel.onEvent(LoginUIEvents.Login) }
    )
}
