package io.github.me7aben.knack.live

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp

internal actual fun liveHttpClient(): HttpClient = HttpClient(OkHttp) { installLiveWebSockets() }
