package com.example.pocketcrew.home

import com.example.pocketcrew.gemma.GemmaModelFile
import com.example.pocketcrew.ondevice.NanoStatus

fun CloudStatus.message(): String =
    when (this) {
        CloudStatus.CHECKING -> {
            "Checking…"
        }

        CloudStatus.READY -> {
            "Ready"
        }

        CloudStatus.OFFLINE -> {
            "Offline. Connect to the internet to use cloud features."
        }

        CloudStatus.NOT_SET_UP -> {
            "Not set up. Add google-services.json and rebuild. " +
                "On-device features still work."
        }
    }

fun NanoStatus.message(): String =
    when (this) {
        NanoStatus.CHECKING -> "Checking…"
        NanoStatus.READY -> "Ready"
        NanoStatus.DOWNLOADABLE -> "Supported, but not downloaded. Gemma is used until you download it."
        NanoStatus.DOWNLOADING -> "Downloading. Gemma is used until it is ready."
        NanoStatus.NOT_SUPPORTED -> "Not supported on this phone. Gemma will be used instead."
        NanoStatus.UNKNOWN -> "Status could not be read. Gemma will be used instead."
    }

fun GemmaStatus.message(): String =
    when (this) {
        GemmaStatus.DOWNLOADED -> {
            "Downloaded"
        }

        GemmaStatus.NOT_DOWNLOADED -> {
            "Not downloaded. The download is ${GemmaModelFile.DOWNLOAD_SIZE_LABEL}."
        }
    }
