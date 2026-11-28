package io.booky.manager

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.booky.net.client.Peer
import io.booky.net.client.SyncClient
import io.booky.net.server.SyncServer

class NetworkManager (
    libraryManager: LibraryManager
){
    var peer by mutableStateOf<Peer?>(null)
    val client : SyncClient = SyncClient(libraryManager)
    val server : SyncServer = SyncServer(libraryManager) { newPeer -> peer = newPeer }
}