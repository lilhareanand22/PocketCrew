package com.example.pocketcrew.data

/** Which cloud services this build can use. */
data class CloudConfig(
    /** Whether the app was built with a Firebase project. */
    val isConfigured: Boolean,
    /** Whether the app was built with an OpenAI key. Only debug builds can be. */
    val hasOpenAiKey: Boolean = false,
)
