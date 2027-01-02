package com.example.pocketcrew.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PlaceholderScreen(
    screen: Screen,
    onBack: () -> Unit,
) {
    ScreenScaffold(title = screen.title, onBack = onBack) { padding ->
        Text("Coming in a later phase.", Modifier.padding(padding).padding(16.dp))
    }
}
