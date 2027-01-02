package com.example.pocketcrew.gemma

import java.io.File

/** Where the Gemma model lives on the phone. */
class GemmaModelFile(
    directory: File,
) {
    val file = File(directory, FILE_NAME)

    // A download is written elsewhere and renamed to this name only once it is complete.
    fun isDownloaded(): Boolean = file.isFile

    companion object {
        const val FILE_NAME = "gemma-4-E2B-it.litertlm"
        const val DOWNLOAD_SIZE_LABEL = "2.5 GB"
    }
}
