package com.sobuu.ghostpoll.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.dp
import com.sobuu.ghostpoll.theme.AppTypography
import ghostpoll.composeapp.generated.resources.Res
import ghostpoll.composeapp.generated.resources.login
import ghostpoll.composeapp.generated.resources.password
import ghostpoll.composeapp.generated.resources.username
import org.jetbrains.compose.resources.stringResource

@Composable
fun LoginForm() {
    val buttonColor = MaterialTheme.colorScheme.tertiary
    val buttonTextColor = MaterialTheme.colorScheme.background
    val textFieldFocusedBackgroundColor = MaterialTheme.colorScheme.secondary
    val textFieldUnfocusedBackgroundColor = MaterialTheme.colorScheme.background
    val textFieldErrorBackgroundColor = MaterialTheme.colorScheme.error

    val buttonTextStyle = AppTypography().bodyLarge.copy(color = buttonTextColor)

    val buttonHorizontalPadding = 24.dp
    val buttonVerticalPadding = 14.dp
    val elementsPadding = 10.dp

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TextField(
            modifier = Modifier.fillMaxWidth(0.3f).padding(elementsPadding),
            value = stringResource(Res.string.username),
            onValueChange = {},
            colors = TextFieldDefaults.colors(
                focusedContainerColor = textFieldFocusedBackgroundColor,
                unfocusedContainerColor = textFieldUnfocusedBackgroundColor,
                disabledContainerColor = Color.Gray,
                errorContainerColor = textFieldErrorBackgroundColor
            ),
        )
        TextField(
            modifier = Modifier.fillMaxWidth(0.3f).padding(elementsPadding),
            value = stringResource(Res.string.password),
            onValueChange = {},
            colors = TextFieldDefaults.colors(
                focusedContainerColor = textFieldFocusedBackgroundColor,
                unfocusedContainerColor = textFieldUnfocusedBackgroundColor,
                disabledContainerColor = Color.Gray,
                errorContainerColor = textFieldErrorBackgroundColor
            ),
        )
        Button(
            modifier = Modifier.padding(elementsPadding)
                .pointerHoverIcon(PointerIcon.Hand),
            onClick = {},
            colors = ButtonDefaults.buttonColors(
                containerColor = buttonColor,
                contentColor = buttonTextColor
            ),
            interactionSource = remember { MutableInteractionSource() }
        ) {
            Text(
                modifier = Modifier
                    .padding(
                        horizontal = buttonHorizontalPadding,
                        vertical = buttonVerticalPadding
                    ),
                text = stringResource(Res.string.login),
                style = buttonTextStyle
            )
        }
    }
}