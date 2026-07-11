package com.ghostpoll.sdk

import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
 * @param enabled When false the host is a transparent wrapper: it renders [content] and never
 *                fetches or shows a poll. Prefer toggling this flag over adding/removing the host
 *                from the tree, so a consent gate resolving asynchronously does not dispose the host
 *                mid-fetch. Flipping it back to true triggers a fresh fetch.
 * @param colors  Dialog colors. Defaults to [GhostPollDefaults.colors], which
 *                auto-detects the system dark/light mode.
 * @param content Your screen content.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GhostPollHost(
    enabled: Boolean = true,
    colors: GhostPollColors = GhostPollDefaults.colors(),
    content: @Composable () -> Unit
) {
    var activePoll by remember { mutableStateOf<ActivePoll?>(null) }
    val scope = rememberCoroutineScope()

    // Keyed on [enabled] (not Unit) so the host can stay mounted across a consent gate flipping
    // false→true without the caller structurally swapping it in/out of the tree — swapping the host
    // mid-fetch is what cancels the request ("scope left the composition") and hides the poll.
    LaunchedEffect(enabled) {
        activePoll = if (enabled) GhostPoll.fetchActivePoll() else null
    }

    content()

    activePoll?.let { poll ->
        BasicAlertDialog(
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
                onSubmit = { answers, otherText ->
                    scope.launch {
                        GhostPoll.submit(poll.id, answers, otherText)
                        activePoll = null
                    }
                }
            )
        }
    }
}
