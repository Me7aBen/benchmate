package io.github.me7aben.knack.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.room3.Room
import androidx.room3.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSDate
import platform.Foundation.NSFileManager
import platform.Foundation.NSTimeZone
import platform.Foundation.NSUserDomainMask
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970

@OptIn(ExperimentalForeignApi::class)
private fun applicationSupportPath(): String {
    val url =
        NSFileManager.defaultManager.URLForDirectory(
            directory = NSApplicationSupportDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        )
    return requireNotNull(url?.path) { "No Application Support folder" }
}

@Composable
internal actual fun rememberDatabaseBuilder(): () -> RoomDatabase.Builder<KnackDatabase> =
    remember {
        { Room.databaseBuilder<KnackDatabase>(name = "${applicationSupportPath()}/$DATABASE_FILE") }
    }

internal actual fun localNow(): LocalStamp {
    val now = NSDate()
    val millis = (now.timeIntervalSince1970 * MILLIS_PER_SECOND).toLong()
    val offsetSeconds = NSTimeZone.localTimeZone.secondsFromGMTForDate(now)
    return LocalStamp(millis, (offsetSeconds / SECONDS_PER_MINUTE).toInt())
}

private const val MILLIS_PER_SECOND = 1000.0
private const val SECONDS_PER_MINUTE = 60
