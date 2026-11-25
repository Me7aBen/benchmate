package io.github.me7aben.knack.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.me7aben.knack.App
import io.github.me7aben.knack.desktop.teacher.TeacherLiveScreen
import io.github.me7aben.knack.ui.live.LiveRoomTexts

/** Set `KNACK_LIVE_ROOM=1` to open the live class room at launch (handy for demos and tests). */
private const val OPEN_ROOM_ENV = "KNACK_LIVE_ROOM"

fun main() =
    application {
        // The room (and its server) only exists while the teacher keeps it open (decision 22).
        var roomOpen by remember { mutableStateOf(System.getenv(OPEN_ROOM_ENV) == "1") }
        Window(onCloseRequest = ::exitApplication, title = "Knack") {
            MenuBar {
                Menu(LiveRoomTexts.menu) {
                    CheckboxItem(LiveRoomTexts.menuItem, checked = roomOpen, onCheckedChange = { roomOpen = it })
                }
            }
            App()
        }
        if (roomOpen) {
            Window(
                onCloseRequest = { roomOpen = false },
                title = LiveRoomTexts.windowTitle,
                state = rememberWindowState(width = 1180.dp, height = 720.dp),
            ) {
                TeacherLiveScreen()
            }
        }
    }
