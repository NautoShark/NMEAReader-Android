package com.nautoshark.nmeareader.manager

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nautoshark.nmeareader.connection.DataConnection
import com.nautoshark.nmeareader.connection.TCPConnection
import com.nautoshark.nmeareader.connection.UDPConnection
import com.nautoshark.nmeareader.model.*
import com.nautoshark.nmeareader.parser.NMEAParser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NMEAStreamViewModel : ViewModel() {

    private val _messages = MutableStateFlow<List<NMEAMessage>>(emptyList())
    val messages: StateFlow<List<NMEAMessage>> = _messages.asStateFlow()

    private val _receivedSentenceTypes = MutableStateFlow<Set<String>>(emptySet())
    val receivedSentenceTypes: StateFlow<Set<String>> = _receivedSentenceTypes.asStateFlow()

    private val _activeFilters = MutableStateFlow<Set<String>>(emptySet())
    val activeFilters: StateFlow<Set<String>> = _activeFilters.asStateFlow()

    private val _connectionStatus = MutableStateFlow<ConnectionStatus>(ConnectionStatus.Disconnected)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _isReceiving = MutableStateFlow(false)
    val isReceiving: StateFlow<Boolean> = _isReceiving.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    // Connection configuration state
    private val _selectedConnectionType = MutableStateFlow(ConnectionType.TCP)
    val selectedConnectionType: StateFlow<ConnectionType> = _selectedConnectionType.asStateFlow()

    private val _host = MutableStateFlow("192.168.1.1")
    val host: StateFlow<String> = _host.asStateFlow()

    private val _port = MutableStateFlow("10110")
    val port: StateFlow<String> = _port.asStateFlow()

    private var activeConnection: DataConnection? = null
    private var receiveJob: Job? = null
    private var sequenceCounter: Long = 0
    private val reconnectionManager = ReconnectionManager()
    private val maxMessageCount = 50_000

    // Batching
    private val batchBuffer = mutableListOf<NMEAMessage>()
    private var lastFlushTime = System.nanoTime()

    val filteredMessages: List<NMEAMessage>
        get() {
            val filters = _activeFilters.value
            val msgs = _messages.value
            return if (filters.isEmpty()) msgs else msgs.filter { it.sentenceType in filters }
        }

    val canStart: Boolean
        get() = !_isReceiving.value && buildConnectionConfig() != null

    val canStop: Boolean
        get() = _isReceiving.value

    fun updateConnectionType(type: ConnectionType) {
        _selectedConnectionType.value = type
    }

    fun updateHost(host: String) {
        _host.value = host
    }

    fun updatePort(port: String) {
        _port.value = port
    }

    fun start() {
        val config = buildConnectionConfig() ?: return

        val connection: DataConnection = when (config.connectionType) {
            ConnectionType.TCP -> TCPConnection(config)
            ConnectionType.UDP -> UDPConnection(config)
        }

        activeConnection = connection
        _isReceiving.value = true
        _connectionStatus.value = ConnectionStatus.Connecting
        _lastError.value = null
        reconnectionManager.reset()

        receiveJob = viewModelScope.launch {
            receiveLoop(connection, config)
        }
    }

    fun stop() {
        receiveJob?.cancel()
        receiveJob = null
        activeConnection?.disconnect()
        activeConnection = null
        _isReceiving.value = false
        _connectionStatus.value = ConnectionStatus.Disconnected
        reconnectionManager.reset()
    }

    fun disconnect() = stop()

    fun clearMessages() {
        _messages.value = emptyList()
        _receivedSentenceTypes.value = emptySet()
        _activeFilters.value = emptySet()
        sequenceCounter = 0
    }

    fun toggleFilter(sentenceType: String) {
        val current = _activeFilters.value.toMutableSet()
        if (sentenceType in current) {
            current.remove(sentenceType)
        } else {
            current.add(sentenceType)
        }
        _activeFilters.value = current
    }

    fun selectAllFilters() {
        _activeFilters.value = _receivedSentenceTypes.value.toSet()
    }

    fun clearFilters() {
        _activeFilters.value = emptySet()
    }

    private fun buildConnectionConfig(): ConnectionConfig? {
        return when (_selectedConnectionType.value) {
            ConnectionType.TCP -> {
                val h = _host.value
                val p = _port.value.toIntOrNull() ?: return null
                if (h.isEmpty() || p <= 0) return null
                ConnectionConfig(ConnectionType.TCP, h, p)
            }
            ConnectionType.UDP -> {
                val p = _port.value.toIntOrNull() ?: return null
                if (p <= 0) return null
                ConnectionConfig(ConnectionType.UDP, _host.value, p)
            }
        }
    }

    private suspend fun receiveLoop(connection: DataConnection, config: ConnectionConfig) {
        try {
            _connectionStatus.value = ConnectionStatus.Connected
            reconnectionManager.reset()
            batchBuffer.clear()
            lastFlushTime = System.nanoTime()

            connection.connect().collect { line ->
                sequenceCounter++
                val message = NMEAParser.parse(line, sequenceCounter)
                batchBuffer.add(message)

                val types = _receivedSentenceTypes.value.toMutableSet()
                types.add(message.sentenceType)
                _receivedSentenceTypes.value = types

                val now = System.nanoTime()
                val elapsedMs = (now - lastFlushTime) / 1_000_000
                if (elapsedMs >= 100 || batchBuffer.size >= 50) {
                    flushBatch()
                }
            }

            // Stream ended normally
            flushBatch()
            _connectionStatus.value = ConnectionStatus.Disconnected
            attemptReconnect(config)
        } catch (e: Exception) {
            flushBatch()
            if (_isReceiving.value) {
                _lastError.value = e.message
                _connectionStatus.value = ConnectionStatus.Error(e.message ?: "Unknown error")
                attemptReconnect(config)
            }
        }
    }

    private fun flushBatch() {
        if (batchBuffer.isEmpty()) return
        val current = _messages.value.toMutableList()
        current.addAll(0, batchBuffer.reversed())
        if (current.size > maxMessageCount) {
            _messages.value = current.take(maxMessageCount)
        } else {
            _messages.value = current
        }
        batchBuffer.clear()
        lastFlushTime = System.nanoTime()
    }

    private suspend fun attemptReconnect(config: ConnectionConfig) {
        if (!reconnectionManager.shouldReconnect || !_isReceiving.value) {
            _isReceiving.value = false
            _connectionStatus.value = ConnectionStatus.Disconnected
            return
        }

        val attempt = reconnectionManager.nextAttempt()
        _connectionStatus.value = ConnectionStatus.Reconnecting(attempt)
        val delayMs = reconnectionManager.backoffDurationMs(attempt)

        delay(delayMs)

        if (!_isReceiving.value) return

        val newConnection: DataConnection = when (config.connectionType) {
            ConnectionType.TCP -> TCPConnection(config)
            ConnectionType.UDP -> UDPConnection(config)
        }
        activeConnection = newConnection
        receiveLoop(newConnection, config)
    }

    override fun onCleared() {
        super.onCleared()
        stop()
    }
}
