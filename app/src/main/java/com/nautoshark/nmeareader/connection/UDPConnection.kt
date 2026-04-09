package com.nautoshark.nmeareader.connection

import com.nautoshark.nmeareader.model.ConnectionConfig
import com.nautoshark.nmeareader.model.ConnectionError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.UUID
import kotlin.coroutines.coroutineContext

class UDPConnection(private val config: ConnectionConfig) : DataConnection {
    override val id: String = UUID.randomUUID().toString()
    @Volatile
    private var socket: DatagramSocket? = null

    override fun connect(): Flow<String> = flow {
        if (config.port <= 0 || config.port > 65535) {
            throw ConnectionError.InvalidConfiguration("Invalid port: ${config.port}")
        }

        val sock = DatagramSocket(config.port, InetAddress.getByName("0.0.0.0"))
        sock.reuseAddress = true
        sock.soTimeout = 500
        socket = sock

        try {
            val buffer = ByteArray(65536)

            while (coroutineContext.isActive && !sock.isClosed) {
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    sock.receive(packet)

                    val text = String(packet.data, 0, packet.length, Charsets.US_ASCII)
                    val lines = text.split("\n", "\r\n", "\r")
                    for (line in lines) {
                        val trimmed = line.trim()
                        if (trimmed.isNotEmpty()) {
                            emit(trimmed)
                        }
                    }
                } catch (_: java.net.SocketTimeoutException) {
                    // Timeout allows checking for cancellation
                }
            }
        } catch (e: Exception) {
            if (coroutineContext.isActive) {
                throw ConnectionError.ConnectionFailed(e.message ?: "UDP connection failed")
            }
        } finally {
            try { sock.close() } catch (_: Exception) {}
        }
    }.flowOn(Dispatchers.IO)

    override fun disconnect() {
        try {
            socket?.close()
        } catch (_: Exception) {}
        socket = null
    }
}
