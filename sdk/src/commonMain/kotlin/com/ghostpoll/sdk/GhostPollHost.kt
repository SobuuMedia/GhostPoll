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
 * Wraps your app's root composable and automatically shows a poll dialog when an
 * active, unseen poll is found. Works on all Compose Multiplatform targets
 * (Android, iOS, Desktop, Web) and native Android Compose.
 *
 * Place this at the very top of your composable tree:
 * ```kotlin
 * GhostPollHost {
 *     App()
 * }
 * ```
 *
 * [GhostPoll.init] must be called before this composable enters composition.
 */
@Composable
fun GhostPollHost(content: @Composable () -> Unit) {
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
