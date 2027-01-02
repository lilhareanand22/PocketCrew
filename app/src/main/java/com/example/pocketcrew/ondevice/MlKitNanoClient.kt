package com.example.pocketcrew.ondevice

import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MlKitNanoClient(
    private val model: GenerativeModel = Generation.getClient(),
) : NanoClient {
    override suspend fun status(): NanoStatus =
        try {
            when (model.checkStatus()) {
                FeatureStatus.AVAILABLE -> NanoStatus.READY
                FeatureStatus.DOWNLOADABLE -> NanoStatus.DOWNLOADABLE
                FeatureStatus.DOWNLOADING -> NanoStatus.DOWNLOADING
                else -> NanoStatus.NOT_SUPPORTED
            }
        } catch (e: CancellationException) {
            throw e
        } catch (expected: Exception) {
            NanoStatus.UNKNOWN
        }

    override fun download(): Flow<Unit> =
        model.download().map { status ->
            if (status is DownloadStatus.DownloadFailed) throw status.e
        }
}
