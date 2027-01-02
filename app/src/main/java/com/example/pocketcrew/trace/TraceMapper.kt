package com.example.pocketcrew.trace

import com.google.adk.kt.events.Event
import com.google.adk.kt.types.FunctionCall

/** The trace rows for one ADK event. */
fun Event.toTraceRows(backend: String): List<TraceRow> {
    val error = errorMessage ?: errorCode
    return when {
        error != null -> listOf(TraceRow(TraceKind.ERROR, author, backend, error))

        // Partial events repeat in the final event.
        partial -> emptyList()

        else -> contentRows(backend)
    }
}

private fun Event.contentRows(backend: String): List<TraceRow> {
    fun row(
        kind: TraceKind,
        detail: String,
    ) = TraceRow(kind, author, backend, detail)

    val text = contentText()
    val reply = if (text.isBlank()) emptyList() else listOf(row(TraceKind.AGENT, text))
    val calls =
        functionCalls().map { call ->
            // ADK's own call that asks the app to get the user's approval.
            if (call.name == FunctionCall.REQUEST_CONFIRMATION_FUNCTION_CALL_NAME) {
                row(TraceKind.AGENT, "Asked the user for approval")
            } else {
                row(TraceKind.TOOL_CALL, "${call.name} ${call.args}")
            }
        }
    val results = functionResponses().map { row(TraceKind.TOOL_RESULT, "${it.name} ${it.response}") }
    return reply + calls + results
}
