package com.ghostpoll.sdk

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.material3.MaterialTheme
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
                multipleChoice = args.getBoolean(ARG_MULTIPLE_CHOICE)
            )
            val scope = rememberCoroutineScope()

            // Wrap in MaterialTheme so the dialog looks correct even in XML-based apps
            // that haven't composed a theme higher up the tree.
            MaterialTheme {
                GhostPollDialogContent(
                    poll = poll,
                    onDismiss = {
                        GhostPoll.seenPolls.markAsSeen(poll.id)
                        dismissAllowingStateLoss()
                    },
                    onSubmit = { answers ->
                        scope.launch {
                            GhostPoll.submit(poll.id, answers)
                            withContext(Dispatchers.Main) { dismissAllowingStateLoss() }
                        }
                    }
                )
            }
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

        fun newInstance(poll: ActivePoll) = GhostPollDialogFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_ID, poll.id)
                putString(ARG_QUESTION, poll.question)
                putStringArray(ARG_OPTIONS, poll.options.toTypedArray())
                putBoolean(ARG_MULTIPLE_CHOICE, poll.multipleChoice)
            }
        }
    }
}
