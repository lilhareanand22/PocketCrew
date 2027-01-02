package com.example.pocketcrew.cloud

/** The cloud services that Cloud Assistant can use. */
enum class CloudProvider(
    val label: String,
) {
    FIREBASE("Firebase"),
    OPENAI("OpenAI"),
}
