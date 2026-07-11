package com.ghostpoll.sdk

internal actual class SeenPollsStore actual constructor() : SeenPollsStoreContract {

    actual override fun hasSeenPoll(pollId: String): Boolean =
        getLocalStorageItem("ghostpoll_seen_$pollId") != null

    actual override fun markAsSeen(pollId: String) {
        setLocalStorageItem("ghostpoll_seen_$pollId", "1")
    }

    actual override fun installId(): String {
        val existing = getLocalStorageItem("gp_install_id")
        if (existing != null) return existing
        val newId = generateInstallId()
        setLocalStorageItem("gp_install_id", newId)
        return newId
    }
}

@JsFun("(key) => localStorage.getItem(key)")
private external fun getLocalStorageItem(key: String): String?

@JsFun("(key, value) => localStorage.setItem(key, value)")
private external fun setLocalStorageItem(key: String, value: String)
