package com.wolfeaudio.onyxremote

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object OnyxColors {
    val bg = Color(0xFF000000)
    val panel = Color(0xFF141414)
    val panel2 = Color(0xFF232323)
    val accent = Color(0xFFFF8A00)
    val go = Color(0xFF2E9E4F)
    val pause = Color(0xFFC99700)
    val release = Color(0xFFC0392B)
    val text = Color(0xFFEDEDED)
    val dim = Color(0xFF8A8A8A)
}

@Composable
fun OnyxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = OnyxColors.accent,
            onPrimary = Color.Black,
            background = OnyxColors.bg,
            onBackground = OnyxColors.text,
            surface = OnyxColors.panel,
            onSurface = OnyxColors.text,
            surfaceVariant = OnyxColors.panel2,
            outline = Color(0xFF3A3A3A),
        ),
        content = content,
    )
}

@Composable
fun App(s: RemoteState) {
    Surface(Modifier.fillMaxSize(), color = OnyxColors.bg) {
        if (s.connected) MainScreen(s) else ConnectScreen(s)
    }
}

@Composable
fun OnyxButton(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(6.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor = textColor,
            disabledContainerColor = OnyxColors.panel2,
            disabledContentColor = OnyxColors.dim,
        ),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Text(
            text,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 2,
            textAlign = TextAlign.Center,
        )
    }
}

// ---------------------------------------------------------------- connect

@Composable
fun ConnectScreen(s: RemoteState) {
    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text("ONYX", color = OnyxColors.accent, fontSize = 44.sp, fontWeight = FontWeight.Black, letterSpacing = 8.sp)
        Text("REMOTE", color = OnyxColors.text, fontSize = 20.sp, fontWeight = FontWeight.Light, letterSpacing = 10.sp)
        Spacer(Modifier.height(12.dp))

        Text("PROTOCOL", color = OnyxColors.dim, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OnyxButton(
                "TELNET (TCP)",
                if (s.mode == Mode.TCP) OnyxColors.accent else OnyxColors.panel2,
                Modifier.weight(1f),
                textColor = if (s.mode == Mode.TCP) Color.Black else Color.White,
            ) { s.mode = Mode.TCP }
            OnyxButton(
                "UDP",
                if (s.mode == Mode.UDP) OnyxColors.accent else OnyxColors.panel2,
                Modifier.weight(1f),
                textColor = if (s.mode == Mode.UDP) Color.Black else Color.White,
            ) { s.mode = Mode.UDP }
        }

        OutlinedTextField(
            value = s.host,
            onValueChange = { s.host = it },
            label = { Text("Console IP address") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = s.port,
            onValueChange = { s.port = it.filter(Char::isDigit).take(5) },
            label = { Text("Port (set in Onyx > Network > Telnet)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )

        if (s.status.isNotEmpty()) {
            Text(s.status, color = OnyxColors.release, fontSize = 13.sp)
        }

        OnyxButton(
            if (s.connecting) "CONNECTING..." else "CONNECT",
            OnyxColors.accent,
            Modifier.fillMaxWidth(),
            textColor = Color.Black,
            enabled = !s.connecting,
        ) { s.connect(s.mode) }

        OnyxButton("OFFLINE DEMO", OnyxColors.panel2, Modifier.fillMaxWidth()) { s.connect(Mode.DEMO) }

        Text(
            "Phone and console must be on the same network. Turn on Telnet in Onyx (Network settings, needs Onyx 4.10 or later). UDP has no replies, so it can't confirm the console is reachable.",
            color = OnyxColors.dim,
            fontSize = 12.sp,
        )
    }
}

// ---------------------------------------------------------------- main

@Composable
fun MainScreen(s: RemoteState) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("PLAYBACK" to "▶", "MASTER" to "■", "GO TO" to "#", "CONSOLE" to ">_")

    Scaffold(
        containerColor = OnyxColors.bg,
        topBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(OnyxColors.panel)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("ONYX REMOTE", color = OnyxColors.accent, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                Spacer(Modifier.weight(1f))
                Text(
                    if (s.activeMode == Mode.DEMO) "DEMO" else "${s.host}:${s.port}",
                    color = OnyxColors.dim,
                    fontSize = 12.sp,
                )
                TextButton(onClick = { s.disconnect() }) {
                    Text("DISCONNECT", color = OnyxColors.text, fontSize = 12.sp)
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = OnyxColors.panel) {
                tabs.forEachIndexed { i, (label, glyph) ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Text(glyph, fontWeight = FontWeight.Bold) },
                        label = { Text(label, fontSize = 10.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.Black,
                            selectedTextColor = OnyxColors.accent,
                            indicatorColor = OnyxColors.accent,
                            unselectedIconColor = OnyxColors.dim,
                            unselectedTextColor = OnyxColors.dim,
                        ),
                    )
                }
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                0 -> PlaybackTab(s)
                1 -> MasterTab(s)
                2 -> GoToTab(s)
                else -> ConsoleTab(s)
            }
        }
    }
}

// ---------------------------------------------------------------- playback

@Composable
fun PlaybackTab(s: RemoteState) {
    var addText by remember { mutableStateOf("") }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = addText,
                    onValueChange = { addText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Cuelist number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OnyxButton("ADD", OnyxColors.accent, textColor = Color.Black) {
                    addText.toIntOrNull()?.let { s.addCuelist(it); addText = "" }
                }
            }
        }
        items(s.cuelists, key = { it }) { n -> CuelistRow(s, n) }
    }
}

@Composable
fun CuelistRow(s: RemoteState, n: Int) {
    val level = s.levels[n] ?: 255f
    var lastSent by remember { mutableLongStateOf(0L) }
    Column(
        Modifier
            .fillMaxWidth()
            .background(OnyxColors.panel, RoundedCornerShape(8.dp))
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "CUELIST $n",
                color = OnyxColors.text,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Text("LEVEL ${level.toInt()}", color = OnyxColors.dim, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            TextButton(onClick = { s.removeCuelist(n) }) { Text("✕", color = OnyxColors.dim) }
        }
        Slider(
            value = level,
            onValueChange = {
                s.levels[n] = it
                val now = System.currentTimeMillis()
                if (now - lastSent > 60) {
                    lastSent = now
                    s.send("SQL $n,${it.toInt()}", quiet = true)
                }
            },
            onValueChangeFinished = {
                s.send("SQL $n,${(s.levels[n] ?: 255f).toInt()}")
            },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(
                thumbColor = OnyxColors.accent,
                activeTrackColor = OnyxColors.accent,
                inactiveTrackColor = OnyxColors.panel2,
            ),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OnyxButton("GO", OnyxColors.go, Modifier.weight(1f)) { s.send("GQL $n") }
            OnyxButton("PAUSE", OnyxColors.pause, Modifier.weight(1f)) { s.send("PQL $n") }
            OnyxButton("RELEASE", OnyxColors.release, Modifier.weight(1f)) { s.send("RQL $n") }
        }
    }
}

// ---------------------------------------------------------------- master

@Composable
fun MasterTab(s: RemoteState) {
    var pending by remember { mutableStateOf<Pair<String, String>?>(null) }
    val items = listOf(
        Triple("CLEAR PROGRAMMER", "CLRCLR", false),
        Triple("RELEASE ALL OVERRIDES", "RAO", true),
        Triple("RELEASE ALL CUELISTS", "RAQL", true),
        Triple("RELEASE ALL CUELISTS + OVERRIDES", "RAQLO", true),
        Triple("RELEASE ALL CUELISTS (DIMMER FIRST)", "RAQLDF", true),
    )
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items.forEach { (label, cmd, confirm) ->
            OnyxButton(
                label,
                if (confirm) OnyxColors.release else OnyxColors.panel2,
                Modifier.fillMaxWidth().heightIn(min = 72.dp),
            ) {
                if (confirm) pending = label to cmd else s.send(cmd)
            }
        }
    }
    pending?.let { (label, cmd) ->
        AlertDialog(
            onDismissRequest = { pending = null },
            containerColor = OnyxColors.panel,
            title = { Text(label) },
            text = { Text("Sends $cmd to the console.") },
            confirmButton = {
                TextButton(onClick = { s.send(cmd); pending = null }) {
                    Text("SEND", color = OnyxColors.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text("CANCEL", color = OnyxColors.dim) }
            },
        )
    }
}

// ---------------------------------------------------------------- go to cue

@Composable
fun GoToTab(s: RemoteState) {
    var list by remember { mutableStateOf("") }
    var cue by remember { mutableStateOf("") }
    val cueOk = Regex("^\\d{1,5}(\\.\\d{1,3})?$").matches(cue)
    val listOk = list.isNotEmpty()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = list,
            onValueChange = { list = it.filter(Char::isDigit).take(4) },
            label = { Text("Cuelist number") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = cue,
            onValueChange = { cue = it.filter { c -> c.isDigit() || c == '.' }.take(9) },
            label = { Text("Cue number (e.g. 3 or 4.1)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        OnyxButton(
            "GO TO CUE",
            OnyxColors.go,
            Modifier.fillMaxWidth(),
            enabled = cueOk && listOk,
        ) { s.send("GTQ $list,$cue") }
    }
}

// ---------------------------------------------------------------- console

@Composable
fun ConsoleTab(s: RemoteState) {
    var raw by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = raw,
                onValueChange = { raw = it },
                label = { Text("Raw command") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OnyxButton("SEND", OnyxColors.accent, textColor = Color.Black, enabled = raw.isNotBlank()) {
                s.send(raw.trim())
                raw = ""
            }
        }
        LazyColumn(
            Modifier
                .fillMaxSize()
                .background(OnyxColors.panel, RoundedCornerShape(8.dp))
                .padding(10.dp),
        ) {
            items(s.log) { line ->
                Text(
                    line,
                    color = if (line.startsWith(">")) OnyxColors.accent else OnyxColors.text,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                )
            }
        }
    }
}
