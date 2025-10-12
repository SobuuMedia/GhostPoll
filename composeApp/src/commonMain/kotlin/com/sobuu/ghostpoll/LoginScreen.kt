package com.sobuu.ghostpoll

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.sobuu.ghostpoll.theme.AppTypography
import com.sobuu.ghostpoll.theme.GhostPollTheme
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
fun LoginScreen() {
    val backgroundColor = MaterialTheme.colorScheme.primary
    val logoTextColor = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier.fillMaxSize().background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Ghostpoll",
            style = AppTypography().headlineLarge.copy(color = logoTextColor)
        )
    }
}

@Composable
@Preview
fun LoginScreenPreview() {
    GhostPollTheme {
        LoginScreen()
    }
}