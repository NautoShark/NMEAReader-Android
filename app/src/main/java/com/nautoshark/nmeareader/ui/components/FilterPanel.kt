package com.nautoshark.nmeareader.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.nautoshark.nmeareader.manager.NMEAStreamViewModel
import com.nautoshark.nmeareader.model.NMEASentenceInfo

@Composable
fun FilterPanel(viewModel: NMEAStreamViewModel) {
    val receivedTypes by viewModel.receivedSentenceTypes.collectAsState()
    val activeFilters by viewModel.activeFilters.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Filter by Type",
                style = MaterialTheme.typography.titleSmall
            )
            if (activeFilters.isNotEmpty()) {
                TextButton(onClick = { viewModel.clearFilters() }) {
                    Text("Clear", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        HorizontalDivider()

        if (receivedTypes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No messages received yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(receivedTypes.sorted()) { type ->
                    FilterRow(
                        type = type,
                        isChecked = type in activeFilters,
                        onToggle = { viewModel.toggleFilter(type) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterRow(type: String, isChecked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = isChecked,
            onCheckedChange = { onToggle() }
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = type,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
            )
            Text(
                text = NMEASentenceInfo.description(type),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
