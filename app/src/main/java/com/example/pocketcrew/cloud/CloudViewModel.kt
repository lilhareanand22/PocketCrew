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
import com.google.adk.kt.runners.InMemoryRunner
import com.google.adk.kt.types.Content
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

private const val USER_ID = "user"
private const val SESSION_ID = "cloud_assistant"

@HiltViewModel
class CloudViewModel
    @Inject
    constructor(
        cloudConfig: CloudConfig,
        private val cloudModel: CloudModel,
        private val networkMonitor: NetworkMonitor,
        private val taskStore: TaskStore,
    ) : ViewModel() {
        /** The cloud services this build can use. The user can switch when there are two. */
        val providers: List<CloudProvider> =
            listOfNotNull(
                CloudProvider.FIREBASE.takeIf { cloudConfig.isConfigured },
                CloudProvider.OPENAI.takeIf { cloudConfig.hasOpenAiKey },
            )

        private val _provider = MutableStateFlow(providers.firstOrNull() ?: CloudProvider.FIREBASE)
        val provider: StateFlow<CloudProvider> = _provider.asStateFlow()

        // Lazy, because Firebase cannot create the model when the app is not set up.
        private var runner: InMemoryRunner? = null

        private val _state =
            MutableStateFlow(
                ChatUiState(
                    unavailable =
                        if (providers.isNotEmpty()) {
                            null
                        } else {
                            "The cloud is not set up. Add google-services.json and rebuild."
                        },
                ),
            )
        val state: StateFlow<ChatUiState> = _state.asStateFlow()

        private val approvals = Approvals(taskStore)

        private var lastRequest: Content? = null
        private var toolRan = false
        private var replied = false

        /** Where a step ran, as the trace shows it. */
        private val backend: String get() = "Cloud (${_provider.value.label})"

        /** Changes the cloud service. This starts a new chat, because each model has its own history. */
        fun selectProvider(provider: CloudProvider) {
            if (provider == _provider.value || provider !in providers || _state.value.isWorking) return
            _provider.value = provider
            runner = null
            lastRequest = null
            approvals.clear()
            _state.update { ChatUiState(unavailable = it.unavailable) }
        }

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
            if (approvals.isEmpty) return
            val reply = approvals.answer(confirmed)
            showNextApproval()
            reply?.let(::run)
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
            _state.update { it.copy(isWorking = true, error = null) }

            viewModelScope.launch {
                try {
                    if (!networkMonitor.isOnline.first()) {
                        fail(OFFLINE_MESSAGE)
                    } else {
                        currentRunner().runAsync(USER_ID, SESSION_ID, newMessage = request).collect(::onEvent)
                        // The model can finish without any text. Say so instead of staying silent.
                        val silent = !replied && approvals.isEmpty && _state.value.error == null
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

        /** The runner of the chosen provider. It holds the chat history. */
        private fun currentRunner(): InMemoryRunner =
            runner ?: InMemoryRunner(
                cloudAgent(cloudModel.create(_provider.value), taskStore),
                appName = "pocket_crew",
            ).also { runner = it }

        /**
         * Handles one event from the agent. Adds it to the trace, then picks up errors,
         * approval requests, tool results and reply text.
         */
        private fun onEvent(event: Event) {
            _state.update { it.copy(trace = it.trace + event.toTraceRows(backend)) }

            val error = event.errorMessage ?: event.errorCode
            if (error != null) {
                _state.update { it.copy(error = "The request failed: $error") }
                return
            }

            approvals.add(event)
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
            val row = TraceRow(TraceKind.ERROR, "task_assistant", backend, message)
            approvals.clear()
            _state.update { it.copy(error = message, trace = it.trace + row) }
        }

        /** Puts the first waiting question on screen, or clears it if there is none. */
        private fun showNextApproval() {
            _state.update { it.copy(approvalQuestion = approvals.question) }
        }
    }

/** Wraps plain text as a user message that ADK understands. */
private fun userText(text: String) = Content.fromText(Role.USER, text)
