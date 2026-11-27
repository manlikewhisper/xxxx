package com.wolfeaudio.onyxremote

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class RemoteState(ctx: Context, private val scope: CoroutineScope) {
    private val prefs = ctx.getSharedPreferences("onyx_remote", Context.MODE_PRIVATE)

    var host by mutableStateOf(prefs.getString("host", "192.168.1.100") ?: "")
    var port by mutableStateOf(prefs.getString("port", "2323") ?: "2323")
    var mode by mutableStateOf(
        runCatching { Mode.valueOf(prefs.getString("mode", "TCP") ?: "TCP") }
            .getOrDefault(Mode.TCP)
            .let { if (it == Mode.DEMO) Mode.TCP else it }
    )
    var activeMode by mutableStateOf(Mode.TCP)
    var connected by mutableStateOf(false)
    var connecting by mutableStateOf(false)
    var status by mutableStateOf("")

    val log = mutableStateListOf<String>()
    val cuelists = mutableStateListOf<Int>().apply {
        val saved = prefs.getString("cuelists", "1,2,3,4") ?: ""
        addAll(saved.split(",").mapNotNull { it.trim().toIntOrNull() })
    }
    val levels = mutableStateMapOf<Int, Float>()

    private val link = OnyxLink(
        scope = scope,
        onLog = { line ->
            scope.launch {
                log.add(0, line)
                while (log.size > 200) log.removeAt(log.lastIndex)
            }
        },
        onState = { ok, msg ->
            scope.launch {
                connected = ok
                connecting = false
                status = if (ok) "" else (msg ?: "")
            }
        },
    )

    fun connect(m: Mode) {
        val p = port.trim().toIntOrNull()
        if (m != Mode.DEMO) {
            if (host.isBlank() || p == null || p !in 1..65535) {
                status = "Enter a valid host and port"
                return
            }
            mode = m
            prefs.edit()
                .putString("host", host.trim())
                .putString("port", port.trim())
                .putString("mode", m.name)
                .apply()
        }
        activeMode = m
        connecting = true
        status = ""
        link.connect(m, host.trim(), p ?: 0)
    }

    fun disconnect() {
        link.disconnect()
        connected = false
        connecting = false
    }

    fun send(cmd: String, quiet: Boolean = false) = link.send(cmd, quiet)

    fun addCuelist(n: Int) {
        if (n in 1..9999 && n !in cuelists) {
            cuelists.add(n)
            cuelists.sort()
            saveCuelists()
        }
    }

    fun removeCuelist(n: Int) {
        cuelists.remove(n)
        saveCuelists()
    }

    private fun saveCuelists() {
        prefs.edit().putString("cuelists", cuelists.joinToString(",")).apply()
    }
}
