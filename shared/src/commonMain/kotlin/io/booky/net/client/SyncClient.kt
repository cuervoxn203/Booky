package io.booky.net.client

import io.booky.manager.LibraryManager
import io.booky.net.mergeProgress
import io.booky.net.BookProgress
import io.booky.net.server.PairRequest
import io.booky.util.toProgress
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json

class SyncClient(private val library: LibraryManager) {
    private val client = HttpClient(CIO) {
        expectSuccess = true
        install(ContentNegotiation) { json() }
        install(HttpTimeout) { connectTimeoutMillis = 3000 } // don't hang on a dead IP
    }

    // pairCode looks like "192.168.1.5:8080-482913"
    suspend fun pair(pairCode: String, myIp: String, myPort: Int, myDeviceId: String): Peer? {
        // split code
        val parts = pairCode.trim().split("-")
        if (parts.size != 2) return null // wrong format
        val (address, secret) = parts

        // split port
        val addr = address.split(":")
        if (addr.size != 2) return null
        val ip = addr[0]
        val port = addr[1].toIntOrNull() ?: return null

        return try {
            val response = client.post("http://$ip:$port/pair") {
                contentType(ContentType.Application.Json)
                setBody(PairRequest(secret, myIp, myPort, myDeviceId))
            }
            if (response.status == HttpStatusCode.OK) Peer(ip, port, secret) else null
        } catch (e: Exception) {
            println(e)
            null
        }
    }

    // true = synced, false = couldn't reach the other device
    suspend fun sync(peer: Peer): Boolean {
        val url = "http://${peer.ip}:${peer.port}/progress"
        return try {
            // update myself if the other device is ahead
            val remote: List<BookProgress> = client.get(url) {
                header("X-Pair-Code", peer.secret)
            }.body()
            mergeProgress(library, remote)

            // let the other device update itself from mine
            client.post(url) {
                header("X-Pair-Code", peer.secret)
                contentType(ContentType.Application.Json)
                setBody(library.items.map { it.toProgress() })
            }
            true
        } catch (e: Exception) {
            println(e)
            false
        }
    }


    suspend fun isOnline(peer: Peer): Boolean = try {
        client.get("http://${peer.ip}:${peer.port}/ping") {
            header("X-Pair-Code", peer.secret)
        }
        true
    } catch (e: Exception) {
        println(e)
        false
    }
}