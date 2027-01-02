package com.example.pocketcrew.trace

enum class TraceKind(
    val label: String,
) {
    AGENT("Agent"),
    TOOL_CALL("Tool call"),
    TOOL_RESULT("Tool result"),
    ERROR("Error"),
}

/** One step of a run. [backend] says where it ran, for example "Cloud". */
data class TraceRow(
    val kind: TraceKind,
    val agent: String,
    val backend: String,
    val detail: String,
)
