package com.nautoshark.nmeareader.export

import com.nautoshark.nmeareader.model.NMEAMessage
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TextExporter {

    fun export(messages: List<NMEAMessage>): String {
        val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())
        val exportDate = SimpleDateFormat("MMM d, yyyy h:mm:ss a", Locale.getDefault()).format(Date())

        val lines = mutableListOf<String>()
        lines.add("NMEA Reader Export")
        lines.add("Exported: $exportDate")
        lines.add("Messages: ${messages.size}")
        lines.add("-".repeat(100))
        lines.add("")

        for (message in messages) {
            val timestamp = timeFormat.format(message.timestamp)
            val proto = message.protocolType.displayName
            val ck = when (message.isChecksumValid) {
                true -> "OK"
                false -> "FAIL"
                null -> "--"
            }
            lines.add("[$timestamp] [$proto] [${message.talkerId}${message.sentenceType}] [$ck] ${message.rawText}")
        }

        return lines.joinToString("\n")
    }

    fun exportToStream(messages: List<NMEAMessage>, outputStream: OutputStream) {
        outputStream.write(export(messages).toByteArray(Charsets.UTF_8))
    }
}
