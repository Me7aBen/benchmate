package io.github.me7aben.knack.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.room3.Room
import androidx.room3.RoomDatabase
import java.util.TimeZone

@Composable
internal actual fun rememberDatabaseBuilder(): () -> RoomDatabase.Builder<KnackDatabase> {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        {
            Room.databaseBuilder<KnackDatabase>(
                context = context,
                name = context.getDatabasePath(DATABASE_FILE).absolutePath,
            )
        }
    }
}

internal actual fun localNow(): LocalStamp {
    val now = System.currentTimeMillis()
    return LocalStamp(now, TimeZone.getDefault().getOffset(now) / MILLIS_PER_MINUTE_INT)
}

private const val MILLIS_PER_MINUTE_INT = 60_000
