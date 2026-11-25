package io.github.me7aben.knack.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.room3.Room
import androidx.room3.RoomDatabase
import java.io.File
import java.util.TimeZone

/**
 * The desktop keeps its data in the usual per-user folder of each system. The system property
 * `knack.data.dir` overrides it, so tests never touch the real one.
 */
internal fun dataDir(): File {
    System.getProperty("knack.data.dir")?.let { return File(it) }
    val home = System.getProperty("user.home")
    val os = System.getProperty("os.name").lowercase()
    return when {
        "mac" in os -> File(home, "Library/Application Support/Knack")
        "win" in os -> File(System.getenv("APPDATA") ?: home, "Knack")
        else -> File(System.getenv("XDG_DATA_HOME") ?: "$home/.local/share", "knack")
    }
}

@Composable
internal actual fun rememberDatabaseBuilder(): () -> RoomDatabase.Builder<KnackDatabase> =
    remember {
        {
            val dir = dataDir().apply { mkdirs() }
            Room.databaseBuilder<KnackDatabase>(name = File(dir, DATABASE_FILE).absolutePath)
        }
    }

internal actual fun localNow(): LocalStamp {
    val now = System.currentTimeMillis()
    return LocalStamp(now, TimeZone.getDefault().getOffset(now) / MILLIS_PER_MINUTE_INT)
}

private const val MILLIS_PER_MINUTE_INT = 60_000
