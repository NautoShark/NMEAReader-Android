package com.nautoshark.nmeareader.model

import java.util.UUID
import java.util.Date

enum class NMEAProtocolType(val displayName: String) {
    NMEA0183("0183"),
    NMEA2000("2000"),
    UNKNOWN("Unknown")
}

data class NMEAMessage(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Date = Date(),
    val rawText: String,
    val protocolType: NMEAProtocolType,
    val sentenceType: String,
    val talkerId: String = "",
    val isChecksumValid: Boolean? = null,
    val sequenceNumber: Long
)
