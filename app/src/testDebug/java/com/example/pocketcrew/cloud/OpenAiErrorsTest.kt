package com.example.pocketcrew.cloud

import com.google.adk.kt.models.openai.ChatCompletionsApiException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.HttpURLConnection.HTTP_INTERNAL_ERROR
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED

private const val TOO_MANY_REQUESTS = 429

/** In testDebug, because only debug builds have OpenAI. */
class OpenAiErrorsTest {
    @Test
    fun aWrongKeySaysWhereToFixIt() {
        assertTrue("OPENAI_API_KEY" in cloudErrorMessage(openAiError(HTTP_UNAUTHORIZED)))
    }

    @Test
    fun aMissingModelIsNamed() {
        assertTrue("cannot use the model" in cloudErrorMessage(openAiError(HTTP_NOT_FOUND)))
    }

    @Test
    fun noCreditPointsToBilling() {
        assertTrue("billing" in cloudErrorMessage(openAiError(TOO_MANY_REQUESTS)))
    }

    @Test
    fun otherCodesKeepTheLibrarysText() {
        assertTrue("boom" in cloudErrorMessage(openAiError(HTTP_INTERNAL_ERROR)))
    }

    @Test
    fun noNetworkIsStillOffline() {
        val error = openAiError(status = null, cause = IOException("Unable to resolve host"))

        assertEquals(OFFLINE_MESSAGE, cloudErrorMessage(error))
    }

    /** ADK does not let apps create this exception, so the test uses reflection. */
    private fun openAiError(
        status: Int?,
        cause: Throwable? = null,
    ): Throwable {
        val constructor =
            ChatCompletionsApiException::class.java.declaredConstructors.single {
                it.parameterTypes.size == 3
            }
        constructor.isAccessible = true
        return constructor.newInstance("boom", cause, status) as Throwable
    }
}
