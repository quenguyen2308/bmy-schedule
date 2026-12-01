package com.bmy.schedule.data

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.net.URL

class LanSyncManager(
    private val repository: ScheduleRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false
    private val localAddresses = mutableSetOf<String>()

    fun startServer() {
        if (started) return
        started = true
        refreshLocalAddresses()

        // TCP HTTP endpoint serving & accepting JSON sync payloads
        scope.launch {
            runCatching {
                val server = ServerSocket()
                server.reuseAddress = true
                server.bind(InetSocketAddress(HTTP_PORT))
                while (true) {
                    val client = server.accept()
                    scope.launch {
                        runCatching {
                            client.soTimeout = 3000
                            val reader = BufferedReader(InputStreamReader(client.getInputStream()))
                            val requestLine = reader.readLine().orEmpty()
                            var contentLength = 0
                            while (true) {
                                val header = reader.readLine() ?: break
                                if (header.isEmpty()) break
                                if (header.startsWith("Content-Length:", ignoreCase = true)) {
                                    contentLength = header.substringAfter(":").trim().toIntOrNull() ?: 0
                                }
                            }

                            if (requestLine.startsWith("POST ")) {
                                val bodyChars = CharArray(contentLength.coerceAtMost(2_000_000))
                                var readTotal = 0
                                while (readTotal < bodyChars.size) {
                                    val r = reader.read(bodyChars, readTotal, bodyChars.size - readTotal)
                                    if (r <= 0) break
                                    readTotal += r
                                }
                                val body = String(bodyChars, 0, readTotal)
                                SyncCodec.decodeSyncPayload(body)?.let { incoming ->
                                    repository.applySyncState(incoming, replaceExisting = false)
                                }
                            }

                            val responseJson = repository.exportJson().toByteArray(Charsets.UTF_8)
                            val out = client.getOutputStream()
                            val headers = (
                                "HTTP/1.1 200 OK\r\n" +
                                    "Content-Type: application/json; charset=utf-8\r\n" +
                                    "Content-Length: ${responseJson.size}\r\n" +
                                    "Connection: close\r\n\r\n"
                                ).toByteArray(Charsets.UTF_8)
                            out.write(headers)
                            out.write(responseJson)
                            out.flush()
                        }
                        runCatching { client.close() }
                    }
                }
            }.onFailure {
                Log.w("LanSync", "HTTP server stopped: ${it.message}")
            }
        }

        // UDP peer discovery responder
        scope.launch {
            runCatching {
                val socket = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    bind(InetSocketAddress(DISCOVERY_PORT))
                }
                val buf = ByteArray(256)
                while (true) {
                    val packet = DatagramPacket(buf, buf.size)
                    socket.receive(packet)
                    val msg = String(packet.data, 0, packet.length, Charsets.UTF_8).trim()
                    val senderIp = packet.address.hostAddress.orEmpty()
                    if (msg == DISCOVER_MSG && senderIp !in localAddresses) {
                        val reply = "$REPLY_PREFIX$HTTP_PORT".toByteArray(Charsets.UTF_8)
                        val replyPacket = DatagramPacket(reply, reply.size, packet.address, packet.port)
                        socket.send(replyPacket)
                    }
                }
            }.onFailure {
                Log.w("LanSync", "Discovery listener stopped: ${it.message}")
            }
        }
    }

    suspend fun syncWithPeers(): Int = withContext(Dispatchers.IO) {
        refreshLocalAddresses()
        val peers = discoverPeers()
        var syncedCount = 0
        val localPayload = repository.exportJson().toByteArray(Charsets.UTF_8)

        for (peerIp in peers) {
            runCatching {
                val url = URL("http://$peerIp:$HTTP_PORT/bmy-sync")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 2000
                    readTimeout = 3000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                conn.outputStream.use { it.write(localPayload) }
                if (conn.responseCode in 200..299) {
                    val remoteJson = conn.inputStream.bufferedReader().readText()
                    SyncCodec.decodeSyncPayload(remoteJson)?.let { incoming ->
                        val merged = repository.applySyncState(incoming, replaceExisting = false)
                        syncedCount += merged.addedSchedules + merged.addedNotes
                    }
                }
                conn.disconnect()
            }
        }
        syncedCount
    }

    private fun discoverPeers(): Set<String> {
        val found = mutableSetOf<String>()
        runCatching {
            DatagramSocket().use { socket ->
                socket.broadcast = true
                socket.soTimeout = 900
                val data = DISCOVER_MSG.toByteArray(Charsets.UTF_8)

                for (broadcastAddr in broadcastAddresses()) {
                    runCatching {
                        socket.send(DatagramPacket(data, data.size, broadcastAddr, DISCOVERY_PORT))
                    }
                }

                val deadline = System.currentTimeMillis() + 900
                val buf = ByteArray(256)
                while (System.currentTimeMillis() < deadline) {
                    try {
                        val resp = DatagramPacket(buf, buf.size)
                        socket.receive(resp)
                        val text = String(resp.data, 0, resp.length, Charsets.UTF_8).trim()
                        val ip = resp.address.hostAddress.orEmpty()
                        if (text.startsWith(REPLY_PREFIX) && ip.isNotEmpty() && ip !in localAddresses) {
                            found.add(ip)
                        }
                    } catch (_: SocketTimeoutException) {
                        break
                    }
                }
            }
        }
        return found
    }

    private fun refreshLocalAddresses() {
        localAddresses.clear()
        runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList()?.forEach { nif ->
                nif.inetAddresses?.toList()?.forEach { addr ->
                    addr.hostAddress?.let { localAddresses.add(it) }
                }
            }
        }
    }

    private fun broadcastAddresses(): List<InetAddress> {
        val list = mutableListOf<InetAddress>()
        runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList()?.forEach { nif ->
                if (!nif.isLoopback && nif.isUp) {
                    nif.interfaceAddresses.forEach { ia ->
                        ia.broadcast?.let { list.add(it) }
                    }
                }
            }
        }
        if (list.isEmpty()) {
            runCatching { list.add(InetAddress.getByName("255.255.255.255")) }
        }
        return list
    }

    companion object {
        private const val HTTP_PORT = 47823
        private const val DISCOVERY_PORT = 47824
        private const val DISCOVER_MSG = "BMY_SYNC_DISCOVER"
        private const val REPLY_PREFIX = "BMY_SYNC_PORT:"
    }
}
