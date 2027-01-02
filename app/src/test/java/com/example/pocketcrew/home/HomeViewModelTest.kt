package com.example.pocketcrew.home

import com.example.pocketcrew.data.CloudConfig
import com.example.pocketcrew.data.NetworkMonitor
import com.example.pocketcrew.gemma.GemmaModelFile
import com.example.pocketcrew.ondevice.NanoClient
import com.example.pocketcrew.ondevice.NanoStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val online = MutableStateFlow(true)
    private val nano = FakeNanoClient()

    @get:Rule
    val folder = TemporaryFolder()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(configured: Boolean = true) =
        HomeViewModel(
            CloudConfig(configured),
            object : NetworkMonitor {
                override val isOnline = online
            },
            nano,
            GemmaModelFile(folder.root),
        )

    private fun test(block: suspend TestScope.() -> Unit) = runTest(dispatcher) { block() }

    @Test
    fun `cloud follows the network`() =
        test {
            val viewModel = viewModel()
            advanceUntilIdle()
            assertEquals(CloudStatus.READY, viewModel.state.value.cloud)

            online.value = false
            advanceUntilIdle()
            assertEquals(CloudStatus.OFFLINE, viewModel.state.value.cloud)
        }

    @Test
    fun `cloud without configuration stays not set up`() =
        test {
            val viewModel = viewModel(configured = false)
            advanceUntilIdle()
            assertEquals(CloudStatus.NOT_SET_UP, viewModel.state.value.cloud)
        }

    @Test
    fun `refresh reads gemma again`() =
        test {
            val viewModel = viewModel()
            viewModel.refresh()
            assertEquals(GemmaStatus.NOT_DOWNLOADED, viewModel.state.value.gemma)

            folder.newFile(GemmaModelFile.FILE_NAME)
            viewModel.refresh()
            assertEquals(GemmaStatus.DOWNLOADED, viewModel.state.value.gemma)
        }

    @Test
    fun `refresh never downloads nano`() =
        test {
            nano.current = NanoStatus.DOWNLOADABLE
            val viewModel = viewModel()
            viewModel.refresh()
            advanceUntilIdle()

            assertEquals(NanoStatus.DOWNLOADABLE, viewModel.state.value.nano)
            assertEquals(0, nano.downloads)
        }

    @Test
    fun `a running nano download is followed until it ends`() =
        test {
            nano.current = NanoStatus.DOWNLOADING
            val viewModel = viewModel()
            viewModel.refresh()
            runCurrent()
            assertEquals(NanoStatus.DOWNLOADING, viewModel.state.value.nano)

            nano.current = NanoStatus.READY
            advanceTimeBy(6_000)
            assertEquals(NanoStatus.READY, viewModel.state.value.nano)
        }

    @Test
    fun `download makes nano ready`() =
        test {
            nano.current = NanoStatus.DOWNLOADABLE
            val viewModel = viewModel()
            viewModel.downloadNano()
            advanceUntilIdle()

            assertEquals(1, nano.downloads)
            assertEquals(NanoStatus.READY, viewModel.state.value.nano)
            assertFalse(viewModel.state.value.nanoDownloadFailed)
        }

    @Test
    fun `failed download is shown and can be retried`() =
        test {
            nano.current = NanoStatus.DOWNLOADABLE
            nano.downloadFails = true
            val viewModel = viewModel()
            viewModel.downloadNano()
            advanceUntilIdle()

            assertTrue(viewModel.state.value.nanoDownloadFailed)
            assertEquals(NanoStatus.DOWNLOADABLE, viewModel.state.value.nano)
        }

    private class FakeNanoClient : NanoClient {
        var current = NanoStatus.NOT_SUPPORTED
        var downloadFails = false
        var downloads = 0

        override suspend fun status() = current

        override fun download(): Flow<Unit> =
            flow {
                downloads++
                check(!downloadFails) { "Download failed" }
                current = NanoStatus.READY
                emit(Unit)
            }
    }
}
