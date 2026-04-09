package com.nautoshark.nmeareader.connection

import kotlinx.coroutines.flow.Flow

interface DataConnection {
    val id: String
    fun connect(): Flow<String>
    fun disconnect()
}
