package app.synaps.studio.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.synaps.studio.BuildConfig
import app.synaps.studio.data.*
import app.synaps.studio.service.SynapsAccessibilityService
import app.synaps.studio.service.SynapsOverlayService
import app.synaps.studio.service.SynapsVpnService
import kotlin.concurrent.thread

@Composable
fun GlassCard(
    palette: SynapsPalette,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.cardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), content = content)
    }
}

@Composable
fun HomeTab(
    context: Context,
    palette: SynapsPalette,
    shizuku: ShizukuStatus,
    flagsCount: Int,
    unlockFpsProp: Boolean,
    blockTelemetry: Boolean,
    consoleOutput: String,
    onRefreshStatus: () -> Unit,
    onApplyShizuku: (restartRoblox: Boolean) -> Unit,
    onInspectShizuku: () -> Unit,
    onCleanShizuku: () -> Unit,
    onKillRoblox: () -> Unit,
    onToggleFpsProp: (Boolean) -> Unit,
    onToggleBlockTelemetry: (Boolean) -> Unit,
    onRequestVpn: () -> Unit,
    onStopVpn: () -> Unit,
    onStartOverlay: () -> Unit,
    onStopOverlay: () -> Unit,
) {
    val vpn by SynapsVpnService.state.collectAsState()
    val overlayRunning by SynapsOverlayService.running.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Shizuku + Roblox Status Card
        GlassCard(palette) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "SHIZUKU FFLAG INJECTOR",
                        color = palette.muted,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        when {
                            shizuku.permissionGranted -> "Connected · Shizuku Ready"
                            shizuku.binderAlive -> "Shizuku Running · Grant Permission"
                            shizuku.shizukuInstalled -> "Open Shizuku App & Tap Start"
                            else -> "Shizuku Not Installed"
                        },
                        color = if (shizuku.permissionGranted) palette.ok else palette.warn,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        "Roblox: ${shizuku.robloxVersion} · Staged flags: $flagsCount",
                        color = palette.muted,
                        fontSize = 12.sp
                    )
                }
                OutlinedButton(
                    onClick = onRefreshStatus,
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) {
                    Text("Refresh", color = Color.White, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(10.dp))

            if (!shizuku.permissionGranted) {
                Button(
                    onClick = {
                        if (shizuku.binderAlive) {
                            ShizukuInjector.requestPermission(100)
                        } else {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                ) {
                    Text(if (shizuku.binderAlive) "Authorize Shizuku Permission" else "Get / Open Shizuku")
                }
                Spacer(Modifier.height(8.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("Unlock System FPS Prop", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text("debug.graphics.game_default_frame_rate.disabled", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
                Switch(checked = unlockFpsProp, onCheckedChange = onToggleFpsProp)
            }

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onApplyShizuku(true) },
                    enabled = shizuku.permissionGranted,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                ) {
                    Text("Apply & Relaunch", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onApplyShizuku(false) },
                    enabled = shizuku.permissionGranted,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) {
                    Text("Write Only", color = Color.White, maxLines = 1)
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onInspectShizuku,
                    enabled = shizuku.permissionGranted,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) { Text("Verify", color = Color.White, fontSize = 12.sp) }
                OutlinedButton(
                    onClick = onCleanShizuku,
                    enabled = shizuku.permissionGranted,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) { Text("Clean", color = palette.danger, fontSize = 12.sp) }
                OutlinedButton(
                    onClick = onKillRoblox,
                    enabled = shizuku.permissionGranted,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) { Text("Kill Rblx", color = Color.White, fontSize = 12.sp) }
            }
        }

        // Local VpnService Proxy & Telemetry Blocker Card
        GlassCard(palette) {
            Text(
                "NETWORK PROXY & TELEMETRY BLOCKER (NO ROOT)",
                color = palette.muted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (vpn.running) "VPN Filter Active · Proxy 127.0.0.1:${vpn.localProxyPort}"
                else "Proxy Idle · Tap Start for DNS Telemetry Filter + :8888",
                color = if (vpn.running) palette.ok else Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Text(
                "Blocked: ${vpn.blockedQueries} · DNS: ${vpn.forwardedQueries} · Proxy Hits: ${vpn.proxyRequests}",
                color = palette.muted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Disclaimer: Use Proxy at your own risk — if banned using Proxy, not our fault (no support).",
                color = palette.warn,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Block 11 Telemetry & Crash Hosts", color = Color.White, fontSize = 13.sp)
                Switch(checked = blockTelemetry, onCheckedChange = onToggleBlockTelemetry)
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = if (vpn.running) onStopVpn else onRequestVpn,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (vpn.running) palette.danger else palette.accent,
                        contentColor = Color(0xFF07080B)
                    )
                ) {
                    Text(if (vpn.running) "Stop Proxy VPN" else "Start Proxy VPN")
                }
                OutlinedButton(
                    onClick = { ShizukuInjector.launchRoblox(context) },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) {
                    Text("Launch Roblox", color = Color.White)
                }
            }

            if (vpn.logs.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x55000000), RoundedCornerShape(10.dp))
                        .padding(8.dp)
                ) {
                    vpn.logs.take(5).forEach { line ->
                        Text(line, color = palette.muted, fontSize = 10.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Floating HUD Card
        GlassCard(palette) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Floating HUD Overlay", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Draggable FFlag toggle & macro pill over Roblox", color = palette.muted, fontSize = 11.sp)
                }
                Button(
                    onClick = if (overlayRunning) onStopOverlay else onStartOverlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (overlayRunning) palette.danger else palette.accent,
                        contentColor = Color(0xFF07080B)
                    )
                ) {
                    Text(if (overlayRunning) "Stop HUD" else "Start HUD", fontSize = 12.sp)
                }
            }
        }

        // Output Log Console
        if (consoleOutput.isNotBlank()) {
            GlassCard(palette) {
                Text("SHIZUKU & SHELL LOG", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.height(4.dp))
                Text(consoleOutput, color = Color(0xFFD4D8E4), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
fun EditorTab(
    palette: SynapsPalette,
    flags: List<FastFlagEntry>,
    onUpdateFlags: (List<FastFlagEntry>) -> Unit,
    onMessage: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var flagName by remember { mutableStateOf("") }
    var flagValue by remember { mutableStateOf("") }
    var jsonImportInput by remember { mutableStateOf("") }
    var showImportBox by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Presets Carousel
        GlassCard(palette) {
            Text("QUICK PRESETS (TAP TO MERGE)", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PresetsCatalog.presets.forEach { preset ->
                    OutlinedButton(
                        onClick = {
                            val map = LinkedHashMap<String, FastFlagEntry>()
                            flags.forEach { map[it.name] = it }
                            preset.flags.forEach { map[it.name] = it }
                            onUpdateFlags(map.values.toList())
                            onMessage("Merged ${preset.title} (${preset.flags.size} flags)")
                        },
                        border = BorderStroke(1.dp, palette.cardBorder)
                    ) {
                        Text(preset.title, color = Color.White, fontSize = 11.sp)
                    }
                }
            }
        }

        // Add Flag & Actions
        GlassCard(palette) {
            Text("13-PREFIX FFLAG EDITOR (${flags.size} STAGED)", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = flagName,
                    onValueChange = { flagName = it },
                    placeholder = { Text("FFlag / DFInt...", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = flagValue,
                    onValueChange = { flagValue = it },
                    placeholder = { Text("Value", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val n = flagName.trim()
                        val v = flagValue.trim()
                        if (n.isNotEmpty() && v.isNotEmpty()) {
                            val next = flags.toMutableList()
                            val idx = next.indexOfFirst { it.name.equals(n, ignoreCase = true) }
                            if (idx >= 0) next[idx] = FastFlagEntry(n, v, true) else next.add(0, FastFlagEntry(n, v, true))
                            onUpdateFlags(next)
                            flagName = ""
                            flagValue = ""
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                ) { Text("+ Add") }

                OutlinedButton(
                    onClick = {
                        val (cleaned, removed) = FastFlagEngine.debloatAndDeduplicate(flags)
                        onUpdateFlags(cleaned)
                        onMessage("Debloated $removed telemetry/duplicate flags")
                    },
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) { Text("Debloat", color = Color.White, fontSize = 12.sp) }

                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(FastFlagEngine.toClientAppSettingsJson(flags, true)))
                        onMessage("Copied ClientAppSettings.json")
                    },
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) { Text("Copy JSON", color = Color.White, fontSize = 12.sp) }

                OutlinedButton(
                    onClick = { showImportBox = !showImportBox },
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) { Text(if (showImportBox) "Hide" else "Import", color = Color.White, fontSize = 12.sp) }
            }

            if (showImportBox) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = jsonImportInput,
                    onValueChange = { jsonImportInput = it },
                    placeholder = { Text("Paste ClientAppSettings.json...", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth().height(90.dp)
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = {
                        runCatching { FastFlagEngine.parseClientAppSettingsJson(jsonImportInput) }
                            .onSuccess { parsed ->
                                val map = LinkedHashMap<String, FastFlagEntry>()
                                flags.forEach { map[it.name] = it }
                                parsed.forEach { map[it.name] = it }
                                onUpdateFlags(map.values.toList())
                                showImportBox = false
                                jsonImportInput = ""
                                onMessage("Imported ${parsed.size} flags")
                            }
                            .onFailure { onMessage("Invalid JSON: ${it.message}") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                ) { Text("Merge JSON") }
            }
        }

        // Scrollable Flag List
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(flags) { idx, row ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(row.name, color = Color.White, fontSize = 12.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(row.value, color = if (row.enabled) palette.ok else palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = row.enabled,
                                onCheckedChange = { checked ->
                                    val copy = flags.toMutableList()
                                    copy[idx] = row.copy(enabled = checked)
                                    onUpdateFlags(copy)
                                }
                            )
                            TextButton(onClick = {
                                val copy = flags.toMutableList()
                                copy.removeAt(idx)
                                onUpdateFlags(copy)
                            }) { Text("Del", color = palette.danger, fontSize = 11.sp) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HopperAndHubTab(
    context: Context,
    palette: SynapsPalette,
    initialPlaceId: String,
    onSavePlaceId: (String) -> Unit,
    onImportPack: (List<FastFlagEntry>, String) -> Unit,
) {
    var placeId by remember { mutableStateOf(initialPlaceId) }
    var servers by remember { mutableStateOf<List<RobloxServerInfo>>(emptyList()) }
    var packs by remember { mutableStateOf<List<CommunityPackItem>>(emptyList()) }
    var statusMsg by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard(palette) {
            Text("SERVER HOPPER & QUICK JOIN", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = placeId,
                onValueChange = { placeId = it; onSavePlaceId(it) },
                label = { Text("Roblox Place ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        busy = true; statusMsg = "Fetching quiet servers..."
                        thread {
                            val res = runCatching { ServerHopper.fetchServers(placeId, quietFirst = true) }
                            res.onSuccess { servers = it; statusMsg = "Found ${it.size} joinable servers" }
                                .onFailure { statusMsg = "Server lookup error: ${it.message}" }
                            busy = false
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                ) { Text("Find Quiet") }
                OutlinedButton(
                    onClick = { ServerHopper.joinDeepLink(context, placeId) },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) { Text("Quick Join", color = Color.White) }
            }
            if (statusMsg.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(statusMsg, color = palette.muted, fontSize = 11.sp)
            }
            servers.take(8).forEach { srv ->
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x40000000), RoundedCornerShape(10.dp))
                        .clickable { ServerHopper.joinDeepLink(context, placeId, srv.jobId) }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("${srv.playing}/${srv.maxPlayers} players · ${srv.pingMs} ms", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Text(srv.jobId.take(18) + "...", color = palette.muted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    }
                    Text("JOIN →", color = palette.ok, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        GlassCard(palette) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("COMMUNITY FLAG PACKS", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                OutlinedButton(
                    onClick = {
                        busy = true; statusMsg = "Syncing synaps-web community packs..."
                        thread {
                            runCatching { SynapsWebClient.fetchCommunityPacks() }
                                .onSuccess { packs = it; statusMsg = "Loaded ${it.size} community packs" }
                                .onFailure { statusMsg = "Sync error: ${it.message}" }
                            busy = false
                        }
                    },
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) { Text("Load Packs", color = Color.White, fontSize = 11.sp) }
            }
            packs.take(12).forEach { pk ->
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x40000000), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text("${pk.title} · ${pk.gameName}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("${pk.flagCount} flags · by ${pk.authorLabel}", color = palette.muted, fontSize = 11.sp)
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            runCatching { FastFlagEngine.parseClientAppSettingsJson(pk.flagsJson) }
                                .onSuccess { list -> onImportPack(list, pk.title) }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                    ) { Text("Import to Editor", fontSize = 11.sp) }
                }
            }
        }
    }
}

@Composable
fun ToolsAndSettingsTab(
    context: Context,
    palette: SynapsPalette,
    themeIndex: Int,
    toggles: List<ToggleFflagRule>,
    macros: List<MacroPoint>,
    license: LicenseState,
    onSelectTheme: (Int) -> Unit,
    onToggleRuleFlip: (ToggleFflagRule) -> Unit,
    onUpdateLicense: (LicenseState) -> Unit,
) {
    val a11yConnected by SynapsAccessibilityService.connected.collectAsState()
    val macroRunning by SynapsAccessibilityService.macroRunning.collectAsState()
    var keyInput by remember { mutableStateOf(license.formattedKey) }
    var licMsg by remember { mutableStateOf("") }
    var fbTitle by remember { mutableStateOf("") }
    var fbDetails by remember { mutableStateOf("") }
    var fbMsg by remember { mutableStateOf("") }
    val repo = remember { SynapsRepository(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Silent Toggles & Macros
        GlassCard(palette) {
            Text("SILENT TOGGLES & TOUCH MACROS", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Spacer(Modifier.height(6.dp))
            toggles.forEach { rule ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(rule.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text("${rule.flagName} = ${if (rule.activeB) rule.valueB else rule.valueA}", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                    OutlinedButton(
                        onClick = { onToggleRuleFlip(rule) },
                        border = BorderStroke(1.dp, palette.cardBorder)
                    ) { Text(if (rule.activeB) "Set A" else "Set B", color = palette.accent, fontSize = 11.sp) }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                "Accessibility Macro Service: ${if (a11yConnected) "Enabled" else "Off"}",
                color = if (a11yConnected) palette.ok else palette.warn,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) { Text("Enable A11y", color = Color.White, fontSize = 11.sp) }
                Button(
                    onClick = {
                        val svc = SynapsAccessibilityService.instance
                        if (svc != null) {
                            if (macroRunning) svc.stopMacroLoop()
                            else macros.firstOrNull()?.let { svc.startTapMacro(it.xFraction, it.yFraction, it.intervalMs) }
                        }
                    },
                    enabled = a11yConnected,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = if (macroRunning) palette.danger else palette.accent, contentColor = Color(0xFF07080B))
                ) { Text(if (macroRunning) "Stop Macro" else "Start Tap Macro", fontSize = 11.sp) }
            }
        }

        // License Key
        GlassCard(palette) {
            Text("LICENSE KEY (${license.statusLabel})", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                placeholder = { Text("XXXX-XXXX-XXXX") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    licMsg = "Verifying..."
                    thread {
                        val res = SynapsWebClient.activateLicense(keyInput, repo.getOrCreateDeviceId())
                        res.onSuccess { st ->
                            repo.saveLicenseState(st)
                            onUpdateLicense(st)
                            licMsg = "Activated: ${st.statusLabel}"
                        }.onFailure { err ->
                            licMsg = err.message ?: "Activation failed"
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
            ) { Text("Activate Key") }
            if (licMsg.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(licMsg, color = palette.muted, fontSize = 11.sp)
            }
        }

        // Themes
        GlassCard(palette) {
            Text("APPEARANCE · SYNAPS ANDROID v${BuildConfig.VERSION_NAME}", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SynapsThemes.palettes.forEachIndexed { idx, pal ->
                    OutlinedButton(
                        onClick = { onSelectTheme(idx) },
                        border = BorderStroke(1.dp, if (idx == themeIndex) pal.accent else palette.cardBorder)
                    ) { Text(pal.name, color = if (idx == themeIndex) pal.accent else Color.White, fontSize = 11.sp) }
                }
            }
        }

        // Direct Website Feedback
        GlassCard(palette) {
            Text("SEND SUGGESTION / BUG TO ADMIN", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = fbTitle, onValueChange = { fbTitle = it }, placeholder = { Text("Title...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = fbDetails, onValueChange = { fbDetails = it }, placeholder = { Text("Details...") }, modifier = Modifier.fillMaxWidth().height(80.dp))
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    fbMsg = "Sending..."
                    thread {
                        SynapsWebClient.submitFeedback("suggestion", fbTitle, fbDetails, "Android-v${BuildConfig.VERSION_NAME}")
                            .onSuccess { id -> fbMsg = "Sent (#$id)"; fbTitle = ""; fbDetails = "" }
                            .onFailure { err -> fbMsg = err.message ?: "Error" }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
            ) { Text("Send Feedback") }
            if (fbMsg.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(fbMsg, color = palette.muted, fontSize = 11.sp)
            }
        }
    }
}
