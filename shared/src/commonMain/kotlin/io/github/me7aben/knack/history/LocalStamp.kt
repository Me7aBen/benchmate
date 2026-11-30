package io.github.me7aben.knack.history

/** A moment on the wall clock and the device's offset from UTC then, enough to know the local day. */
data class LocalStamp(
    val epochMillis: Long,
    val utcOffsetMinutes: Int,
) {
    /** Days since 1970-01-01 in the device's local time. */
    val localDay: Long
        get() = (epochMillis + utcOffsetMinutes * MILLIS_PER_MINUTE).floorDiv(MILLIS_PER_DAY)

    companion object {
        const val MILLIS_PER_MINUTE = 60_000L
        const val MILLIS_PER_DAY = 86_400_000L
    }
}

/** Now, on this device's clock and time zone. */
internal expect fun localNow(): LocalStamp
