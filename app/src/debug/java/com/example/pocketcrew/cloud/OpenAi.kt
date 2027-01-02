package com.example.pocketcrew.cloud

import com.example.pocketcrew.BuildConfig
import com.google.adk.kt.models.Model
import com.google.adk.kt.models.openai.ChatCompletions
import com.google.adk.kt.models.openai.ChatCompletionsApiException

// The release source set has a file with the same names, which leaves OpenAI out.

// Tool calls only work here while the model's reasoning effort is "none", and ADK 2.2.0 cannot
// set it. "none" is this model's default. Check that before you change the name.
private const val OPENAI_MODEL = "gpt-5.4-mini"

private const val WRONG_KEY = 401
private const val NO_SUCH_MODEL = 404
private const val TOO_MANY_REQUESTS = 429

/** True when local.properties had an OPENAI_API_KEY at build time. */
val hasOpenAiKey: Boolean get() = BuildConfig.OPENAI_API_KEY.isNotBlank()

/** Creates the OpenAI model. */
fun openAiModel(): Model = ChatCompletions(name = OPENAI_MODEL, apiKey = BuildConfig.OPENAI_API_KEY)

/** A message for an error that OpenAI returned, or null for any other error. */
fun openAiErrorMessage(causes: List<Throwable>): String? {
    val errors = causes.filterIsInstance<ChatCompletionsApiException>()
    return when (errors.firstNotNullOfOrNull { it.statusCode }) {
        WRONG_KEY -> "OpenAI rejected the API key. Check OPENAI_API_KEY in local.properties and rebuild."
        NO_SUCH_MODEL -> "This OpenAI key cannot use the model $OPENAI_MODEL."
        TOO_MANY_REQUESTS -> "OpenAI's limit is reached. Check your credit and billing, then try again."
        else -> null
    }
}
