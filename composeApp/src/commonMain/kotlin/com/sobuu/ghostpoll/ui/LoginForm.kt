package com.sobuu.ghostpoll.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.sobuu.ghostpoll.features.login.LoginErrors
import com.sobuu.ghostpoll.theme.AppTypography
import ghostpoll.composeapp.generated.resources.Res
import ghostpoll.composeapp.generated.resources.error_empty_fields
import ghostpoll.composeapp.generated.resources.error_invalid_credentials
import ghostpoll.composeapp.generated.resources.error_network
import ghostpoll.composeapp.generated.resources.hide_password
import ghostpoll.composeapp.generated.resources.login
import ghostpoll.composeapp.generated.resources.password
import ghostpoll.composeapp.generated.resources.show_password
import ghostpoll.composeapp.generated.resources.username
import org.jetbrains.compose.resources.stringResource

@Composable
fun LoginForm(
    username: String,
    password: String,
    isLoading: Boolean,
    error: LoginErrors?,
    onUsernameChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onLoginClicked: () -> Unit
) {
    val fieldShape = RoundedCornerShape(50)
    val fieldBg = MaterialTheme.colorScheme.secondary
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = fieldBg,
        unfocusedContainerColor = fieldBg,
        disabledContainerColor = fieldBg,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent
    )

    var showPassword by remember { mutableStateOf(false) }

    val errorMessage = when (error) {
        is LoginErrors.EmptyDataError -> stringResource(Res.string.error_empty_fields)
        is LoginErrors.InvalidCredentials -> stringResource(Res.string.error_invalid_credentials)
        is LoginErrors.NetworkError -> stringResource(Res.string.error_network)
        null -> null
    }

    Column(
        modifier = Modifier.widthIn(max = 360.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TextField(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            value = username,
            onValueChange = onUsernameChanged,
            placeholder = { Text(stringResource(Res.string.username)) },
            singleLine = true,
            shape = fieldShape,
            colors = fieldColors,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )
        TextField(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            value = password,
            onValueChange = onPasswordChanged,
            placeholder = { Text(stringResource(Res.string.password)) },
            singleLine = true,
            shape = fieldShape,
            colors = fieldColors,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(
                    onClick = { showPassword = !showPassword },
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Icon(
                        imageVector = if (showPassword) IconVisibilityOff else IconVisibility,
                        contentDescription = if (showPassword) stringResource(Res.string.hide_password) else stringResource(
                            Res.string.show_password
                        )
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onLoginClicked() })
        )

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        Button(
            modifier = Modifier.padding(top = 24.dp).pointerHoverIcon(PointerIcon.Hand),
            onClick = onLoginClicked,
            enabled = !isLoading,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.background
            ),
            interactionSource = remember { MutableInteractionSource() }
        ) {
            Text(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                text = if (isLoading) "..." else stringResource(Res.string.login),
                style = AppTypography().bodyLarge.copy(color = MaterialTheme.colorScheme.background)
            )
        }
    }
}
