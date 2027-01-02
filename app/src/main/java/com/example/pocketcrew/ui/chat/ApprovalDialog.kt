package com.example.pocketcrew.ui.chat

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

@Composable
fun ApprovalDialog(
    question: String,
    onApprove: () -> Unit,
    onDecline: () -> Unit,
) {
    AlertDialog(
        // Closing the dialog any other way keeps the data, so it counts as a decline.
        onDismissRequest = onDecline,
        title = { Text("Approval needed") },
        text = { Text(question) },
        confirmButton = { TextButton(onClick = onApprove) { Text("Approve") } },
        dismissButton = { TextButton(onClick = onDecline) { Text("Decline") } },
    )
}
