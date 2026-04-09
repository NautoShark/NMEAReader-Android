package com.nautoshark.nmeareader.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nautoshark.nmeareader.manager.NMEAStreamViewModel
import com.nautoshark.nmeareader.model.ConnectionType

@Composable
fun ConnectionSetupPanel(viewModel: NMEAStreamViewModel) {
    val selectedType by viewModel.selectedConnectionType.collectAsState()
    val host by viewModel.host.collectAsState()
    val port by viewModel.port.collectAsState()
    val isReceiving by viewModel.isReceiving.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text(
            text = "Connection",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Connection type selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ConnectionType.entries.forEach { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { viewModel.updateConnectionType(type) },
                    label = { Text(type.displayName) },
                    enabled = !isReceiving,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedType) {
            ConnectionType.TCP -> {
                OutlinedTextField(
                    value = host,
                    onValueChange = { viewModel.updateHost(it) },
                    label = { Text("Host / IP Address") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isReceiving,
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = port,
                    onValueChange = { viewModel.updatePort(it) },
                    label = { Text("Port") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isReceiving,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
            ConnectionType.UDP -> {
                OutlinedTextField(
                    value = port,
                    onValueChange = { viewModel.updatePort(it) },
                    label = { Text("Listen Port") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isReceiving,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Listens for NMEA data broadcast on the specified UDP port",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
