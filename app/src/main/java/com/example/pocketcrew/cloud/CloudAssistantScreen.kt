package com.example.pocketcrew.cloud

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pocketcrew.ui.chat.ChatScreen

/** The shared chat screen, with a switch between cloud services on top. */
@Composable
fun CloudAssistantScreen(
    title: String,
    viewModel: CloudViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val provider by viewModel.provider.collectAsStateWithLifecycle()

    ChatScreen(
        title = title,
        state = state,
        onSend = viewModel::send,
        onRetry = viewModel::retry,
        onApprove = viewModel::approve,
        onDecline = viewModel::decline,
        onBack = onBack,
        header = {
            if (viewModel.providers.size > 1) {
                ProviderSwitch(
                    providers = viewModel.providers,
                    selected = provider,
                    enabled = !state.isWorking,
                    onSelect = viewModel::selectProvider,
                )
            }
        },
    )
}

@Composable
private fun ProviderSwitch(
    providers: List<CloudProvider>,
    selected: CloudProvider,
    enabled: Boolean,
    onSelect: (CloudProvider) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        providers.forEachIndexed { index, provider ->
            SegmentedButton(
                selected = provider == selected,
                onClick = { onSelect(provider) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = providers.size),
                enabled = enabled,
            ) {
                Text(provider.label)
            }
        }
    }
}
