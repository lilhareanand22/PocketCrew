package com.example.pocketcrew.home

import com.example.pocketcrew.ondevice.NanoStatus

enum class CloudStatus { CHECKING, READY, OFFLINE, NOT_SET_UP }

enum class GemmaStatus { DOWNLOADED, NOT_DOWNLOADED }

data class HomeUiState(
    val cloud: CloudStatus = CloudStatus.CHECKING,
    val nano: NanoStatus = NanoStatus.CHECKING,
    val gemma: GemmaStatus = GemmaStatus.NOT_DOWNLOADED,
    val nanoDownloadFailed: Boolean = false,
)
