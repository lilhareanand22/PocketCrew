package com.example.pocketcrew.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pocketcrew.data.CloudConfig
import com.example.pocketcrew.data.NetworkMonitor
import com.example.pocketcrew.gemma.GemmaModelFile
import com.example.pocketcrew.ondevice.NanoClient
import com.example.pocketcrew.ondevice.NanoStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel
    @Inject
    constructor(
        cloudConfig: CloudConfig,
        networkMonitor: NetworkMonitor,
        private val nanoClient: NanoClient,
        private val gemmaModelFile: GemmaModelFile,
    ) : ViewModel() {
        private val _state =
            MutableStateFlow(
                HomeUiState(cloud = if (cloudConfig.isConfigured) CloudStatus.CHECKING else CloudStatus.NOT_SET_UP),
            )
        val state: StateFlow<HomeUiState> = _state.asStateFlow()

        private var nanoJob: Job? = null

        init {
            if (cloudConfig.isConfigured) {
                viewModelScope.launch {
                    networkMonitor.isOnline.collect { online ->
                        val cloud = if (online) CloudStatus.READY else CloudStatus.OFFLINE
                        _state.update { it.copy(cloud = cloud) }
                    }
                }
            }
        }

        /** Reads the on-device statuses again. Called each time Home comes to the front. */
        fun refresh() {
            val gemma = if (gemmaModelFile.isDownloaded()) GemmaStatus.DOWNLOADED else GemmaStatus.NOT_DOWNLOADED
            _state.update { it.copy(gemma = gemma) }

            if (nanoJob?.isActive == true) return
            nanoJob =
                viewModelScope.launch {
                    // Nano can finish downloading while Home is open, so keep asking until it does.
                    while (readNanoStatus() == NanoStatus.DOWNLOADING) delay(STATUS_POLL_MILLIS)
                }
        }

        fun downloadNano() {
            nanoJob?.cancel()
            nanoJob =
                viewModelScope.launch {
                    _state.update { it.copy(nano = NanoStatus.DOWNLOADING, nanoDownloadFailed = false) }
                    try {
                        nanoClient.download().collect {}
                    } catch (e: CancellationException) {
                        throw e
                    } catch (expected: Exception) {
                        _state.update { it.copy(nanoDownloadFailed = true) }
                    }
                    readNanoStatus()
                }
        }

        private suspend fun readNanoStatus(): NanoStatus {
            val nano = nanoClient.status()
            _state.update { it.copy(nano = nano) }
            return nano
        }

        private companion object {
            const val STATUS_POLL_MILLIS = 5_000L
        }
    }
