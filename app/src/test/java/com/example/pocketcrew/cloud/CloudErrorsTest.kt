package com.example.pocketcrew.cloud

import com.google.firebase.ai.type.APINotConfiguredException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class CloudErrorsTest {
    @Test
    fun `no network`() {
        val error = RuntimeException("Something went wrong", IOException("Unable to resolve host"))

        assertEquals(OFFLINE_MESSAGE, cloudErrorMessage(error))
    }

    @Test
    fun `quota is used up`() {
        assertEquals(QUOTA_MESSAGE, cloudErrorMessage(firebase<QuotaExceededException>("Quota")))
    }

    @Test
    fun `app is not attested`() {
        val error = firebase<ServerException>("Firebase App Check token is invalid.")

        assertEquals(ATTESTATION_MESSAGE, cloudErrorMessage(error))
    }

    @Test
    fun `ai logic is not set up`() {
        assertEquals(SETUP_MESSAGE, cloudErrorMessage(firebase<ServiceDisabledException>("Disabled")))
        assertEquals(SETUP_MESSAGE, cloudErrorMessage(firebase<APINotConfiguredException>("Missing")))
    }

    @Test
    fun `anything else keeps its own text`() {
        assertEquals("The request failed: boom", cloudErrorMessage(IllegalStateException("boom")))
    }

    /** Firebase does not let apps create its exceptions, so the test uses reflection. */
    private inline fun <reified T : Throwable> firebase(message: String): T {
        val constructor =
            T::class.java.declaredConstructors
                .filter { it.parameterTypes.firstOrNull() == String::class.java }
                .minBy { it.parameterCount }
        constructor.isAccessible = true
        val arguments =
            constructor.parameterTypes.map { type ->
                when (type) {
                    String::class.java -> message
                    List::class.java -> emptyList<Any>()
                    else -> null
                }
            }
        return constructor.newInstance(*arguments.toTypedArray()) as T
    }
}
