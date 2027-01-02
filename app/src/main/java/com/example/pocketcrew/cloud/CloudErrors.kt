package com.example.pocketcrew.cloud

import com.google.firebase.ai.type.APINotConfiguredException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ServiceDisabledException
import java.io.IOException

const val OFFLINE_MESSAGE = "The cloud needs a connection. Connect to the internet and try again."
const val QUOTA_MESSAGE = "The free quota is used up. Wait a while, then try again."
const val ATTESTATION_MESSAGE =
    "This build is not registered. Add its App Check token in the Firebase console."
const val SETUP_MESSAGE = "AI Logic is not set up in the Firebase project."
const val EMPTY_REPLY_MESSAGE = "The assistant sent an empty reply."

/** Turns a failed cloud request into a message the user can act on. */
fun cloudErrorMessage(error: Throwable): String {
    val causes = generateSequence(error) { it.cause }.toList()
    openAiErrorMessage(causes)?.let { return it }
    return when {
        causes.any { it is QuotaExceededException } -> QUOTA_MESSAGE
        causes.any { it.mentionsAppCheck() } -> ATTESTATION_MESSAGE
        causes.any { it is ServiceDisabledException || it is APINotConfiguredException } -> SETUP_MESSAGE
        causes.any { it is IOException } -> OFFLINE_MESSAGE
        else -> "The request failed: ${error.message ?: error.javaClass.simpleName}"
    }
}

private fun Throwable.mentionsAppCheck() = message.orEmpty().contains("App Check", ignoreCase = true)
