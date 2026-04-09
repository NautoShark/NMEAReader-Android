package com.nautoshark.nmeareader.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nautoshark.nmeareader.model.NMEAMessage
import java.text.SimpleDateFormat
import java.util.Locale

enum class TextSizeOption(val scale: Float, val label: String) {
    SMALL(1.0f, "Small"),
    MEDIUM(1.25f, "Medium"),
    LARGE(1.5f, "Large"),
    EXTRA_LARGE(1.75f, "Extra Large")
}

@Composable
fun MessageList(
    messages: List<NMEAMessage>,
    textSize: TextSizeOption,
    modifier: Modifier = Modifier
) {
    val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    val baseFontSize = 11.sp * textSize.scale

    if (messages.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.RemoveCircleOutline,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "No Messages",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "Connect to a data source and start receiving to see NMEA messages here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Table header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Time", modifier = Modifier.width((70 * textSize.scale).dp), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            Text("Talker", modifier = Modifier.width((50 * textSize.scale).dp), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            Text("Type", modifier = Modifier.width((50 * textSize.scale).dp), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            Text("CK", modifier = Modifier.width((30 * textSize.scale).dp), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            Text("Sentence", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
        }
        HorizontalDivider()

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(
                items = messages,
                key = { it.id }
            ) { message ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = timeFormat.format(message.timestamp),
                        modifier = Modifier.width((70 * textSize.scale).dp),
                        fontSize = baseFontSize,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = message.talkerId,
                        modifier = Modifier.width((50 * textSize.scale).dp),
                        fontSize = baseFontSize,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                    Text(
                        text = message.sentenceType,
                        modifier = Modifier.width((50 * textSize.scale).dp),
                        fontSize = baseFontSize,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    ChecksumIcon(
                        valid = message.isChecksumValid,
                        modifier = Modifier.width((30 * textSize.scale).dp),
                        size = baseFontSize
                    )
                    Text(
                        text = message.rawText,
                        fontSize = baseFontSize,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ChecksumIcon(valid: Boolean?, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.TextUnit) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when (valid) {
            true -> Icon(
                Icons.Default.CheckCircle,
                contentDescription = "Checksum valid",
                tint = Color(0xFF4CAF50),
                modifier = Modifier.size(size.value.dp)
            )
            false -> Icon(
                Icons.Default.Cancel,
                contentDescription = "Checksum invalid",
                tint = Color.Red,
                modifier = Modifier.size(size.value.dp)
            )
            null -> Icon(
                Icons.Default.RemoveCircleOutline,
                contentDescription = "No checksum",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(size.value.dp)
            )
        }
    }
}
