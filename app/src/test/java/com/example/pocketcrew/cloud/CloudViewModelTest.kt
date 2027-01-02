package com.example.pocketcrew.cloud

import com.example.pocketcrew.data.CloudConfig
import com.example.pocketcrew.data.NetworkMonitor
import com.example.pocketcrew.data.Task
import com.example.pocketcrew.data.TaskStore
import com.example.pocketcrew.trace.TraceKind
import com.google.adk.kt.models.LlmRequest
import com.google.adk.kt.models.LlmResponse
import com.google.adk.kt.models.Model
import com.google.adk.kt.types.Content
import com.google.adk.kt.types.FunctionCall
import com.google.adk.kt.types.Part
import com.google.adk.kt.types.Role
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class CloudViewModelTest {
    private var saved = ""
    private val store = TaskStore(load = { saved }, save = { saved = it })
    private val online = MutableStateFlow(true)
    private val model = FakeModel()

    /** The providers that a model was created for, in order. */
    private val created = mutableListOf<CloudProvider>()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        configured: Boolean = true,
        openAiKey: Boolean = false,
    ) = CloudViewModel(
        CloudConfig(configured, openAiKey),
        { provider ->
            created += provider
            model
        },
        object : NetworkMonitor {
            override val isOnline = online
        },
        store,
    )

    /** Waits until the agent has finished, or stopped to ask for approval. */
    private suspend fun CloudViewModel.settled() = state.first { !it.isWorking }

    @Test
    fun `the assistant adds a task and confirms it`() =
        runTest {
            model.reply(call("addTask", "title" to "Buy milk"))
            model.reply(text("Added."))
            val viewModel = viewModel()

            viewModel.send("Add buy milk")
            val state = viewModel.settled()

            assertEquals(listOf(Task(1, "Buy milk")), store.list())
            assertEquals("Added.", state.messages.last().text)
            assertEquals(
                listOf(TraceKind.TOOL_CALL, TraceKind.TOOL_RESULT, TraceKind.AGENT),
                state.trace.map { it.kind },
            )
        }

    @Test
    fun `approving deletes the named task`() =
        runTest {
            store.add("Buy milk")
            model.reply(call("deleteTask", "id" to 1))
            model.reply(text("Deleted."))
            val viewModel = viewModel()

            viewModel.send("Delete the milk task")
            val asking = viewModel.settled()
            assertEquals("Delete the task \"Buy milk\"?", asking.approvalQuestion)
            assertEquals(1, store.list().size)

            viewModel.approve()
            val state = viewModel.settled()

            assertTrue(store.list().isEmpty())
            assertNull(state.approvalQuestion)
            assertEquals("Deleted.", state.messages.last().text)
        }

    @Test
    fun `declining keeps the task and tells the model`() =
        runTest {
            store.add("Buy milk")
            model.reply(call("deleteTask", "id" to 1))
            model.reply(text("I kept it."))
            val viewModel = viewModel()

            viewModel.send("Delete the milk task")
            viewModel.settled()
            viewModel.decline()
            val state = viewModel.settled()

            assertEquals(1, store.list().size)
            assertEquals("I kept it.", state.messages.last().text)
            assertTrue("rejected" in model.lastResponses().toString())
        }

    @Test
    fun `two deletions are asked one at a time`() =
        runTest {
            store.add("Buy milk")
            store.add("Call Sam")
            model.reply(call("deleteTask", "id" to 1), call("deleteTask", "id" to 2))
            model.reply(text("Done."))
            val viewModel = viewModel()

            viewModel.send("Delete both")
            viewModel.settled()

            // ADK can ask in either order, so answer by the task each question names.
            val asked = mutableSetOf<String>()
            repeat(2) {
                val question = checkNotNull(viewModel.state.value.approvalQuestion)
                asked += question
                if ("Buy milk" in question) viewModel.approve() else viewModel.decline()
            }
            viewModel.settled()

            assertEquals(
                setOf("Delete the task \"Buy milk\"?", "Delete the task \"Call Sam\"?"),
                asked,
            )
            assertEquals(listOf(Task(2, "Call Sam")), store.list())
        }

    @Test
    fun `offline keeps the message and sends nothing until retry`() =
        runTest {
            online.value = false
            model.reply(text("Hello."))
            val viewModel = viewModel()

            viewModel.send("Hi")
            val failed = viewModel.settled()
            assertEquals(OFFLINE_MESSAGE, failed.error)
            assertEquals("Hi", failed.messages.single().text)
            assertTrue(model.requests.isEmpty())

            online.value = true
            viewModel.retry()
            val state = viewModel.settled()

            assertNull(state.error)
            assertEquals("Hello.", state.messages.last().text)
        }

    @Test
    fun `a failed request is shown and not retried by itself`() =
        runTest {
            model.fail(IOException("no route"))
            val viewModel = viewModel()

            viewModel.send("Hi")
            val state = viewModel.settled()

            assertEquals(OFFLINE_MESSAGE, state.error)
            assertEquals(1, model.requests.size)
            assertEquals(TraceKind.ERROR, state.trace.single().kind)
        }

    @Test
    fun `retry after a tool ran does not send the same request again`() =
        runTest {
            model.reply(call("addTask", "title" to "Buy milk"))
            model.fail(IOException("no route"))
            model.reply(text("Added."))
            val viewModel = viewModel()

            viewModel.send("Add buy milk")
            viewModel.settled()
            viewModel.retry()
            viewModel.settled()

            assertEquals(1, store.list().size)
            assertTrue(
                "Do not repeat" in
                    model.requests
                        .last()
                        .contents
                        .last()
                        .text(),
            )
        }

    @Test
    fun `an empty reply is reported`() =
        runTest {
            model.reply()
            val viewModel = viewModel()

            viewModel.send("Hi")

            assertEquals(EMPTY_REPLY_MESSAGE, viewModel.settled().error)
        }

    @Test
    fun `without firebase nothing can be sent`() =
        runTest {
            val viewModel = viewModel(configured = false)

            viewModel.send("Hi")

            assertNotNull(viewModel.state.value.unavailable)
            assertTrue(
                viewModel.state.value.messages
                    .isEmpty(),
            )
        }

    @Test
    fun `openai is offered only when the build has a key`() {
        assertEquals(listOf(CloudProvider.FIREBASE), viewModel().providers)
        assertEquals(CloudProvider.entries, viewModel(openAiKey = true).providers)
    }

    @Test
    fun `openai is used when it is the only provider`() {
        val viewModel = viewModel(configured = false, openAiKey = true)

        assertEquals(CloudProvider.OPENAI, viewModel.provider.value)
        assertNull(viewModel.state.value.unavailable)
    }

    @Test
    fun `switching provider starts a new chat with the other model`() =
        runTest {
            model.reply(text("Hello from Firebase."))
            model.reply(text("Hello from OpenAI."))
            val viewModel = viewModel(openAiKey = true)
            viewModel.send("Hi")
            viewModel.settled()

            viewModel.selectProvider(CloudProvider.OPENAI)
            assertTrue(
                viewModel.state.value.messages
                    .isEmpty(),
            )
            viewModel.send("Hi again")
            val state = viewModel.settled()

            assertEquals(listOf(CloudProvider.FIREBASE, CloudProvider.OPENAI), created)
            assertEquals("Hello from OpenAI.", state.messages.last().text)
            // The new model does not get the old chat.
            assertEquals(
                1,
                model.requests
                    .last()
                    .contents.size,
            )
            assertEquals("Cloud (OpenAI)", state.trace.single().backend)
        }

    private fun text(text: String) = Part(text = text)

    private var calls = 0

    private fun call(
        name: String,
        vararg args: Pair<String, Any>,
    ) = Part(functionCall = FunctionCall(name = name, args = mapOf(*args), id = "call-${++calls}"))

    /** Gives the prepared answers in order. */
    private class FakeModel : Model {
        override val name = "fake-model"

        val requests = mutableListOf<LlmRequest>()
        private val answers = ArrayDeque<() -> LlmResponse>()

        fun reply(vararg parts: Part) {
            answers.add { LlmResponse(content = Content(role = Role.MODEL, parts = parts.toList())) }
        }

        fun fail(error: Exception) {
            answers.add { throw error }
        }

        fun lastResponses() =
            requests
                .last()
                .contents
                .flatMap { it.parts }
                .mapNotNull { it.functionResponse }

        override fun generateContent(
            request: LlmRequest,
            stream: Boolean,
        ): Flow<LlmResponse> =
            flow {
                requests += request
                emit(answers.removeFirst()())
            }
    }
}
