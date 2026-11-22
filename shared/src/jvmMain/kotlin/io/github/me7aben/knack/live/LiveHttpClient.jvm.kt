package io.github.me7aben.knack.live

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO

internal actual fun liveHttpClient(): HttpClient = HttpClient(CIO) { installLiveWebSockets() }
