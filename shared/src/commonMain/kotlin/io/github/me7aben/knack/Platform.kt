package io.github.me7aben.knack

/** The platform the app is running on, shown on the start screen. */
interface Platform {
    val name: String
}

expect fun currentPlatform(): Platform
