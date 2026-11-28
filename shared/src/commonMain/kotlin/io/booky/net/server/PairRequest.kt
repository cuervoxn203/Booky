package io.booky.net.server

import kotlinx.serialization.Serializable

@Serializable
data class PairRequest(val code: String, val ip: String, val port: Int, val deviceId: String)
