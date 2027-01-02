package com.example.pocketcrew.ui.chat

import com.example.pocketcrew.trace.TraceRow

data class ChatMessage(
    val fromUser: Boolean,
    val text: String,
)

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isWorking: Boolean = false,
    /** A question the user must approve or decline before the agent goes on. */
    val approvalQuestion: String? = null,
    val error: String? = null,
    /** Why chat is not possible at all. */
    val unavailable: String? = null,
    val trace: List<TraceRow> = emptyList(),
) {
    val canSend: Boolean get() = !isWorking && approvalQuestion == null && unavailable == null
}
