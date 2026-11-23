package io.github.me7aben.knack.ui.kit

import java.io.File

/**
 * Host tests have no Android context, which the Compose resource reader needs, so they read the
 * same file straight from the module's sources (Gradle runs them from the module directory).
 */
actual suspend fun readBundled(path: String): ByteArray = File("src/commonMain/composeResources/$path").readBytes()
