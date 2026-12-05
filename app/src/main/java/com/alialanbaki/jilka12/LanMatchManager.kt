package com.alialanbaki.jilka12

import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors

object LanMatchManager {
    const val GAME_PORT = 45678
    const val DISCOVERY_PORT = 45679
    private const val BEACON_MSG = "JILKA_OM_12_HOST"

    private val executor = Executors.newCachedThreadPool()
    @Volatile private var activeSocket: Socket? = null
    @Volatile private var writer: PrintWriter? = null
    @Volatile private var serverSocket: ServerSocket? = null
    @Volatile private var running = false

    var localRolePlayer: Int = 1
    var onRemoteTapReceived: ((Int) -> Unit)? = null
    var onRemoteResetReceived: (() -> Unit)? = null
    var onPeerConnected: ((Int) -> Unit)? = null
    var onPeerDisconnected: (() -> Unit)? = null

    fun getLocalIpv4Address(): String? {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            while (interfaces.hasMoreElements()) {
                val ni = interfaces.nextElement()
                if (!ni.isUp || ni.isLoopback) continue
                val addrs = ni.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (!addr.isLoopbackAddress && addr.hostAddress?.indexOf(':') == -1) {
                        val ip = addr.hostAddress ?: continue
                        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                            return ip
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
        return null
    }

    fun hostRoomWithBeacon(onStatus: (String) -> Unit) {
        closeAll()
        running = true
        localRolePlayer = 1
        executor.execute {
            try {
                val ss = ServerSocket(GAME_PORT)
                ss.soTimeout = 1000
                serverSocket = ss

                val beaconSocket = DatagramSocket().apply { broadcast = true }
                val ipText = getLocalIpv4Address() ?: "غير معروف"
                onStatus("الغرفة مفتوحة على IP: $ipText — بانتظار الخصم...")

                var clientSocket: Socket? = null
                while (running && clientSocket == null) {
                    try {
                        val payload = "$BEACON_MSG:$ipText".toByteArray()
                        val pkt = DatagramPacket(
                            payload,
                            payload.size,
                            InetAddress.getByName("255.255.255.255"),
                            DISCOVERY_PORT
                        )
                        beaconSocket.send(pkt)
                    } catch (_: Exception) {
                    }

                    try {
                        clientSocket = ss.accept()
                    } catch (_: Exception) {
                    }
                }
                beaconSocket.close()
                if (clientSocket != null && running) {
                    attachSocket(clientSocket, role = 1)
                    onPeerConnected?.invoke(1)
                }
            } catch (e: Exception) {
                if (running) onStatus("تعذر فتح الغرفة: ${e.message}")
            }
        }
    }

    fun discoverPeers(onFound: (List<String>) -> Unit) {
        executor.execute {
            val found = linkedSetOf<String>()
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket(DISCOVERY_PORT).apply {
                    soTimeout = 2500
                    broadcast = true
                }
                val start = System.currentTimeMillis()
                val buf = ByteArray(256)
                while (System.currentTimeMillis() - start < 2600) {
                    try {
                        val pkt = DatagramPacket(buf, buf.size)
                        socket.receive(pkt)
                        val msg = String(pkt.data, 0, pkt.length)
                        if (msg.startsWith(BEACON_MSG)) {
                            val parts = msg.split(":")
                            val ip = if (parts.size >= 2) parts[1] else (pkt.address.hostAddress ?: "")
                            if (ip.isNotBlank()) found.add(ip)
                        }
                    } catch (_: Exception) {
                    }
                }
            } catch (_: Exception) {
            } finally {
                socket?.close()
            }
            onFound(found.toList())
        }
    }

    fun connectToHost(hostIp: String, onStatus: (String) -> Unit) {
        closeAll()
        running = true
        localRolePlayer = 2
        executor.execute {
            try {
                onStatus("جاري الاتصال بـ $hostIp...")
                val sock = Socket(hostIp.trim(), GAME_PORT)
                attachSocket(sock, role = 2)
                onPeerConnected?.invoke(2)
            } catch (e: Exception) {
                onStatus("فشل الاتصال: ${e.message}")
            }
        }
    }

    private fun attachSocket(socket: Socket, role: Int) {
        activeSocket = socket
        localRolePlayer = role
        writer = PrintWriter(socket.getOutputStream(), true)
        val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
        executor.execute {
            try {
                var line: String? = null
                while (running && reader.readLine().also { line = it } != null) {
                    val cmd = line ?: continue
                    if (cmd.startsWith("TAP:")) {
                        val idx = cmd.removePrefix("TAP:").trim().toIntOrNull()
                        if (idx != null) {
                            onRemoteTapReceived?.invoke(idx)
                        }
                    } else if (cmd == "RESET") {
                        onRemoteResetReceived?.invoke()
                    }
                }
            } catch (_: Exception) {
            } finally {
                if (running) {
                    onPeerDisconnected?.invoke()
                }
            }
        }
    }

    fun sendTap(nodeIndex: Int) {
        executor.execute {
            try {
                writer?.println("TAP:$nodeIndex")
                writer?.flush()
            } catch (_: Exception) {
            }
        }
    }

    fun sendReset() {
        executor.execute {
            try {
                writer?.println("RESET")
                writer?.flush()
            } catch (_: Exception) {
            }
        }
    }

    fun closeAll() {
        running = false
        try { writer?.close() } catch (_: Exception) {}
        try { activeSocket?.close() } catch (_: Exception) {}
        try { serverSocket?.close() } catch (_: Exception) {}
        writer = null
        activeSocket = null
        serverSocket = null
    }
}
