package com.sobuu.ghostpoll.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.sobuu.ghostpoll.features.login.LoginErrors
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
    isDark: Boolean,
    onUsernameChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onLoginClicked: () -> Unit
) {
    val fieldShape = RoundedCornerShape(50)

    // Colors adapt to dark / light login background
    val fieldBg = if (isDark) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    } else {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.15f)
    }
    val textColor = if (isDark) {
        MaterialTheme.colorScheme.onBackground
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
    val placeholderColor = textColor.copy(alpha = 0.6f)

    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = fieldBg,
        unfocusedContainerColor = fieldBg,
        disabledContainerColor = fieldBg,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent,
        focusedTextColor = textColor,
        unfocusedTextColor = textColor,
        focusedPlaceholderColor = placeholderColor,
        unfocusedPlaceholderColor = placeholderColor
    )

    val btnBg =
        if (isDark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary
    val btnContent =
        if (isDark) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary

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
            placeholder = { Text(stringResource(Res.string.username), color = placeholderColor) },
            singleLine = true,
            shape = fieldShape,
            colors = fieldColors,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )
        TextField(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            value = password,
            onValueChange = onPasswordChanged,
            placeholder = { Text(stringResource(Res.string.password), color = placeholderColor) },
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
                        ),
                        tint = textColor
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onLoginClicked() })
        )

        // Prominent error banner
        if (errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.error)
                    )
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.height(8.dp))
        }

        Button(
            modifier = Modifier
                .padding(top = 16.dp)
                .pointerHoverIcon(PointerIcon.Hand)
                .height(48.dp),
            onClick = onLoginClicked,
            enabled = !isLoading,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = btnBg,
                contentColor = btnContent
            ),
            interactionSource = remember { MutableInteractionSource() }
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = btnContent,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    text = stringResource(Res.string.login),
                    style = MaterialTheme.typography.bodyLarge.copy(color = btnContent)
                )
            }
        }
    }
}
