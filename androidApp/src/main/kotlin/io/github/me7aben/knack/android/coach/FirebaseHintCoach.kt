package io.github.me7aben.knack.android.coach

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.InferenceMode
import com.google.firebase.ai.InferenceSource
import com.google.firebase.ai.OnDeviceConfig
import com.google.firebase.ai.OnDeviceModelOption
import com.google.firebase.ai.OnDeviceModelStatus
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PublicPreviewAPI
import io.github.me7aben.knack.authoring.ShortWriter
import io.github.me7aben.knack.coach.CoachHint
import io.github.me7aben.knack.coach.CoachPrompt
import io.github.me7aben.knack.coach.HintCoach
import io.github.me7aben.knack.coach.HintSource
import io.github.me7aben.knack.coach.MistakeFacts
import kotlinx.coroutines.CancellationException
import kotlin.time.measureTimedValue

private const val TAG = "BenchmateCoach"

/** Short answers only: the guard drops anything longer than a few lines anyway. */
private const val MAX_OUTPUT_TOKENS = 96

/** On-device statuses worth waiting for: the model is there, can be fetched or is on its way. */
@OptIn(PublicPreviewAPI::class)
private val OnDeviceUsable =
    setOf(OnDeviceModelStatus.AVAILABLE, OnDeviceModelStatus.DOWNLOADABLE, OnDeviceModelStatus.DOWNLOADING)

/**
 * A [HintCoach] on Firebase AI Logic in hybrid mode: Gemini Nano on the phone when it is there, so the
 * learner's mistakes never leave the device and it works offline in a workshop; Gemini in the cloud
 * otherwise. [prepare] picks Gemini Nano 4 (the preview model) when the device has it, else the stable
 * Nano, and starts the download when the model can be fetched. On a device with no on-device model it
 * prefers the cloud, so each hint does not first wait for a model that is not there.
 */
@OptIn(PublicPreviewAPI::class)
class FirebaseHintCoach(
    private val cloudModel: String,
) : HintCoach,
    ShortWriter {
    private var option: OnDeviceModelOption = OnDeviceModelOption.PREVIEW
    private var mode: InferenceMode = InferenceMode.PREFER_ON_DEVICE
    private val models = mutableMapOf<Pair<OnDeviceModelOption, InferenceMode>, GenerativeModel>()

    private fun model(
        option: OnDeviceModelOption,
        mode: InferenceMode = InferenceMode.PREFER_ON_DEVICE,
    ): GenerativeModel =
        models.getOrPut(option to mode) {
            Firebase
                .ai(backend = GenerativeBackend.googleAI())
                .generativeModel(
                    modelName = cloudModel,
                    onDeviceConfig =
                        OnDeviceConfig(
                            mode = mode,
                            maxOutputTokens = MAX_OUTPUT_TOKENS,
                            modelOption = option,
                        ),
                )
        }

    /** Chooses the on-device model and warms it up; downloads it first when the device can fetch it. */
    suspend fun prepare() {
        for (candidate in listOf(OnDeviceModelOption.PREVIEW, OnDeviceModelOption.STABLE)) {
            val extension = model(candidate).onDeviceExtension ?: continue
            val status = safely { extension.checkStatus() }
            Log.i(TAG, "on-device $candidate: $status")
            if (status in OnDeviceUsable) {
                // Hints go to this model from now on; while it is still downloading, prefer-on-device
                // answers from the cloud, and the first hint after the download runs on the phone.
                option = candidate
                if (status != OnDeviceModelStatus.AVAILABLE) {
                    // Starts the download, or follows the one already running (e.g. begun by an earlier launch).
                    safely { extension.download().collect { Log.i(TAG, "download $candidate: $it") } }
                }
                safely { extension.warmUp() }
                return
            }
        }
        mode = InferenceMode.PREFER_IN_CLOUD
    }

    override suspend fun hint(facts: MistakeFacts): CoachHint? = write(CoachPrompt.build(facts))

    /** One short text, on the device when the model is there; also used by the authoring polish pass. */
    override suspend fun write(prompt: String): CoachHint? {
        val (response, took) =
            measureTimedValue { safely { model(option, mode).generateContent(prompt) } }
        if (response == null) return null
        val source =
            if (response.inferenceSource ==
                InferenceSource.ON_DEVICE
            ) {
                HintSource.OnDevice
            } else {
                HintSource.Cloud
            }
        Log.i(TAG, "$source ($option, $mode) in ${took.inWholeMilliseconds} ms")
        Log.d(TAG, "raw hint: ${response.text}")
        return response.text?.let { CoachHint(it, source) }
    }

    private suspend fun <T> safely(block: suspend () -> T): T? =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            Log.w(TAG, "${e::class.simpleName}: ${e.message}")
            null
        }
}
