package com.ghostpoll.sdk

/**
 * A simplified poll model exposed to SDK consumers.
 * Contains only the data needed to render and submit a poll.
 */
data class ActivePoll(
    /** Unique poll identifier — pass this to [GhostPoll.submit]. */
    val id: String,
    /** The poll question in the user's language. */
    val question: String,
    /** The available answer options. */
    val options: List<String>,
    /** When true the user may select multiple options; when false only one. */
    val multipleChoice: Boolean,
    /**
     * When true, the poll shows an "Other" option where the user can type a
     * free-text write-in answer in addition to the fixed [options].
     */
    val allowOther: Boolean = false,
    /**
     * Custom label for the "Other" write-in option in the user's language.
     * When null/blank, consumers fall back to their own localized "Other" text.
     */
    val otherLabel: String? = null
)
