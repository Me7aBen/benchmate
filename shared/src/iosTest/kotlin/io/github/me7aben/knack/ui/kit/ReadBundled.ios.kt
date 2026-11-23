package io.github.me7aben.knack.ui.kit

import io.github.me7aben.knack.resources.Res

actual suspend fun readBundled(path: String): ByteArray = Res.readBytes(path)
