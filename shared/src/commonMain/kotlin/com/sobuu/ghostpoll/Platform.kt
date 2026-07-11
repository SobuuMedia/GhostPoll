package com.sobuu.ghostpoll

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform