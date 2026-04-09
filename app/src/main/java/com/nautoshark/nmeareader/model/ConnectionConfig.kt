package com.nautoshark.nmeareader.model

enum class ConnectionType(val displayName: String) {
    TCP("TCP/IP"),
    UDP("UDP")
}

enum class BaudRate(val value: Int) {
    B4800(4800),
    B9600(9600),
    B19200(19200),
    B38400(38400),
    B57600(57600),
    B115200(115200);

    val displayName: String get() = value.toString()
}

data class ConnectionConfig(
    val connectionType: ConnectionType,
    val host: String,
    val port: Int,
    val baudRate: BaudRate = BaudRate.B4800
)

sealed class ConnectionStatus {
    data object Disconnected : ConnectionStatus()
    data object Connecting : ConnectionStatus()
    data object Connected : ConnectionStatus()
    data class Error(val message: String) : ConnectionStatus()
    data class Reconnecting(val attempt: Int) : ConnectionStatus()

    val isActive: Boolean
        get() = this is Connected || this is Connecting || this is Reconnecting
}

sealed class ConnectionError : Exception() {
    data class ConnectionFailed(override val message: String) : ConnectionError()
    data class Disconnected(override val message: String) : ConnectionError()
    data class ReadError(override val message: String) : ConnectionError()
    data object Timeout : ConnectionError() {
        private fun readResolve(): Any = Timeout
        override val message: String get() = "Connection timed out"
    }
    data class InvalidConfiguration(override val message: String) : ConnectionError()
}
