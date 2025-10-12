package com.sobuu.ghostpoll.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.sobuu.ghostpoll.theme.AppTypography
import ghostpoll.composeapp.generated.resources.Res
import ghostpoll.composeapp.generated.resources.app_name
import org.jetbrains.compose.resources.stringResource

@Composable
fun LoginLogo() {


    val logoTextColor = MaterialTheme.colorScheme.background

    Text(
        text = stringResource(Res.string.app_name),
        style = AppTypography().headlineLarge.copy(color = logoTextColor)
    )
}