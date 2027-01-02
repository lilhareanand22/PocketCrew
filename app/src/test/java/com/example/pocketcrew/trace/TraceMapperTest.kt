package com.example.pocketcrew.trace

import com.google.adk.kt.events.Event
import com.google.adk.kt.types.Content
import com.google.adk.kt.types.FunctionCall
import com.google.adk.kt.types.FunctionResponse
import com.google.adk.kt.types.Part
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TraceMapperTest {
    private fun event(
        part: Part,
        partial: Boolean = false,
    ) = Event(author = "helper", content = Content(parts = listOf(part)), partial = partial)

    private fun row(
        kind: TraceKind,
        detail: String,
    ) = TraceRow(kind, "helper", "Cloud", detail)

    @Test
    fun `agent reply`() {
        assertEquals(
            listOf(row(TraceKind.AGENT, "Hello")),
            event(Part(text = "Hello")).toTraceRows("Cloud"),
        )
    }

    @Test
    fun `tool call shows its name and input`() {
        val call = FunctionCall(name = "addTask", args = mapOf("title" to "Milk"))

        assertEquals(
            listOf(row(TraceKind.TOOL_CALL, "addTask {title=Milk}")),
            event(Part(functionCall = call)).toTraceRows("Cloud"),
        )
    }

    @Test
    fun `tool result shows its name and result`() {
        val response = FunctionResponse(name = "addTask", response = mapOf("id" to 1))

        assertEquals(
            listOf(row(TraceKind.TOOL_RESULT, "addTask {id=1}")),
            event(Part(functionResponse = response)).toTraceRows("Cloud"),
        )
    }

    @Test
    fun `error`() {
        val event = Event(author = "helper", errorCode = "SAFETY", errorMessage = "Blocked")

        assertEquals(listOf(row(TraceKind.ERROR, "Blocked")), event.toTraceRows("Cloud"))
    }

    @Test
    fun `partial text is skipped`() {
        assertTrue(event(Part(text = "Hel"), partial = true).toTraceRows("Cloud").isEmpty())
    }
}
