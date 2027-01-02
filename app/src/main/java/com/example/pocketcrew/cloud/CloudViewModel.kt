package com.example.pocketcrew.cloud

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pocketcrew.data.CloudConfig
import com.example.pocketcrew.data.NetworkMonitor
import com.example.pocketcrew.data.TaskStore
import com.example.pocketcrew.trace.TraceKind
import com.example.pocketcrew.trace.TraceRow
import com.example.pocketcrew.trace.toTraceRows
import com.example.pocketcrew.ui.chat.ChatMessage
import com.example.pocketcrew.ui.chat.ChatUiState
import com.google.adk.kt.events.Event
import com.google.adk.kt.events.ToolConfirmation
import com.google.adk.kt.runners.InMemoryRunner
import com.google.adk.kt.types.Content
import com.google.adk.kt.types.FunctionCall
import com.google.adk.kt.types.FunctionResponse
import com.google.adk.kt.types.Part
import com.google.adk.kt.types.Role
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CloudViewModel
    @Inject
    constructor(
        cloudConfig: CloudConfig,
        cloudModel: CloudModel,
        private val networkMonitor: NetworkMonitor,
        private val taskStore: TaskStore,
    ) : ViewModel() {
        // Lazy, because Firebase cannot create the model when the app is not set up.
        private val runner by lazy {
            InMemoryRunner(cloudAgent(cloudModel.create(), taskStore), appName = "pocket_crew")
        }

        private val _state =
            MutableStateFlow(
                ChatUiState(
                    unavailable =
                        if (cloudConfig.isConfigured) {
                            null
                        } else {
                            "The cloud is not set up. Add google-services.json and rebuild."
                        },
                ),
            )
        val state: StateFlow<ChatUiState> = _state.asStateFlow()

        /** Approval requests from the current turn, and the user's answers so far. */
        private val approvals = ArrayDeque<FunctionCall>()
        private val answers = mutableListOf<Part>()

        private var lastRequest: Content? = null
        private var toolRan = false
        private var replied = false

        /** Shows the user's message in the chat and sends it to the agent. */
        fun send(text: String) {
            if (text.isBlank() || !_state.value.canSend) return
            _state.update { it.copy(messages = it.messages + ChatMessage(fromUser = true, text.trim())) }
            run(userText(text.trim()))
        }

        /** Runs the last request again, after an error. */
        fun retry() {
            val request = lastRequest ?: return
            if (!_state.value.canSend) return
            // Sending the same message after a tool has run could make the agent run it again.
            run(if (toolRan) userText("Continue. Do not repeat tool calls that already ran.") else request)
        }

        /** The user said yes to the question on screen. */
        fun approve() = answerApproval(confirmed = true)

        /** The user said no to the question on screen. */
        fun decline() = answerApproval(confirmed = false)

        /**
         * Saves one answer. Then asks the next question, or, if none are left,
         * sends all the answers back to the agent.
         */
        private fun answerApproval(confirmed: Boolean) {
            val request = approvals.removeFirstOrNull() ?: return
            answers +=
                Part(
                    functionResponse =
                        FunctionResponse(
                            name = FunctionCall.REQUEST_CONFIRMATION_FUNCTION_CALL_NAME,
                            id = request.id,
                            response = mapOf(ToolConfirmation.CONFIRMED_KEY to confirmed),
                        ),
                )
            if (approvals.isNotEmpty()) {
                showNextApproval()
            } else {
                // ADK expects all the answers of a turn in one message.
                _state.update { it.copy(approvalQuestion = null) }
                run(Content(role = Role.USER, parts = answers.toList()))
            }
        }

        /**
         * Runs one turn of the agent: checks the network, collects the agent's events,
         * and turns any failure into a message for the user.
         */
        private fun run(request: Content) {
            lastRequest = request
            toolRan = false
            replied = false
            approvals.clear()
            answers.clear()
            _state.update { it.copy(isWorking = true, error = null) }

            viewModelScope.launch {
                try {
                    if (!networkMonitor.isOnline.first()) {
                        fail(OFFLINE_MESSAGE)
                    } else {
                        runner.runAsync(USER_ID, SESSION_ID, newMessage = request).collect(::onEvent)
                        // The model can finish without any text. Say so instead of staying silent.
                        val silent = !replied && approvals.isEmpty() && _state.value.error == null
                        if (silent) fail(EMPTY_REPLY_MESSAGE)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (expected: Exception) {
                    fail(cloudErrorMessage(expected))
                }
                _state.update { it.copy(isWorking = false) }
                showNextApproval()
            }
        }

        /**
         * Handles one event from the agent. Adds it to the trace, then picks up errors,
         * approval requests, tool results and reply text.
         */
        private fun onEvent(event: Event) {
            _state.update { it.copy(trace = it.trace + event.toTraceRows(BACKEND)) }

            val error = event.errorMessage ?: event.errorCode
            if (error != null) {
                _state.update { it.copy(error = "The request failed: $error") }
                return
            }

            approvals +=
                event
                    .functionCalls()
                    .filter { it.name == FunctionCall.REQUEST_CONFIRMATION_FUNCTION_CALL_NAME }
            // A tool that is still waiting for approval has not run yet.
            if (event.functionResponses().isNotEmpty() && event.actions.requestedToolConfirmations.isEmpty()) {
                toolRan = true
            }

            val text = event.contentText()
            if (!event.partial && text.isNotBlank()) {
                replied = true
                _state.update { it.copy(messages = it.messages + ChatMessage(fromUser = false, text)) }
            }
        }

        /** Shows an error, adds it to the trace and drops any waiting approvals. */
        private fun fail(message: String) {
            val row = TraceRow(TraceKind.ERROR, "task_assistant", BACKEND, message)
            approvals.clear()
            _state.update { it.copy(error = message, trace = it.trace + row) }
        }

        /** Puts the first waiting question on screen, or clears it if there is none. */
        private fun showNextApproval() {
            val question = approvals.firstOrNull()?.let(::approvalQuestion)
            _state.update { it.copy(approvalQuestion = question) }
        }

        /** Names what will happen, using the tool call that is waiting for approval. */
        private fun approvalQuestion(request: FunctionCall): String {
            // ADK keeps the names of these two keys private.
            val call = request.args["originalFunctionCall"] as? Map<*, *>
            val id = ((call?.get("args") as? Map<*, *>)?.get("id") as? Number)?.toInt()
            val task = id?.let(taskStore::find)
            return if (task != null) "Delete the task \"${task.title}\"?" else "Delete the task with id $id?"
        }

        /** Wraps plain text as a user message that ADK understands. */
        private fun userText(text: String) = Content.fromText(Role.USER, text)

        private companion object {
            const val BACKEND = "Cloud"
            const val USER_ID = "user"
            const val SESSION_ID = "cloud_assistant"
        }
    }
