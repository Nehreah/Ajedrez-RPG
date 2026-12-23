package com.ajedrezrpg.shared.duel

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import java.io.*
import java.net.*
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.*
import javax.crypto.spec.*

private val service = UUID.fromString("1de1334e-3822-4bdd-8da0-7a89ce852dd9")
private const val port = 42719
private val rng = SecureRandom()
fun newRoomCode() = List(12) { rng.nextInt(10) }.joinToString("")

data class Endpoint(val bluetooth: Boolean, val host: Boolean, val address: String, val code: String)

@SuppressLint("MissingPermission")
internal fun paired(ctx: Context) = ctx.getSystemService(BluetoothManager::class.java)?.adapter
    ?.takeIf { it.isEnabled }?.bondedDevices.orEmpty().associate { it.address to (it.name ?: it.address) }

private fun wifi(ctx: Context): Pair<android.net.Network, Inet4Address> {
    val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: error("Red no disponible")
    @Suppress("DEPRECATION")
    for (network in cm.allNetworks) {
        if (cm.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) != true) continue
        val ip = cm.getLinkProperties(network)?.linkAddresses?.map { it.address }
            ?.filterIsInstance<Inet4Address>()?.firstOrNull { it.isSiteLocalAddress } ?: continue
        return network to ip
    }
    error("Conecta ambos dispositivos a una red Wi-Fi privada.")
}

/** Un socket por partida. El cierre desde la UI desbloquea accept/connect/read. */
internal class DuelLink : Closeable {
    private val resources = mutableListOf<Closeable>()
    private var closed = false
    private val outgoing = Channel<String>(8)
    @Volatile private var lastRead = android.os.SystemClock.elapsedRealtime()

    @Synchronized private fun <T : Closeable> track(socket: T): T {
        if (closed) { socket.close(); throw IOException() }
        resources.add(socket)
        return socket
    }
    override fun close() {
        val copy = synchronized(this) {
            closed = true
            resources.toList().also { resources.clear() }
        }
        outgoing.close()
        copy.forEach { runCatching { it.close() } }
    }
    fun send(msg: String) { if (!outgoing.trySend(msg).isSuccess) close() }

    @SuppressLint("MissingPermission")
    private fun open(ctx: Context, e: Endpoint, status: (String) -> Unit): Pair<InputStream, OutputStream> {
        if (e.bluetooth) {
            val adapter = ctx.getSystemService(BluetoothManager::class.java)?.adapter
                ?.takeIf { it.isEnabled } ?: error("Activa Bluetooth y empareja los equipos.")
            val socket = if (e.host) {
                val server = track(adapter.listenUsingRfcommWithServiceRecord("Ajedrez RPG", service))
                status("Esperando al invitado por Bluetooth")
                server.use { track(it.accept()) }
            } else {
                val device = adapter.bondedDevices.single { it.address == e.address }
                track(device.createRfcommSocketToServiceRecord(service)).apply { connect() }
            }
            return socket.inputStream to socket.outputStream
        }
        // Patrón de WifiLanTransport de Arete: conexión persistente y latencia baja.
        val (network, ip) = wifi(ctx)
        val socket = if (e.host) {
            val listener = track(ServerSocket())
            listener.reuseAddress = true
            listener.bind(InetSocketAddress(ip, port), 1)
            status("IP del anfitrión · ${ip.hostAddress}")
            listener.use { track(it.accept()) }
        } else {
            val parts = e.address.split('.')
            require(parts.size == 4 && parts.all { it.length in 1..3 && (it.toIntOrNull() ?: -1) in 0..255 })
            val target = InetAddress.getByAddress(parts.map { it.toInt().toByte() }.toByteArray())
            require(target.isSiteLocalAddress && target != ip)
            track(Socket()).apply {
                network.bindSocket(this)
                connect(InetSocketAddress(target, port), 8000)
            }
        }
        socket.tcpNoDelay = true
        socket.keepAlive = true
        return socket.getInputStream() to socket.getOutputStream()
    }

    suspend fun run(ctx: Context, e: Endpoint, hello: String, status: (String) -> Unit,
                    receive: suspend (String) -> Unit) = withContext(Dispatchers.IO) {
        try {
            val (input, output) = open(ctx, e, status)
            lastRead = android.os.SystemClock.elapsedRealtime()
            val watchdog = launch {
                while (isActive) {
                    delay(15000)
                    if (android.os.SystemClock.elapsedRealtime() - lastRead > 60000L) {
                        close()
                        break
                    }
                }
            }
            val wire = RoomWire(input, output, e)
            wire.write(hello)
            receive(wire.read())
            lastRead = android.os.SystemClock.elapsedRealtime()
            val sender = launch {
                try { for (msg in outgoing) wire.write(msg) } finally { close() }
            }
            val pulse = launch { while (isActive) { delay(20000); send("PING") } }
            try {
                while (isActive) {
                    val message = wire.read()
                    lastRead = android.os.SystemClock.elapsedRealtime()
                    if (message != "PING") receive(message)
                }
            } finally {
                watchdog.cancel()
                pulse.cancel()
                sender.cancel()
            }
        } finally { close() }
    }
}

/** Nueva clave por conexión. El código se comunica fuera de banda, nunca en el socket. */
private class RoomWire(input: InputStream, output: OutputStream, val endpoint: Endpoint) {
    val reader = DataInputStream(BufferedInputStream(input))
    val writer = DataOutputStream(BufferedOutputStream(output))
    val key: SecretKeySpec
    var sent = 0L
    var received = 0L
    init {
        val local = ByteArray(16).also { rng.nextBytes(it) }
        writer.writeInt(0x41525001)
        writer.write(local)
        writer.flush()
        require(reader.readInt() == 0x41525001)
        val remote = ByteArray(16).also { reader.readFully(it) }
        val salt = if (endpoint.host) local + remote else remote + local
        val spec = PBEKeySpec(endpoint.code.toCharArray(), salt, 120000, 256)
        key = SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded, "AES")
        spec.clearPassword()
    }
    private fun crypt(mode: Int, host: Boolean, counter: Long, bytes: ByteArray): ByteArray {
        val nonce = java.nio.ByteBuffer.allocate(12).putInt(if (host) 1 else 2).putLong(counter).array()
        return Cipher.getInstance("AES/GCM/NoPadding").run {
            init(mode, key, GCMParameterSpec(128, nonce))
            doFinal(bytes)
        }
    }
    fun write(msg: String) {
        val data = crypt(Cipher.ENCRYPT_MODE, endpoint.host, sent++, msg.toByteArray())
        require(data.size in 17..131072)
        writer.writeInt(data.size)
        writer.write(data)
        writer.flush()
    }
    fun read(): String {
        val n = reader.readInt()
        require(n in 17..131072)
        val data = ByteArray(n)
        reader.readFully(data)
        return crypt(Cipher.DECRYPT_MODE, !endpoint.host, received++, data).decodeToString(throwOnInvalidSequence = true)
    }
}
