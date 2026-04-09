package com.nautoshark.nmeareader.connection

import com.nautoshark.nmeareader.model.ConnectionConfig
import com.nautoshark.nmeareader.model.ConnectionError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID
import kotlin.coroutines.coroutineContext

class TCPConnection(private val config: ConnectionConfig) : DataConnection {
    override val id: String = UUID.randomUUID().toString()
    @Volatile
    private var socket: Socket? = null

    override fun connect(): Flow<String> = flow {
        if (config.port <= 0 || config.port > 65535) {
            throw ConnectionError.InvalidConfiguration("Invalid port: ${config.port}")
        }

        val sock = Socket()
        socket = sock

        try {
            sock.connect(InetSocketAddress(config.host, config.port), 10_000)
            sock.soTimeout = 0

            val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.US_ASCII))

            while (coroutineContext.isActive && !sock.isClosed) {
                val line = reader.readLine() ?: break
                val trimmed = line.trim()
                if (trimmed.isNotEmpty()) {
                    emit(trimmed)
                }
            }
        } catch (e: Exception) {
            if (coroutineContext.isActive) {
                throw ConnectionError.ConnectionFailed(e.message ?: "TCP connection failed")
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
