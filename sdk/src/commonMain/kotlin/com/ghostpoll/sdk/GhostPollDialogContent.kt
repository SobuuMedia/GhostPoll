package com.ghostpoll.sdk

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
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
 * Renders a Material 3 dialog [Surface] (28.dp corners, elevation shadow) with the question,
 * a scrollable list of selectable option "cards", an optional free-text write-in, and
 * Cancel / Done actions. Does not include a `Dialog` wrapper; callers are responsible for that layer.
 *
 * The content is intentionally wrapped in its own [MaterialTheme] derived from [colors]
 * so the dialog always looks correct regardless of the host application's theme. Interaction and
 * submit rules live in the unit-tested [PollSelectionState] so they can't drift with the visuals.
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
        var state by remember {
            mutableStateOf(
                PollSelectionState(
                    multipleChoice = poll.multipleChoice,
                    allowOther = poll.allowOther,
                )
            )
        }

        Surface(
            color = colors.containerColor,
            contentColor = colors.onContainerColor,
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 6.dp,
        ) {
            Column(modifier = Modifier.padding(24.dp)) {

                Text(
                    text = poll.question,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onContainerColor
                )

                Spacer(Modifier.height(20.dp))

                // Scrollable so long polls never push the actions off-screen; `selectableGroup`
                // exposes the single-choice list as one radio group to accessibility services.
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                        .then(if (poll.multipleChoice) Modifier else Modifier.selectableGroup()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    poll.options.forEach { option ->
                        OptionCard(
                            label = option,
                            selected = option in state.selectedOptions,
                            multipleChoice = poll.multipleChoice,
                            colors = colors,
                            onClick = { state = state.toggleOption(option) },
                        )
                    }

                    if (poll.allowOther) {
                        OptionCard(
                            label = poll.otherLabel?.takeIf { it.isNotBlank() }
                                ?: stringResource(Res.string.other),
                            selected = state.otherSelected,
                            multipleChoice = poll.multipleChoice,
                            colors = colors,
                            onClick = { state = state.toggleOther() },
                        )
                        if (state.otherSelected) {
                            OutlinedTextField(
                                value = state.otherText,
                                onValueChange = { state = state.withOtherText(it) },
                                singleLine = true,
                                placeholder = { Text(stringResource(Res.string.other_hint)) },
                                modifier = Modifier.fillMaxWidth()
                                    .padding(start = 12.dp, top = 4.dp),
                                shape = RoundedCornerShape(12.dp),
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
                }

                Spacer(Modifier.height(20.dp))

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
                    Button(
                        onClick = { onSubmit(state.answers, state.submittedOtherText) },
                        enabled = state.canSubmit,
                        shape = RoundedCornerShape(12.dp),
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

/**
 * A single selectable option rendered as a rounded, bordered "card" — the modern M3 selectable
 * container. Selection is exposed to accessibility as a radio (single choice) or checkbox
 * (multiple choice) via [selectable] / [toggleable]; the inner control mirrors that state.
 */
@Composable
private fun OptionCard(
    label: String,
    selected: Boolean,
    multipleChoice: Boolean,
    colors: GhostPollColors,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    val containerColor =
        if (selected) colors.primaryColor.copy(alpha = 0.14f) else colors.containerColor
    val borderColor =
        if (selected) colors.primaryColor else colors.onContainerColor.copy(alpha = 0.16f)

    val selectionModifier =
        if (multipleChoice) {
            Modifier.toggleable(
                value = selected,
                role = Role.Checkbox,
                onValueChange = { onClick() })
        } else {
            Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
        }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor)
            .border(width = if (selected) 1.5.dp else 1.dp, color = borderColor, shape = shape)
            .then(selectionModifier)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (multipleChoice) {
            Checkbox(
                checked = selected,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    checkedColor = colors.primaryColor,
                    checkmarkColor = colors.onPrimaryColor,
                    uncheckedColor = colors.onContainerColor.copy(alpha = 0.6f)
                )
            )
        } else {
            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = colors.primaryColor,
                    unselectedColor = colors.onContainerColor.copy(alpha = 0.6f)
                )
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onContainerColor
        )
    }
}
