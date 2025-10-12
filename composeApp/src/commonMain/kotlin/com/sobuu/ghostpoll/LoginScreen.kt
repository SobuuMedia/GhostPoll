package com.sobuu.ghostpoll

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sobuu.ghostpoll.theme.GhostPollTheme
import com.sobuu.ghostpoll.ui.LoginForm
import com.sobuu.ghostpoll.ui.LoginLogo
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
fun LoginScreen() {
    val backgroundColor = MaterialTheme.colorScheme.primary

    val separationLogoForm = 48.dp

    Box(
        modifier = Modifier.fillMaxSize().background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LoginLogo()
            Spacer(modifier = Modifier.height(separationLogoForm))
            LoginForm()
        }
    }
}

@Composable
@Preview
fun LoginScreenPreview() {
    GhostPollTheme {
        LoginScreen()
    }
}