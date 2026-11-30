package io.github.me7aben.knack.android.coach

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import io.github.me7aben.knack.authoring.AuthoringDraft
import io.github.me7aben.knack.authoring.AuthoringPrompt
import io.github.me7aben.knack.authoring.DraftStepType
import io.github.me7aben.knack.authoring.ProcedureAuthor
import kotlinx.coroutines.CancellationException
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTimedValue

private const val TAG = "BenchmateAuthor"

/**
 * Room for the model's thinking plus a full draft of 8 steps in two languages (both count as output
 * on Gemini 3 models); a looping answer is cut here.
 */
private const val MAX_OUTPUT_TOKENS = 16_384

private val REQUEST_TIMEOUT = 90.seconds

/**
 * A [ProcedureAuthor] on Firebase AI Logic in the cloud: turning a whole manual into a procedure is
 * long-context work, so it always runs on Gemini in the cloud, with a JSON schema so the answer has
 * the draft's shape. The learner's side (the coach) stays on the device.
 */
class FirebaseProcedureAuthor(
    private val modelName: String,
) : ProcedureAuthor {
    // Temperature stays at the model default: Gemini 3 models loop when it is lowered.
    private val model by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig =
                generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = DraftSchema
                    maxOutputTokens = MAX_OUTPUT_TOKENS
                },
            requestOptions = RequestOptions(REQUEST_TIMEOUT.inWholeMilliseconds),
        )
    }

    /** One retry: a model answer cut by the token limit, or a slow call, usually works the second time. */
    override suspend fun draft(manual: String): AuthoringDraft =
        try {
            attempt(manual)
        } catch (e: CancellationException) {
            throw e
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            Log.w(TAG, "first attempt failed (${e::class.simpleName}: ${e.message}), retrying")
            attempt(manual)
        }

    private suspend fun attempt(manual: String): AuthoringDraft {
        val (response, took) = measureTimedValue { model.generateContent(AuthoringPrompt.build(manual)) }
        val text = requireNotNull(response.text) { "the model returned no text" }
        Log.i(TAG, "draft from $modelName in ${took.inWholeMilliseconds} ms, ${text.length} chars")
        Log.d(TAG, "raw draft: $text")
        return AuthoringDraft.parse(text)
    }

    private companion object {
        val Text: Schema = Schema.obj(mapOf("en" to Schema.string(), "es" to Schema.string()))

        val Step: Schema =
            Schema.obj(
                properties =
                    mapOf(
                        "type" to Schema.enumeration(DraftStepType.all),
                        "instruction" to Text,
                        "critical" to Schema.boolean(),
                        "hint" to Text,
                        "items" to Schema.array(Text),
                        "min" to Schema.double(),
                        "max" to Schema.double(),
                        "target" to Schema.double(),
                        "tolerance" to Schema.double(),
                        "unit" to Schema.string(),
                        "holdSeconds" to Schema.double(),
                    ),
                optionalProperties =
                    listOf(
                        "hint",
                        "items",
                        "min",
                        "max",
                        "target",
                        "tolerance",
                        "unit",
                        "holdSeconds",
                    ),
            )

        val DraftSchema: Schema =
            Schema.obj(
                mapOf(
                    "title" to Text,
                    "summary" to Text,
                    "steps" to Schema.array(Step),
                ),
            )
    }
}
