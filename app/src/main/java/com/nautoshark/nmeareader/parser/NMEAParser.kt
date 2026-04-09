package com.nautoshark.nmeareader.parser

import com.nautoshark.nmeareader.model.NMEAMessage
import com.nautoshark.nmeareader.model.NMEAProtocolType

object NMEAParser {

    fun parse(rawLine: String, sequenceNumber: Long): NMEAMessage {
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) {
            return makeRawMessage(trimmed, sequenceNumber)
        }

        return if (trimmed.startsWith("$") || trimmed.startsWith("!")) {
            parseNMEA0183(trimmed, sequenceNumber)
        } else {
            makeRawMessage(trimmed, sequenceNumber)
        }
    }

    private fun parseNMEA0183(line: String, sequenceNumber: Long): NMEAMessage {
        val checksumValid = validateChecksum(line)

        // Skip leading $ or !
        val content = line.substring(1)

        // Find first comma to isolate address field
        val commaIndex = content.indexOf(',')
        val addressField = if (commaIndex >= 0) content.substring(0, commaIndex) else content

        // Remove checksum portion
        val starIndex = addressField.indexOf('*')
        val cleanAddress = if (starIndex >= 0) addressField.substring(0, starIndex) else addressField

        val talkerId: String
        val sentenceType: String

        when {
            cleanAddress.startsWith("P") -> {
                talkerId = "P"
                sentenceType = cleanAddress.drop(1).take(3)
            }
            cleanAddress.length >= 5 -> {
                talkerId = cleanAddress.take(2)
                sentenceType = cleanAddress.drop(2).take(3)
            }
            cleanAddress.length >= 3 -> {
                talkerId = cleanAddress.take(2)
                sentenceType = cleanAddress.drop(2)
            }
            else -> {
                talkerId = cleanAddress
                sentenceType = "UNK"
            }
        }

        return NMEAMessage(
            rawText = line,
            protocolType = NMEAProtocolType.NMEA0183,
            sentenceType = sentenceType,
            talkerId = talkerId,
            isChecksumValid = checksumValid,
            sequenceNumber = sequenceNumber
        )
    }

    fun validateChecksum(line: String): Boolean? {
        val starIndex = line.lastIndexOf('*')
        if (starIndex < 0) return null

        val hexString = line.substring(starIndex + 1).take(2)
        if (hexString.length != 2) return null

        val declared = hexString.toIntOrNull(16) ?: return null

        // XOR all bytes between the start character ($ or !) and *
        val checksumContent = line.substring(1, starIndex)
        val computed = checksumContent.fold(0) { acc, c -> acc xor c.code } and 0xFF

        return computed == declared
    }

    private fun makeRawMessage(line: String, sequenceNumber: Long): NMEAMessage {
        return NMEAMessage(
            rawText = line,
            protocolType = NMEAProtocolType.UNKNOWN,
            sentenceType = "RAW",
            sequenceNumber = sequenceNumber
        )
    }
}
