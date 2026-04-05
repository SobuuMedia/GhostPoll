package com.ghostpoll.sdk

internal actual class SeenPollsStore actual constructor() : SeenPollsStoreContract {

    actual override fun hasSeenPoll(pollId: String): Boolean =
        getLocalStorageItem("ghostpoll_seen_$pollId") != null

    actual override fun markAsSeen(pollId: String) {
        setLocalStorageItem("ghostpoll_seen_$pollId", "1")
    }
}

@JsFun("(key) => localStorage.getItem(key)")
private external fun getLocalStorageItem(key: String): String?

@JsFun("(key, value) => localStorage.setItem(key, value)")
private external fun setLocalStorageItem(key: String, value: String)
