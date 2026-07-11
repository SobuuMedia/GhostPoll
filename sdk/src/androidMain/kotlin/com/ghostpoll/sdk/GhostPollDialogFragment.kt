package com.ghostpoll.sdk

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.DialogFragment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * A [DialogFragment] that renders the GhostPoll dialog using Compose.
 * Used by [GhostPoll.attach] so that both XML-based and Compose-based activities
 * get the same magic-mode experience through a single code path.
 */
internal class GhostPollDialogFragment : DialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            val args = requireArguments()
            val poll = ActivePoll(
                id = args.getString(ARG_ID)!!,
                question = args.getString(ARG_QUESTION)!!,
                options = args.getStringArray(ARG_OPTIONS)!!.toList(),
                multipleChoice = args.getBoolean(ARG_MULTIPLE_CHOICE),
                allowOther = args.getBoolean(ARG_ALLOW_OTHER)
            )
            val scope = rememberCoroutineScope()

            // Use developer-supplied colors if set, otherwise auto-detect dark/light mode.
            val colors = GhostPoll.dialogColors
                ?: if (isSystemInDarkTheme()) GhostPollDefaults.darkColors()
                else GhostPollDefaults.lightColors()

            // GhostPollDialogContent applies its own MaterialTheme internally,
            // so no wrapper is needed here.
            GhostPollDialogContent(
                poll = poll,
                colors = colors,
                onDismiss = {
                    GhostPoll.seenPolls.markAsSeen(poll.id)
                    dismissAllowingStateLoss()
                },
                onSubmit = { answers, otherText ->
                    scope.launch {
                        GhostPoll.submit(poll.id, answers, otherText)
                        withContext(Dispatchers.Main) { dismissAllowingStateLoss() }
                    }
                }
            )
        }
    }

    override fun onStart() {
        super.onStart()
        // Make the dialog 90 % of screen width with a transparent window background
        // so the Compose Surface with rounded corners shows through cleanly.
        dialog?.window?.apply {
            setLayout(
                (resources.displayMetrics.widthPixels * 0.9f).toInt(),
                WindowManager.LayoutParams.WRAP_CONTENT
            )
            setBackgroundDrawableResource(android.R.color.transparent)
        }
    }

    companion object {
        private const val ARG_ID = "id"
        private const val ARG_QUESTION = "question"
        private const val ARG_OPTIONS = "options"
        private const val ARG_MULTIPLE_CHOICE = "multipleChoice"
        private const val ARG_ALLOW_OTHER = "allowOther"

        fun newInstance(poll: ActivePoll) = GhostPollDialogFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_ID, poll.id)
                putString(ARG_QUESTION, poll.question)
                putStringArray(ARG_OPTIONS, poll.options.toTypedArray())
                putBoolean(ARG_MULTIPLE_CHOICE, poll.multipleChoice)
                putBoolean(ARG_ALLOW_OTHER, poll.allowOther)
            }
        }
    }
}
