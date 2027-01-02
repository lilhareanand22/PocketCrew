package com.example.pocketcrew.cloud

import com.example.pocketcrew.data.TaskStore
import com.google.adk.kt.events.Event
import com.google.adk.kt.events.ToolConfirmation
import com.google.adk.kt.types.Content
import com.google.adk.kt.types.FunctionCall
import com.google.adk.kt.types.FunctionResponse
import com.google.adk.kt.types.Part
import com.google.adk.kt.types.Role

/** Approval requests from the current turn, and the user's answers so far. */
class Approvals(
    private val taskStore: TaskStore,
) {
    private val waiting = ArrayDeque<FunctionCall>()
    private val answers = mutableListOf<Part>()

    val isEmpty: Boolean get() = waiting.isEmpty()

    /** The question to show now, or null when nothing is waiting. */
    val question: String? get() = waiting.firstOrNull()?.let(::questionFor)

    /** Picks up the approval requests in an event. */
    fun add(event: Event) {
        waiting +=
            event
                .functionCalls()
                .filter { it.name == FunctionCall.REQUEST_CONFIRMATION_FUNCTION_CALL_NAME }
    }

    /**
     * Saves the answer to the question on screen. Returns the message for the agent once
     * every question has an answer, and null before that.
     */
    fun answer(confirmed: Boolean): Content? {
        val request = waiting.removeFirstOrNull() ?: return null
        answers +=
            Part(
                functionResponse =
                    FunctionResponse(
                        name = FunctionCall.REQUEST_CONFIRMATION_FUNCTION_CALL_NAME,
                        id = request.id,
                        response = mapOf(ToolConfirmation.CONFIRMED_KEY to confirmed),
                    ),
            )
        // ADK expects all the answers of a turn in one message.
        return if (waiting.isEmpty()) Content(role = Role.USER, parts = answers.toList()) else null
    }

    fun clear() {
        waiting.clear()
        answers.clear()
    }

    /** Names what will happen, using the tool call that is waiting for approval. */
    private fun questionFor(request: FunctionCall): String {
        // ADK keeps the names of these two keys private.
        val call = request.args["originalFunctionCall"] as? Map<*, *>
        val id = ((call?.get("args") as? Map<*, *>)?.get("id") as? Number)?.toInt()
        val task = id?.let(taskStore::find)
        return if (task != null) "Delete the task \"${task.title}\"?" else "Delete the task with id $id?"
    }
}
