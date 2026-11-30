package io.github.me7aben.knack.desktop.sandbox

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

/**
 * Opens the developer sandbox. With hot reload:
 * `./gradlew :desktopApp:hotRun --mainClass io.github.me7aben.knack.desktop.sandbox.SandboxMainKt`
 */
fun main() =
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Benchmate sandbox",
            state = rememberWindowState(width = 1480.dp, height = 940.dp),
        ) {
            Sandbox()
        }
    }
