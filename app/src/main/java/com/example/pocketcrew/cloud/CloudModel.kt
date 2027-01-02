package com.example.pocketcrew.cloud

import com.google.adk.firebase.models.Firebase
import com.google.adk.kt.models.Model
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.type.GenerativeBackend

/** Creates the cloud model. Tests replace it with a fake. */
fun interface CloudModel {
    fun create(): Model
}

/** Gemini through Firebase AI, on the Gemini Developer API free tier. */
fun firebaseCloudModel() =
    CloudModel {
        Firebase.create(
            "gemini-4-hydrogen",
            FirebaseAI.getInstance(FirebaseApp.getInstance(), GenerativeBackend.googleAI()),
        )
    }
