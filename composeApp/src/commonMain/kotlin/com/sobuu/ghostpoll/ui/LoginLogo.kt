package com.sobuu.ghostpoll.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import ghostpoll.composeapp.generated.resources.Res
import ghostpoll.composeapp.generated.resources.app_name
import org.jetbrains.compose.resources.stringResource

@Composable
fun LoginLogo(isDark: Boolean) {
    val textColor = if (isDark) MaterialTheme.colorScheme.onBackground
    else MaterialTheme.colorScheme.onPrimary

    Text(
        text = stringResource(Res.string.app_name),
        style = MaterialTheme.typography.headlineLarge.copy(color = textColor)
    )
}
