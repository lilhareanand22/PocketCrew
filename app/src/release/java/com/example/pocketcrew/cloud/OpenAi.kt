package com.example.pocketcrew.cloud

import com.google.adk.kt.models.Model

// Release builds have no OpenAI: anyone who has an app can read a key that is packed inside it.

/** Always false in release builds. */
val hasOpenAiKey: Boolean get() = false

/** Never called, because release builds do not offer OpenAI. */
fun openAiModel(): Model = error("OpenAI is only in debug builds.")

/** Release builds never get errors from OpenAI, so this stand-in always returns null. */
@Suppress("UnusedParameter", "FunctionOnlyReturningConstant")
fun openAiErrorMessage(causes: List<Throwable>): String? = null
