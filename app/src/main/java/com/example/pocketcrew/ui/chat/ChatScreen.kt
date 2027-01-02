package com.example.pocketcrew.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pocketcrew.trace.TracePanel
import com.example.pocketcrew.ui.ScreenScaffold
import com.example.pocketcrew.ui.theme.PocketCrewTheme

/** The chat screen shared by every mode that talks to an agent. */
@Composable
fun ChatScreen(
    title: String,
    state: ChatUiState,
    onSend: (String) -> Unit,
    onRetry: () -> Unit,
    onApprove: () -> Unit,
    onDecline: () -> Unit,
    onBack: () -> Unit,
    /** Extra controls that one mode shows above the messages. */
    header: @Composable () -> Unit = {},
) {
    var showTrace by rememberSaveable { mutableStateOf(false) }

    ScreenScaffold(
        title = title,
        onBack = onBack,
        actions = { TextButton(onClick = { showTrace = true }) { Text("Trace") } },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .imePadding()
                    .padding(horizontal = 16.dp),
        ) {
            header()
            Messages(state, onRetry, Modifier.weight(1f))
            MessageInput(enabled = state.canSend, onSend = onSend)
        }
    }

    if (showTrace) TracePanel(state.trace, onClose = { showTrace = false })
    state.approvalQuestion?.let {
        ApprovalDialog(it, onApprove, onDecline)
    }
}

@Composable
private fun Messages(
    state: ChatUiState,
    onRetry: () -> Unit,
    modifier: Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.messages.size, state.isWorking, state.error) {
        val count = listState.layoutInfo.totalItemsCount
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(state.messages) { MessageBubble(it) }
        if (state.isWorking) item { Text("Working…") }
        state.unavailable?.let { item { Text(it) } }
        state.error?.let { error ->
            item {
                Text(error, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onRetry) { Text("Try again") }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (message.fromUser) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Card(
            colors =
                CardDefaults.cardColors(
                    containerColor = if (message.fromUser) colors.primaryContainer else colors.surfaceVariant,
                ),
        ) {
            Text(message.text, Modifier.padding(12.dp))
        }
    }
}

@Composable
private fun MessageInput(
    enabled: Boolean,
    onSend: (String) -> Unit,
) {
    var draft by rememberSaveable { mutableStateOf("") }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            modifier = Modifier.weight(1f),
            placeholder = { Text("Message") },
            maxLines = 4,
        )
        Button(
            onClick = {
                onSend(draft)
                draft = ""
            },
            enabled = enabled && draft.isNotBlank(),
        ) {
            Text("Send")
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MessagesPreview() {
    PocketCrewTheme {
        Messages(
            state =
                ChatUiState(
                    messages =
                        listOf(
                            ChatMessage(fromUser = true, text = "What's on the crew schedule today?"),
                            ChatMessage(
                                fromUser = false,
                                text = "Three sessions are planned: standup, design review, and retro.",
                            ),
                        ),
                    isWorking = true,
                    error = "Something went wrong.",
                ),
            onRetry = {},
            modifier = Modifier,
        )
    }
}
