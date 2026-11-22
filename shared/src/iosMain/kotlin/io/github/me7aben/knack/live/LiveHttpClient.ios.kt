package io.github.me7aben.knack.live

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin

internal actual fun liveHttpClient(): HttpClient = HttpClient(Darwin) { installLiveWebSockets() }
