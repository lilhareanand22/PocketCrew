package com.example.pocketcrew.cloud

import com.google.adk.firebase.models.Firebase
import com.google.adk.kt.models.Model
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.type.GenerativeBackend

/** Creates the model of a cloud provider. Tests replace it with a fake. */
fun interface CloudModel {
    fun create(provider: CloudProvider): Model
}

/** The real models. */
fun cloudModels() =
    CloudModel { provider ->
        when (provider) {
            CloudProvider.FIREBASE -> firebaseModel()
            CloudProvider.OPENAI -> openAiModel()
        }
    }

/** Gemini through Firebase AI, on the Gemini Developer API free tier. */
private fun firebaseModel() =
    Firebase.create(
        "gemini-4-hydrogen",
        FirebaseAI.getInstance(FirebaseApp.getInstance(), GenerativeBackend.googleAI()),
    )
