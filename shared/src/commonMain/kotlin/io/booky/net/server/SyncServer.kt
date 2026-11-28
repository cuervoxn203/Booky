package io.booky.net.server

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import io.booky.manager.LibraryManager
import io.booky.net.BookProgress
import io.booky.net.client.Peer
import io.booky.net.mergeProgress
import io.booky.util.toProgress
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing

class SyncServer(
    private val library: LibraryManager,
    private val onPaired: (Peer) -> Unit,
) {
    val deviceId = java.util.UUID.randomUUID().toString()
    var secret = (100000..99999999).random().toString()
    private var server: EmbeddedServer<*, *>? = null
    var port by mutableIntStateOf(0) // 0 = not running
        private set


    private fun isFree(p: Int) =
        try { java.net.ServerSocket(p).use { true } } catch (e: Exception) {
            println(e)
            false
        }


    fun start(): Boolean {
        if (server != null) return true // already running

        val free = (49300..49309).firstOrNull { isFree(it) } ?: return false
        server = embeddedServer(CIO, port = free) {
            install(ContentNegotiation) { json() }
            routing {
                post("/pair") {
                    val req = call.receive<PairRequest>()
                    if (req.deviceId == deviceId) return@post call.respond(HttpStatusCode.Conflict) // that's me
                    if (req.code != secret) return@post call.respond(HttpStatusCode.Unauthorized)
                    onPaired(Peer(req.ip, req.port, secret)) // save the other device's address
                    call.respond(HttpStatusCode.OK)
                }
                get("/progress") {
                    if (!call.isAuthorized()) return@get call.respond(HttpStatusCode.Unauthorized)
                    call.respond(library.items.map { it.toProgress() })
                }
                post("/progress") {
                    if (!call.isAuthorized()) return@post call.respond(HttpStatusCode.Unauthorized)
                    mergeProgress(library, call.receive<List<BookProgress>>())
                    call.respond(HttpStatusCode.OK)
                }
                get("/ping") {
                    if (!call.isAuthorized()) return@get call.respond(HttpStatusCode.Unauthorized)
                    call.respond(HttpStatusCode.OK)
                }
            }
        }.start(wait = false)
        port = free
        return true
    }

    fun stop() {
        server?.stop()
        server = null
        port = 0
    }

    private fun ApplicationCall.isAuthorized() = request.headers["X-Pair-Code"] == secret

}
