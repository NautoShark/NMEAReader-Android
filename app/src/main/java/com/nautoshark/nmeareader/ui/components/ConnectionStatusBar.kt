package com.nautoshark.nmeareader.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nautoshark.nmeareader.manager.NMEAStreamViewModel
import com.nautoshark.nmeareader.model.ConnectionStatus

@Composable
fun ConnectionStatusBar(viewModel: NMEAStreamViewModel) {
    val connectionStatus by viewModel.connectionStatus.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val activeFilters by viewModel.activeFilters.collectAsState()

    val filteredCount = viewModel.filteredMessages.size

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Status dot
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(statusColor(connectionStatus))
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = statusText(connectionStatus),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1
        )

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = "${messages.size} messages",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (activeFilters.isNotEmpty()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "($filteredCount shown)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun statusColor(status: ConnectionStatus): Color {
    return when (status) {
        is ConnectionStatus.Disconnected -> Color.Gray
        is ConnectionStatus.Connecting -> Color.Yellow
        is ConnectionStatus.Connected -> Color(0xFF4CAF50)
        is ConnectionStatus.Error -> Color.Red
        is ConnectionStatus.Reconnecting -> Color(0xFFFF9800)
    }
}

private fun statusText(status: ConnectionStatus): String {
    return when (status) {
        is ConnectionStatus.Disconnected -> "Disconnected"
        is ConnectionStatus.Connecting -> "Connecting..."
        is ConnectionStatus.Connected -> "Connected"
        is ConnectionStatus.Error -> "Error: ${status.message}"
        is ConnectionStatus.Reconnecting -> "Reconnecting (attempt ${status.attempt})..."
    }
}
