package com.example.pocketcrew.trace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TracePanel(
    rows: List<TraceRow>,
    onClose: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onClose) {
        Text("Agent Trace", Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleLarge)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (rows.isEmpty()) item { Text("No steps yet.") }
            items(rows) { row ->
                Column {
                    Text(
                        "${row.kind.label} · ${row.agent} · ${row.backend}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(row.detail, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
