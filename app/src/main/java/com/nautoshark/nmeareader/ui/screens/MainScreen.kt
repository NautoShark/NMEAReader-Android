package com.nautoshark.nmeareader.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nautoshark.nmeareader.export.PDFExporter
import com.nautoshark.nmeareader.export.TextExporter
import com.nautoshark.nmeareader.manager.NMEAStreamViewModel
import com.nautoshark.nmeareader.ui.components.*
import com.nautoshark.nmeareader.ui.theme.AppearanceMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: NMEAStreamViewModel) {
    val isReceiving by viewModel.isReceiving.collectAsState()
    val connectionStatus by viewModel.connectionStatus.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val activeFilters by viewModel.activeFilters.collectAsState()

    var appearanceMode by remember { mutableStateOf(AppearanceMode.SYSTEM) }
    var textSize by remember { mutableStateOf(TextSizeOption.SMALL) }
    var showDrawer by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }
    var showTextSizeMenu by remember { mutableStateOf(false) }
    var showThemeMenu by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val filteredMessages = remember(messages, activeFilters) {
        if (activeFilters.isEmpty()) messages else messages.filter { it.sentenceType in activeFilters }
    }

    // SAF launchers for export
    val textExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        uri?.let {
            scope.launch(Dispatchers.IO) {
                context.contentResolver.openOutputStream(it)?.use { os ->
                    TextExporter.exportToStream(filteredMessages, os)
                }
            }
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        uri?.let {
            scope.launch(Dispatchers.IO) {
                context.contentResolver.openOutputStream(it)?.use { os ->
                    PDFExporter.exportToStream(filteredMessages, os)
                }
            }
        }
    }

    // Pass appearance mode up to the theme wrapper
    val onAppearanceChange: (AppearanceMode) -> Unit = { appearanceMode = it }

    // Drawer for sidebar (connection setup + filters)
    if (showDrawer) {
        ModalBottomSheet(
            onDismissRequest = { showDrawer = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 32.dp)
            ) {
                ConnectionSetupPanel(viewModel)
                HorizontalDivider()
                Box(modifier = Modifier.heightIn(max = 400.dp)) {
                    FilterPanel(viewModel)
                }
            }
        }
    }

    com.nautoshark.nmeareader.ui.theme.NMEAReaderTheme(appearanceMode = appearanceMode) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("NMEA Reader", maxLines = 1) },
                    navigationIcon = {
                        IconButton(onClick = { showDrawer = true }) {
                            Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Settings")
                        }
                    },
                    actions = {
                        // Start button
                        IconButton(
                            onClick = { viewModel.start() },
                            enabled = !isReceiving && viewModel.canStart
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Start")
                        }

                        // Stop button
                        IconButton(
                            onClick = { viewModel.stop() },
                            enabled = isReceiving
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "Stop")
                        }

                        // Clear button
                        IconButton(
                            onClick = { viewModel.clearMessages() },
                            enabled = messages.isNotEmpty()
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Clear")
                        }

                        // Overflow menu for text size, theme, export
                        var showOverflowMenu by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { showOverflowMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "More")
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                // Text size submenu
                                Text(
                                    "Text Size",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                                TextSizeOption.entries.forEach { size ->
                                    DropdownMenuItem(
                                        text = {
                                            Row {
                                                Text(size.label)
                                                if (size == textSize) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        },
                                        onClick = {
                                            textSize = size
                                            showOverflowMenu = false
                                        }
                                    )
                                }

                                HorizontalDivider()

                                // Theme options
                                Text(
                                    "Theme",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                                AppearanceMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = { Text(mode.displayName) },
                                        leadingIcon = {
                                            Icon(
                                                when (mode) {
                                                    AppearanceMode.SYSTEM -> Icons.Default.BrightnessAuto
                                                    AppearanceMode.LIGHT -> Icons.Default.LightMode
                                                    AppearanceMode.DARK -> Icons.Default.DarkMode
                                                },
                                                contentDescription = null
                                            )
                                        },
                                        onClick = {
                                            appearanceMode = mode
                                            showOverflowMenu = false
                                        }
                                    )
                                }

                                HorizontalDivider()

                                // Export options
                                DropdownMenuItem(
                                    text = { Text("Export as Text...") },
                                    enabled = filteredMessages.isNotEmpty(),
                                    onClick = {
                                        showOverflowMenu = false
                                        textExportLauncher.launch("nmea_export.txt")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export as PDF...") },
                                    enabled = filteredMessages.isNotEmpty(),
                                    onClick = {
                                        showOverflowMenu = false
                                        pdfExportLauncher.launch("nmea_export.pdf")
                                    }
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                ConnectionStatusBar(viewModel)
            }
        ) { padding ->
            MessageList(
                messages = filteredMessages,
                textSize = textSize,
                modifier = Modifier.padding(padding)
            )
        }
    }
}
