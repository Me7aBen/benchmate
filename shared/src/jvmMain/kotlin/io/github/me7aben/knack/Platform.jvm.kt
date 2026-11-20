package io.github.me7aben.knack

private class JvmPlatform : Platform {
    override val name: String = "Desktop (Java ${System.getProperty("java.version")})"
}

actual fun currentPlatform(): Platform = JvmPlatform()
