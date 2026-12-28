package com.example.pocketcrew.trace

import com.google.adk.kt.events.Event
import com.google.adk.kt.types.FunctionCall

/** The trace rows for one ADK event. */
fun Event.toTraceRows(backend: String): List<TraceRow> {
    fun row(kind: TraceKind, detail: String) = TraceRow(kind, author, backend, detail)

    val error = errorMessage ?: errorCode
    if (error != null) return listOf(row(TraceKind.ERROR, error))
    // Partial events repeat in the final event.
    if (partial) return emptyList()

    val text = contentText()
    val reply = if (text.isBlank()) emptyList() else listOf(row(TraceKind.AGENT, text))
    val calls = functionCalls().map { call ->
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
