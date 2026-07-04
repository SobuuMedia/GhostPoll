package com.ghostpoll.sdk

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ghostpoll.sdk.resources.Res
import com.ghostpoll.sdk.resources.cancel
import com.ghostpoll.sdk.resources.done
import com.ghostpoll.sdk.resources.other
import com.ghostpoll.sdk.resources.other_hint
import org.jetbrains.compose.resources.stringResource

/**
 * The poll dialog UI — shared by [GhostPollHost] (Compose Multiplatform) and
 * [GhostPollDialogFragment] (Android XML apps via ComposeView).
 *
 * Renders a [Surface] with the question, selectable options, and Cancel / Done buttons.
 * Does not include a [Dialog] wrapper; callers are responsible for that layer.
 *
 * The content is intentionally wrapped in its own [MaterialTheme] derived from [colors]
 * so the dialog always looks correct regardless of the host application's theme.
 */
@Composable
internal fun GhostPollDialogContent(
    poll: ActivePoll,
    colors: GhostPollColors,
    onDismiss: () -> Unit,
    onSubmit: (answers: List<String>, otherText: String?) -> Unit
) {
    // Build a standalone color scheme so the dialog is never affected by the host app's
    // theme configuration. We derive from the M3 baseline light/dark scheme so all M3
    // component sub-colors (e.g. Checkbox disabled state, ripple) are still cohesive.
    val isDark = isSystemInDarkTheme()
    val colorScheme = (if (isDark) darkColorScheme() else lightColorScheme()).copy(
        surface = colors.containerColor,
        onSurface = colors.onContainerColor,
        onSurfaceVariant = colors.onContainerColor.copy(alpha = 0.7f),
        primary = colors.primaryColor,
        onPrimary = colors.onPrimaryColor,
    )

    MaterialTheme(colorScheme = colorScheme) {
        var selected by remember { mutableStateOf(emptySet<String>()) }
        // Free-text ("Other") write-in state, only used when poll.allowOther.
        var otherSelected by remember { mutableStateOf(false) }
        var otherText by remember { mutableStateOf("") }

        Surface(
            color = colors.containerColor,
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(modifier = Modifier.padding(24.dp)) {

                Text(
                    text = poll.question,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onContainerColor
                )

                Spacer(Modifier.height(16.dp))

                poll.options.forEach { option ->
                    val isSelected = option in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (poll.multipleChoice) {
                                    selected =
                                        if (isSelected) selected - option else selected + option
                                } else {
                                    selected = setOf(option)
                                    otherSelected = false
                                }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (poll.multipleChoice) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = colors.primaryColor,
                                    checkmarkColor = colors.onPrimaryColor,
                                    uncheckedColor = colors.onContainerColor.copy(alpha = 0.6f)
                                )
                            )
                        } else {
                            RadioButton(
                                selected = isSelected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = colors.primaryColor,
                                    unselectedColor = colors.onContainerColor.copy(alpha = 0.6f)
                                )
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onContainerColor
                        )
                    }
                }

                // Free-text ("Other") write-in row + inline text field.
                if (poll.allowOther) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (poll.multipleChoice) {
                                    otherSelected = !otherSelected
                                } else {
                                    otherSelected = true
                                    selected = emptySet()
                                }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (poll.multipleChoice) {
                            Checkbox(
                                checked = otherSelected,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = colors.primaryColor,
                                    checkmarkColor = colors.onPrimaryColor,
                                    uncheckedColor = colors.onContainerColor.copy(alpha = 0.6f)
                                )
                            )
                        } else {
                            RadioButton(
                                selected = otherSelected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = colors.primaryColor,
                                    unselectedColor = colors.onContainerColor.copy(alpha = 0.6f)
                                )
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = stringResource(Res.string.other),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onContainerColor
                        )
                    }
                    if (otherSelected) {
                        OutlinedTextField(
                            value = otherText,
                            onValueChange = { otherText = it },
                            singleLine = true,
                            placeholder = { Text(stringResource(Res.string.other_hint)) },
                            modifier = Modifier.fillMaxWidth().padding(start = 36.dp, top = 4.dp),
                            colors = TextFieldDefaults.colors(
                                focusedTextColor = colors.onContainerColor,
                                unfocusedTextColor = colors.onContainerColor,
                                focusedContainerColor = colors.containerColor,
                                unfocusedContainerColor = colors.containerColor,
                                cursorColor = colors.primaryColor,
                                focusedIndicatorColor = colors.primaryColor,
                                unfocusedIndicatorColor = colors.onContainerColor.copy(alpha = 0.4f)
                            )
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = colors.primaryColor
                        )
                    ) {
                        Text(stringResource(Res.string.cancel))
                    }
                    Spacer(Modifier.width(8.dp))
                    val hasWriteIn = poll.allowOther && otherSelected && otherText.isNotBlank()
                    Button(
                        onClick = {
                            onSubmit(
                                selected.toList(),
                                if (hasWriteIn) otherText.trim() else null
                            )
                        },
                        enabled = selected.isNotEmpty() || hasWriteIn,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryColor,
                            contentColor = colors.onPrimaryColor,
                            disabledContainerColor = colors.primaryColor.copy(alpha = 0.38f),
                            disabledContentColor = colors.onPrimaryColor.copy(alpha = 0.38f)
                        )
                    ) {
                        Text(stringResource(Res.string.done))
                    }
                }
            }
        }
    }
}
