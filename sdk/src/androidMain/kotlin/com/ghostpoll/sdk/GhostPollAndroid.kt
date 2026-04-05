package com.ghostpoll.sdk

import android.content.Context
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Application context stored during [GhostPoll.init] on Android. */
internal var _androidContext: Context? = null

private const val DIALOG_TAG = "ghostpoll_dialog"

/**
 * Android-specific initializer. Call this once in `Application.onCreate()` or
 * your main `Activity.onCreate()` before using any other SDK function.
 *
 * @param context Application or Activity context. The SDK stores the application context.
 * @param serverUrl Base URL of your GhostPoll server (no trailing slash).
 * @param apiKey    SDK API key from your GhostPoll dashboard (Settings → API Keys).
 *                  Required in cloud/SaaS mode; omit for self-hosted servers.
 * @param language Optional IETF language tag (e.g. "en", "es"). Auto-detected if null.
 */
fun GhostPoll.init(
    context: Context,
    serverUrl: String,
    apiKey: String? = null,
    language: String? = null
) {
    _androidContext = context.applicationContext
    init(serverUrl, apiKey, language)
}

/**
 * Attaches GhostPoll to a [FragmentActivity]. The SDK registers a lifecycle observer
 * that checks for an active poll each time the activity resumes and shows a dialog if
 * one is found.
 *
 * Works transparently for both XML-based and Compose-based activities — the dialog
 * is a [GhostPollDialogFragment] and does not depend on whether the host uses XML or Compose.
 *
 * ```kotlin
 * // In Activity.onCreate():
 * GhostPoll.attach(this)
 * ```
 */
fun GhostPoll.attach(activity: FragmentActivity) {
    activity.lifecycle.addObserver(object : DefaultLifecycleObserver {
        private var job: Job? = null

        override fun onResume(owner: LifecycleOwner) {
            // Don't stack multiple dialogs
            if (activity.supportFragmentManager.findFragmentByTag(DIALOG_TAG) != null) return

            job = CoroutineScope(Dispatchers.Main).launch {
                val poll = runCatching { fetchActivePoll() }.getOrNull() ?: return@launch
                // Re-check after the suspend in case a dialog was shown while we awaited
                if (activity.supportFragmentManager.findFragmentByTag(DIALOG_TAG) != null) return@launch
                GhostPollDialogFragment
                    .newInstance(poll)
                    .show(activity.supportFragmentManager, DIALOG_TAG)
            }
        }

        override fun onPause(owner: LifecycleOwner) {
            job?.cancel()
        }
    })
}
