package com.ghostpoll.sdk

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch

/**
 * Wraps your composable content and automatically shows a poll dialog when an active,
 * unseen poll is found. Works on all Compose Multiplatform targets (Android, iOS,
 * Desktop, Web) and native Android Compose.
 *
 * Place this around the composable where you want polls to appear — either at the root
 * for app-wide polls, or inside a specific screen to scope polls to that screen:
 *
 * ```kotlin
 * // Polls appear only on HomeScreen
 * @Composable
 * fun HomeScreen() {
 *     GhostPollHost {
 *         // screen content
 *     }
 * }
 * ```
 *
 * **Colors** — the dialog ships with sensible defaults that automatically match the
 * system light/dark theme. Override individual values with [GhostPollColors.copy]:
 *
 * ```kotlin
 * GhostPollHost(
 *     colors = GhostPollDefaults.colors().copy(primaryColor = Color(0xFF00B4D8))
 * ) {
 *     HomeScreen()
 * }
 * ```
 *
 * [GhostPoll.init] must be called before this composable enters composition.
 *
 * @param colors  Dialog colors. Defaults to [GhostPollDefaults.colors], which
 *                auto-detects the system dark/light mode.
 * @param content Your screen content.
 */
@Composable
fun GhostPollHost(
    colors: GhostPollColors = GhostPollDefaults.colors(),
    content: @Composable () -> Unit
) {
    var activePoll by remember { mutableStateOf<ActivePoll?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        activePoll = GhostPoll.fetchActivePoll()
    }

    content()

    activePoll?.let { poll ->
        Dialog(
            onDismissRequest = {
                GhostPoll.seenPolls.markAsSeen(poll.id)
                activePoll = null
            }
        ) {
            GhostPollDialogContent(
                poll = poll,
                colors = colors,
                onDismiss = {
                    GhostPoll.seenPolls.markAsSeen(poll.id)
                    activePoll = null
                },
                onSubmit = { answers ->
                    scope.launch {
                        GhostPoll.submit(poll.id, answers)
                        activePoll = null
                    }
                }
            )
        }
    }
}
