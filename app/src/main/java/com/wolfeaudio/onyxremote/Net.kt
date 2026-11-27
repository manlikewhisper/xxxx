package com.wolfeaudio.onyxremote

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

enum class Mode { TCP, UDP, DEMO }

private data class Out(val cmd: String, val quiet: Boolean)

/**
 * Sends Onyx Telnet/UDP command strings (GQL, RQL, PQL, GTQ, SQL, CLRCLR, ...).
 * TCP: line based, replies are logged. UDP: command + CR, no replies.
 * Commands are queued so they always go out in the order they were tapped.
 */
class OnyxLink(
    private val scope: CoroutineScope,
    private val onLog: (String) -> Unit,
    private val onState: (Boolean, String?) -> Unit,
) {
    private val lock = Mutex()
    private val queue = Channel<Out>(Channel.UNLIMITED)

    @Volatile private var gen = 0
    private var mode = Mode.DEMO
    private var tcp: Socket? = null
    private var udp: DatagramSocket? = null
    private var addr: InetAddress? = null
    private var port = 0

    init {
        scope.launch(Dispatchers.IO) {
            for (item in queue) {
                lock.withLock { write(item) }
            }
        }
    }

    fun connect(m: Mode, host: String, p: Int) {
        val myGen = ++gen
        scope.launch(Dispatchers.IO) {
            lock.withLock {
                closeQuietly()
                if (myGen != gen) return@withLock
                mode = m
                try {
                    when (m) {
                        Mode.DEMO -> onLog("Demo mode: commands are logged, nothing is sent")
                        Mode.UDP -> {
                            addr = InetAddress.getByName(host)
                            port = p
                            udp = DatagramSocket()
                            onLog("UDP target $host:$p (fire and forget, no replies)")
                        }
                        Mode.TCP -> {
                            val s = Socket()
                            s.tcpNoDelay = true
                            s.connect(InetSocketAddress(host, p), 4000)
                            tcp = s
                            onLog("TCP connected to $host:$p")
                            scope.launch(Dispatchers.IO) { readLoop(s, myGen) }
                        }
                    }
                    if (myGen == gen) onState(true, null)
                } catch (e: Exception) {
                    closeQuietly()
                    if (myGen == gen) {
                        val msg = e.message ?: "Connect failed"
                        onLog("Connect failed: $msg")
                        onState(false, msg)
                    }
                }
            }
        }
    }

    fun disconnect() {
        gen++
        scope.launch(Dispatchers.IO) { lock.withLock { closeQuietly() } }
    }

    fun send(cmd: String, quiet: Boolean = false) {
        queue.trySend(Out(cmd, quiet))
    }

    private fun write(o: Out) {
        try {
            when (mode) {
                Mode.DEMO -> {}
                Mode.UDP -> {
                    val b = (o.cmd + "\r").toByteArray(Charsets.US_ASCII)
                    udp?.send(DatagramPacket(b, b.size, addr, port))
                }
                Mode.TCP -> {
                    val out = tcp?.getOutputStream() ?: throw IOException("Not connected")
                    out.write((o.cmd + "\r\n").toByteArray(Charsets.US_ASCII))
                    out.flush()
                }
            }
            if (!o.quiet) onLog("> ${o.cmd}")
        } catch (e: Exception) {
            onLog("Send failed: ${e.message}")
        }
    }

    private fun readLoop(s: Socket, myGen: Int) {
        try {
            val r = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.US_ASCII))
            while (true) {
                val line = r.readLine() ?: break
                // drop telnet negotiation bytes and other non-printables
                val clean = line.filter { it.code in 32..126 }.trim()
                if (clean.isNotEmpty()) onLog("< $clean")
            }
            if (myGen == gen) {
                onLog("Console closed the connection")
                onState(false, "Console closed the connection")
            }
        } catch (e: Exception) {
            if (myGen == gen) {
                onLog("Connection lost: ${e.message}")
                onState(false, "Connection lost")
            }
        }
    }

    private fun closeQuietly() {
        runCatching { tcp?.close() }
        runCatching { udp?.close() }
        tcp = null
        udp = null
    }
}
