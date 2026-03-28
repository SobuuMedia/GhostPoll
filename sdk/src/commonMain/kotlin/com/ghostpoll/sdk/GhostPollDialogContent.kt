package com.ghostpoll.sdk

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The poll dialog UI — shared by [GhostPollHost] (Compose Multiplatform) and
 * [GhostPollDialogFragment] (Android XML apps via ComposeView).
 *
 * Renders a [Surface] with the question, selectable options, and Cancel / Done buttons.
 * Does not include a [Dialog] wrapper; callers are responsible for that layer.
 */
@Composable
internal fun GhostPollDialogContent(
    poll: ActivePoll,
    onDismiss: () -> Unit,
    onSubmit: (List<String>) -> Unit
) {
    var selected by remember { mutableStateOf(emptySet<String>()) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 6.dp
    ) {
        Column(modifier = Modifier.padding(24.dp)) {

            Text(
                text = poll.question,
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(Modifier.height(16.dp))

            poll.options.forEach { option ->
                val isSelected = option in selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selected = if (poll.multipleChoice) {
                                if (isSelected) selected - option else selected + option
                            } else {
                                setOf(option)
                            }
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (poll.multipleChoice) {
                        Checkbox(checked = isSelected, onCheckedChange = null)
                    } else {
                        RadioButton(selected = isSelected, onClick = null)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(option, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onSubmit(selected.toList()) },
                    enabled = selected.isNotEmpty()
                ) {
                    Text("Done")
                }
            }
        }
    }
}
