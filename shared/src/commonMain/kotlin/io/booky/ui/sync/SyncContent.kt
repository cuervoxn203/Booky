package io.booky.ui.sync

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.booky.manager.NetworkManager
import io.booky.net.client.Peer
import io.booky.plainTextClipEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.Inet4Address
import java.net.NetworkInterface
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun SyncContent(networkManager: NetworkManager) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    val myIp = remember { localIp() ?: "unknown" }

    var inputCode by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var statusOk by remember { mutableStateOf(false) }
    var isPairing by remember { mutableStateOf(false) }
    var isSyncing by remember { mutableStateOf(false) }
    var serverFailed by remember { mutableStateOf(false) }
    var peerOnline by remember { mutableStateOf(false) }
    var codeVisible by remember { mutableStateOf(true) }

    val peer = networkManager.peer
    val myCode = "$myIp:${networkManager.server.port}-${networkManager.server.secret}"

    // Server only runs while this screen is open
    DisposableEffect(Unit) {
        serverFailed = !networkManager.server.start()
        onDispose { networkManager.server.stop() }
    }

    // Check every 3 seconds if the other device answers
    LaunchedEffect(peer) {
        peerOnline = false
        val p = peer ?: return@LaunchedEffect
        while (true) {
            peerOnline = networkManager.client.isOnline(p)
            delay(3000.milliseconds)
        }
    }

    fun showStatus(text: String, ok: Boolean = false) {
        status = text
        statusOk = ok
    }

    fun pair() {
        if (isPairing) return
        scope.launch {
            isPairing = true
            try {
                val code = inputCode.trim()
                if (code == myCode) {
                    showStatus("That's this device's code. Enter the other device's code.")
                    return@launch
                }
                val newPeer = networkManager.client.pair(
                    code, myIp, networkManager.server.port, networkManager.server.deviceId
                )
                if (newPeer != null) {
                    networkManager.server.secret = newPeer.secret
                    networkManager.peer = newPeer
                    inputCode = ""
                    showStatus("")
                } else {
                    showStatus("Couldn't pair. Check the code, the Wi-Fi and the firewall (ports 49300-49309).")
                }
            } finally {
                isPairing = false
            }
        }
    }

    fun sync(p: Peer) {
        scope.launch {
            isSyncing = true
            val ok = networkManager.client.sync(p)
            showStatus(
                if (ok) "Synced" else "Couldn't sync. Is the other device on its Sync screen?",
                ok = ok
            )
            isSyncing = false
        }
    }

    fun unpair() {
        // New secret: the old peer can't connect anymore
        networkManager.server.secret = (100000..999999).random().toString()
        networkManager.peer = null
        showStatus("Unpaired")
    }

    // Title, subtitle and dot color for the status card
    val (title, subtitle, dotColor) = when {
        serverFailed -> Triple("Server not running", "Couldn't open a port", MaterialTheme.colorScheme.error)
        peer == null -> Triple("Not paired", "Enter the code from your other device", MaterialTheme.colorScheme.outline)
        peerOnline -> Triple("Connected", "Paired with ${peer.ip} · ready to sync", Color(0xFF4CAF50))
        else -> Triple("Other device unreachable", "Open the Sync screen on ${peer.ip}", Color(0xFFFFA000))
    }
    val animatedColor by animateColorAsState(dotColor)

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Status
        Card(Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatusDot(animatedColor, pulse = peerOnline)
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // This device's code
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Your code",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { codeVisible = !codeVisible }) {
                        Icon(
                            if (codeVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (codeVisible) "Hide code" else "Show code"
                        )
                    }
                    IconButton(onClick = {
                        scope.launch {
                            clipboard.setClipEntry(plainTextClipEntry(myCode))
                            showStatus("Code copied", ok = true)
                        }
                    }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy code")
                    }
                }
                Text(
                    if (codeVisible) myCode else "••••••••••••••••",
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Pair (only when not paired)
        AnimatedVisibility(peer == null) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = inputCode,
                    onValueChange = { inputCode = it },
                    label = { Text("Other device's code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { pair() })
                )
                Button(
                    onClick = { pair() },
                    enabled = !isPairing && inputCode.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (isPairing) "Pairing..." else "Pair") }
            }
        }

        // Sync and unpair (only when paired)
        AnimatedVisibility(peer != null) {
            peer?.let { p ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { sync(p) },
                        enabled = peerOnline && !isSyncing,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Sync now")
                        }
                    }
                    OutlinedButton(onClick = { unpair() }) { Text("Unpair") }
                }
            }
        }

        // Status message
        if (status.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (statusOk) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    status,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StatusDot(color: Color, pulse: Boolean) {
    val alpha by rememberInfiniteTransition().animateFloat(
        initialValue = 1f,
        targetValue = if (pulse) 0.3f else 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse)
    )
    Box(Modifier.size(12.dp).alpha(alpha).background(color, CircleShape))
}

fun localIp(): String? =
    NetworkInterface.getNetworkInterfaces()?.asSequence()
        ?.filter { it.isUp && !it.isLoopback }
        ?.flatMap { it.inetAddresses.asSequence() }
        ?.firstOrNull { it is Inet4Address }
        ?.hostAddress
