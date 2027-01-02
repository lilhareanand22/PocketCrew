package com.example.pocketcrew.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.pocketcrew.ondevice.NanoStatus
import com.example.pocketcrew.ui.Screen
import com.example.pocketcrew.ui.ScreenScaffold

@Composable
fun HomeScreen(
    state: HomeUiState,
    onDownloadNano: () -> Unit,
    onOpen: (Screen) -> Unit,
) {
    ScreenScaffold(title = Screen.HOME.title) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatusCard("Cloud (Firebase AI)", state.cloud.message())
            StatusCard("Gemini Nano", state.nano.message()) {
                if (state.nanoDownloadFailed) Text("The download failed.")
                if (state.nano == NanoStatus.DOWNLOADABLE) {
                    Button(onClick = onDownloadNano) { Text("Download Nano") }
                }
            }
            StatusCard("Gemma", state.gemma.message())

            Screen.entries.filter { it != Screen.HOME }.forEach { screen ->
                OutlinedButton(onClick = { onOpen(screen) }, modifier = Modifier.fillMaxWidth()) {
                    Text(screen.title)
                }
            }
        }
    }
}

@Composable
private fun StatusCard(
    title: String,
    message: String,
    action: @Composable () -> Unit = {},
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(message, style = MaterialTheme.typography.bodyMedium)
            action()
        }
    }
}
