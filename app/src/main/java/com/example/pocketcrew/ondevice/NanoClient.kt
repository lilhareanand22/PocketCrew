package com.example.pocketcrew.ondevice

import kotlinx.coroutines.flow.Flow

enum class NanoStatus { CHECKING, READY, DOWNLOADABLE, DOWNLOADING, NOT_SUPPORTED, UNKNOWN }

/** The parts of ML Kit's Gemini Nano that the app needs, so tests can replace them. */
interface NanoClient {
    suspend fun status(): NanoStatus

    /** Downloads Nano. The flow ends when the download is done and throws if it fails. */
    fun download(): Flow<Unit>
}
