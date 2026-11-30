package io.github.me7aben.knack.android.probe

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.Firebase
import com.google.firebase.ai.DownloadStatus
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.InferenceMode
import com.google.firebase.ai.OnDeviceConfig
import com.google.firebase.ai.OnDeviceModelOption
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PublicPreviewAPI
import io.github.me7aben.knack.android.BuildConfig
import io.github.me7aben.knack.android.coach.FirebaseSetup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.time.measureTimedValue

private const val TAG = "KnackProbe"

private const val SAMPLE_PROMPT =
    "You coach a trainee crimping an RJ45 cable (T568B). They placed the wires in this order: " +
        "orange-white, orange, green-white, blue, blue-white, green, brown-white, brown. " +
        "Wrong positions: 4 and 6. Write one short hint (max 25 words) that points to the mistake " +
        "without giving the full answer."

/** Checks Firebase AI Logic hybrid inference (Gemini Nano on the phone, Gemini in the cloud) on a real device. */
@OptIn(PublicPreviewAPI::class)
class HybridProbeActivity : ComponentActivity() {
    private val log = mutableStateListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ready = initFirebase()
        setContent {
            MaterialTheme {
                val scope = rememberCoroutineScope()
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Cloud model: ${BuildConfig.CLOUD_MODEL}")
                    if (ready) {
                        Actions(
                            scope,
                        )
                    } else {
                        Text("Firebase settings missing: see KNACK_FIREBASE_* in local.properties")
                    }
                    log.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }

    @Composable
    private fun Actions(scope: CoroutineScope) {
        OnDeviceModelOption
            .run { listOf("STABLE" to STABLE, "PREVIEW" to PREVIEW, "PREVIEW_FAST" to PREVIEW_FAST) }
            .forEach { (name, option) ->
                Button(onClick = { scope.launch { status(name, option) } }) { Text("Status $name") }
                Button(onClick = { scope.launch { download(name, option) } }) { Text("Download $name") }
                Button(onClick = { scope.launch { ask(name, option, InferenceMode.PREFER_ON_DEVICE) } }) {
                    Text("Hint, prefer on-device ($name)")
                }
            }
        Button(onClick = { scope.launch { ask("cloud", OnDeviceModelOption.STABLE, InferenceMode.ONLY_IN_CLOUD) } }) {
            Text("Hint, cloud only")
        }
    }

    private fun initFirebase(): Boolean = FirebaseSetup.start(this)

    private fun model(
        option: OnDeviceModelOption,
        mode: InferenceMode,
    ): GenerativeModel =
        Firebase
            .ai(backend = GenerativeBackend.googleAI())
            .generativeModel(
                modelName = BuildConfig.CLOUD_MODEL,
                onDeviceConfig = OnDeviceConfig(mode = mode, maxOutputTokens = 64, modelOption = option),
            )

    private suspend fun status(
        name: String,
        option: OnDeviceModelOption,
    ) = record("status $name") {
        val extension = model(option, InferenceMode.PREFER_ON_DEVICE).onDeviceExtension
        if (extension == null) "no on-device extension" else "${extension.checkStatus()} (${extension.getModelName()})"
    }

    private suspend fun download(
        name: String,
        option: OnDeviceModelOption,
    ) = record("download $name") {
        val extension = model(option, InferenceMode.PREFER_ON_DEVICE).onDeviceExtension ?: return@record "no extension"
        var last = "no events"
        extension.download().collect { event ->
            last =
                when (event) {
                    is DownloadStatus.DownloadInProgress -> "in progress, ${event.totalBytesDownloaded} bytes"
                    is DownloadStatus.DownloadFailed -> "failed: ${event.exception.message}"
                    else -> event.toString()
                }
            Log.i(TAG, "download $name: $last")
        }
        last
    }

    private suspend fun ask(
        name: String,
        option: OnDeviceModelOption,
        mode: InferenceMode,
    ) = record("hint $name $mode") {
        val (response, took) = measureTimedValue { model(option, mode).generateContent(SAMPLE_PROMPT) }
        "${response.inferenceSource} in ${took.inWholeMilliseconds} ms: ${response.text?.trim()}"
    }

    private suspend fun record(
        label: String,
        block: suspend () -> String,
    ) {
        val line =
            try {
                "$label → ${block()}"
            } catch (e: Exception) {
                "$label ✗ ${e::class.simpleName}: ${e.message}"
            }
        Log.i(TAG, line)
        log.add(0, line)
    }
}
