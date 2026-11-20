package io.github.me7aben.knack.desktop

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import io.github.me7aben.knack.App

fun main() =
    application {
        Window(onCloseRequest = ::exitApplication, title = "Knack") {
            App()
        }
    }
