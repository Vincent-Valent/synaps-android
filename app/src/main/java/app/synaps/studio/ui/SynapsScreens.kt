package app.synaps.studio.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
    elevated: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (elevated) palette.surfaceElevated else palette.surface,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(palette.cardBorder, Color(0x0EFFFFFF))
            )
        )
    ) {
        Column(modifier = Modifier.padding(15.dp), content = content)
    }
}

@Composable
fun StatusPillBadge(
    label: String,
    color: Color,
    icon: ImageVector? = null,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
        } else {
            Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        }
        Text(
            label,
            color = color,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    valueColor: Color,
    palette: SynapsPalette,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x3D000000))
            .border(1.dp, Color(0x16FFFFFF), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, color = palette.muted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            color = valueColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SegmentedStrip(
    options: List<String>,
    selectedIndex: Int,
    palette: SynapsPalette,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(palette.surface)
            .border(1.dp, palette.cardBorder, CircleShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (selected) palette.accent else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    color = if (selected) Color(0xFF07080B) else palette.muted,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun HomeTab(
    context: Context,
    palette: SynapsPalette,
    shizuku: ShizukuStatus,
    flags: List<FastFlagEntry>,
    unlockFpsProp: Boolean,
    blockTelemetry: Boolean,
    consoleOutput: String,
    availableUpdate: AndroidUpdateManifest?,
    updateProgress: Int?,
    onDownloadAndInstallUpdate: () -> Unit,
    onRefreshStatus: () -> Unit,
    onApplyShizuku: (restartRoblox: Boolean) -> Unit,
    onInspectShizuku: () -> Unit,
    onCleanShizuku: () -> Unit,
    onKillRoblox: () -> Unit,
    onToggleFpsProp: (Boolean) -> Unit,
    onToggleBlockTelemetry: (Boolean) -> Unit,
    onQuickMergePreset: (FlagPreset) -> Unit,
    onRequestVpn: () -> Unit,
    onStopVpn: () -> Unit,
    onStartOverlay: () -> Unit,
    onStopOverlay: () -> Unit,
) {
    val vpn by SynapsVpnService.state.collectAsState()
    val overlayRunning by SynapsOverlayService.running.collectAsState()
    val activeFlagsCount = flags.count { it.enabled }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (availableUpdate != null) {
            GlassCard(palette, elevated = true) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        StatusPillBadge("UPDATE AVAILABLE · v${availableUpdate.version}", palette.ok, Icons.Rounded.RocketLaunch)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            availableUpdate.notes.firstOrNull() ?: "New SYNAPS Android update ready.",
                            color = Color.White,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onDownloadAndInstallUpdate,
                        enabled = updateProgress == null,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.ok, contentColor = Color(0xFF07080B))
                    ) {
                        Text(if (updateProgress != null) "$updateProgress%" else "Update", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                if (updateProgress != null) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(progress = { updateProgress / 100f }, modifier = Modifier.fillMaxWidth(), color = palette.ok)
                }
            }
        }
        // Hero Engine Control Card
        GlassCard(palette, elevated = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(palette.accent.copy(alpha = 0.14f))
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text("FFLAG ENGINE", color = palette.muted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        Text(
                            when {
                                shizuku.permissionGranted -> "Shizuku Connected"
                                shizuku.binderAlive -> "Permission Needed"
                                shizuku.shizukuInstalled -> "Start Shizuku App"
                                else -> "VPN / Proxy Mode Ready"
                            },
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
                IconButton(onClick = onRefreshStatus) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = palette.accent)
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MetricTile("ROBLOX", if (shizuku.robloxInstalled) shizuku.robloxVersion else "Missing", if (shizuku.robloxInstalled) palette.ok else palette.warn, palette, Modifier.weight(1f))
                MetricTile("SHIZUKU", if (shizuku.permissionGranted) "Granted" else if (shizuku.binderAlive) "Waiting" else "Off", if (shizuku.permissionGranted) palette.ok else palette.warn, palette, Modifier.weight(1f))
                MetricTile("STAGED", "$activeFlagsCount flags", palette.accent, palette, Modifier.weight(0.9f))
            }

            Spacer(Modifier.height(12.dp))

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
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                ) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (shizuku.binderAlive) "Authorize Shizuku" else "Install / Open Shizuku", fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x33000000))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Unlock System FPS Limit", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text("debug.graphics.game_default_frame_rate.disabled", color = palette.muted, fontSize = 10.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Switch(checked = unlockFpsProp, onCheckedChange = onToggleFpsProp)
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onApplyShizuku(true) },
                    enabled = shizuku.permissionGranted,
                    modifier = Modifier.weight(1.3f).height(44.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                ) {
                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Apply & Launch", maxLines = 1, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = { onApplyShizuku(false) },
                    enabled = shizuku.permissionGranted,
                    modifier = Modifier.weight(0.9f).height(44.dp),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) {
                    Text("Write", color = Color.White, maxLines = 1)
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onInspectShizuku,
                    enabled = shizuku.permissionGranted,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) { Text("Verify", color = Color.White, fontSize = 12.sp) }
                OutlinedButton(
                    onClick = onCleanShizuku,
                    enabled = shizuku.permissionGranted,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.45f))
                ) { Text("Clean", color = palette.danger, fontSize = 12.sp) }
                OutlinedButton(
                    onClick = onKillRoblox,
                    enabled = shizuku.permissionGranted,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) { Text("Force Stop", color = Color.White, fontSize = 12.sp, maxLines = 1) }
            }
        }

        // One-Tap Mobile Quick Presets Strip
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("ONE-TAP MOBILE TWEAKS", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(horizontal = 4.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PresetsCatalog.presets.forEach { preset ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier
                            .width(156.dp)
                            .clickable { onQuickMergePreset(preset) }
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            StatusPillBadge(preset.category.uppercase(), palette.accent)
                            Spacer(Modifier.height(6.dp))
                            Text(preset.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            Text("+${preset.flags.size} flags", color = palette.ok, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        // Network Proxy & Telemetry Blocker Card
        GlassCard(palette) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = if (vpn.running) palette.ok else palette.accent, modifier = Modifier.size(18.dp))
                    Text("NETWORK PROXY VPN", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
                StatusPillBadge(
                    label = if (vpn.running) "ACTIVE :${vpn.localProxyPort}" else "IDLE",
                    color = if (vpn.running) palette.ok else palette.muted
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MetricTile("BLOCKED", "${vpn.blockedQueries}", palette.ok, palette, Modifier.weight(1f))
                MetricTile("DNS QUERIES", "${vpn.forwardedQueries}", Color.White, palette, Modifier.weight(1f))
                MetricTile("PROXY HITS", "${vpn.proxyRequests}", palette.accent, palette, Modifier.weight(1f))
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.warn.copy(alpha = 0.10f))
                    .border(1.dp, palette.warn.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = palette.warn, modifier = Modifier.size(16.dp))
                Text(
                    "Use Proxy at your own risk — if banned using Proxy, not our fault (no support).",
                    color = palette.warn,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Block 11 Telemetry & Crash Domains", color = Color.White, fontSize = 13.sp)
                Switch(checked = blockTelemetry, onCheckedChange = onToggleBlockTelemetry)
            }

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = if (vpn.running) onStopVpn else onRequestVpn,
                    modifier = Modifier.weight(1.1f).height(42.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (vpn.running) palette.danger else palette.accent,
                        contentColor = Color(0xFF07080B)
                    )
                ) {
                    Text(if (vpn.running) "Stop Proxy VPN" else "Start Proxy VPN", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = { ShizukuInjector.launchRoblox(context) },
                    modifier = Modifier.weight(0.9f).height(42.dp),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Launch", color = Color.White)
                }
            }

            if (vpn.logs.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x55000000))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    vpn.logs.take(5).forEach { line ->
                        Text(line, color = palette.muted, fontSize = 10.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Floating HUD Overlay Card
        GlassCard(palette) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Layers, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Floating Toggle HUD", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Draggable overlay over Roblox for live toggles & macros", color = palette.muted, fontSize = 11.sp)
                    }
                }
                Button(
                    onClick = if (overlayRunning) onStopOverlay else onStartOverlay,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (overlayRunning) palette.danger else palette.accent,
                        contentColor = Color(0xFF07080B)
                    )
                ) {
                    Text(if (overlayRunning) "Stop" else "Start", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (consoleOutput.isNotBlank()) {
            GlassCard(palette) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Terminal, contentDescription = null, tint = palette.muted, modifier = Modifier.size(14.dp))
                    Text("CONSOLE OUTPUT", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
                Spacer(Modifier.height(6.dp))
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
    var subMode by remember { mutableIntStateOf(0) } // 0=Flags, 1=Presets, 2=JSON
    var searchQuery by remember { mutableStateOf("") }
    var prefixFilter by remember { mutableStateOf("All") }
    var flagName by remember { mutableStateOf("") }
    var flagValue by remember { mutableStateOf("") }
    var jsonImportInput by remember { mutableStateOf("") }

    val filteredFlags = remember(flags, searchQuery, prefixFilter) {
        flags.filter { entry ->
            val matchesSearch = searchQuery.isBlank() ||
                entry.name.contains(searchQuery, ignoreCase = true) ||
                entry.value.contains(searchQuery, ignoreCase = true)
            val matchesPrefix = prefixFilter == "All" || entry.name.startsWith(prefixFilter, ignoreCase = true)
            matchesSearch && matchesPrefix
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SegmentedStrip(
            options = listOf("Flags (${flags.size})", "Presets (${PresetsCatalog.presets.size})", "JSON"),
            selectedIndex = subMode,
            palette = palette,
            onSelect = { subMode = it }
        )

        when (subMode) {
            0 -> {
                GlassCard(palette) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = flagName,
                            onValueChange = { flagName = it },
                            placeholder = { Text("FFlag / DFInt / FString...", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.45f)
                        )
                        OutlinedTextField(
                            value = flagValue,
                            onValueChange = { flagValue = it },
                            placeholder = { Text("Value", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.75f)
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
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                        ) { Text("+ Add Flag", fontWeight = FontWeight.SemiBold) }

                        OutlinedButton(
                            onClick = {
                                val (cleaned, removed) = FastFlagEngine.debloatAndDeduplicate(flags)
                                onUpdateFlags(cleaned)
                                onMessage("Debloated $removed telemetry/duplicate flags")
                            },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, palette.cardBorder)
                        ) { Text("Debloat", color = Color.White, fontSize = 12.sp) }
                    }
                }

                // Search & Prefix filter chips
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    placeholder = { Text("Search ${flags.size} flags...", fontSize = 12.sp) },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("All", "FFlag", "DFFlag", "DFInt", "FInt", "FString", "DFString").forEach { pf ->
                        val active = prefixFilter == pf
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) palette.accent else palette.surface)
                                .border(1.dp, palette.cardBorder, CircleShape)
                                .clickable { prefixFilter = pf }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(pf, color = if (active) Color(0xFF07080B) else palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(filteredFlags, key = { it.name }) { row ->
                        val pfx = FastFlagEngine.detectPrefix(row.name) ?: "Custom"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(palette.accent.copy(alpha = 0.14f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(pfx, color = palette.accent, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            row.name,
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(row.value, color = if (row.enabled) palette.ok else palette.muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = row.enabled,
                                        onCheckedChange = { checked ->
                                            onUpdateFlags(flags.map { if (it.name == row.name) it.copy(enabled = checked) else it })
                                        }
                                    )
                                    IconButton(onClick = {
                                        onUpdateFlags(flags.filterNot { it.name == row.name })
                                    }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = palette.danger, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(PresetsCatalog.presets, key = { it.id }) { preset ->
                        GlassCard(palette) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                StatusPillBadge(preset.category.uppercase(), palette.accent)
                                Text("${preset.flags.size} flags", color = palette.ok, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(preset.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(preset.subtitle, color = palette.muted, fontSize = 12.sp)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val map = LinkedHashMap<String, FastFlagEntry>()
                                        flags.forEach { map[it.name] = it }
                                        preset.flags.forEach { map[it.name] = it }
                                        onUpdateFlags(map.values.toList())
                                        onMessage("Merged ${preset.title}")
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                                ) { Text("Merge Pack", fontWeight = FontWeight.SemiBold) }
                                OutlinedButton(
                                    onClick = {
                                        onUpdateFlags(preset.flags)
                                        onMessage("Replaced flags with ${preset.title}")
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, palette.cardBorder)
                                ) { Text("Load Only", color = Color.White) }
                            }
                        }
                    }
                }
            }

            2 -> {
                val previewJson = remember(flags) { FastFlagEngine.toClientAppSettingsJson(flags, true) }
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassCard(palette) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("IMPORT / MERGE JSON", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(previewJson))
                                    onMessage("Copied ClientAppSettings.json")
                                },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, palette.cardBorder)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy Active", color = Color.White, fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = jsonImportInput,
                            onValueChange = { jsonImportInput = it },
                            placeholder = { Text("Paste ClientAppSettings.json here...", fontSize = 12.sp) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(110.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                runCatching { FastFlagEngine.parseClientAppSettingsJson(jsonImportInput) }
                                    .onSuccess { parsed ->
                                        val map = LinkedHashMap<String, FastFlagEntry>()
                                        flags.forEach { map[it.name] = it }
                                        parsed.forEach { map[it.name] = it }
                                        onUpdateFlags(map.values.toList())
                                        jsonImportInput = ""
                                        subMode = 0
                                        onMessage("Merged ${parsed.size} flags")
                                    }
                                    .onFailure { onMessage("Invalid JSON: ${it.message}") }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                        ) { Text("Merge JSON Into Active Flags") }
                    }

                    GlassCard(palette) {
                        Text("ACTIVE CLIENTAPPSETTINGS.JSON PREVIEW", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        Spacer(Modifier.height(6.dp))
                        Text(previewJson, color = Color(0xFFD4D8E4), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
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
    var mode by remember { mutableIntStateOf(0) }
    var placeId by remember { mutableStateOf(initialPlaceId) }
    var servers by remember { mutableStateOf<List<RobloxServerInfo>>(emptyList()) }
    var packs by remember { mutableStateOf<List<CommunityPackItem>>(emptyList()) }
    var statusMsg by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val quickGames = listOf(
        "Blox Fruits" to "2753915549",
        "TSB" to "10449761463",
        "Rivals" to "17625359962",
        "Blade Ball" to "13772394625",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SegmentedStrip(
            options = listOf("Server Hopper", "Community Packs"),
            selectedIndex = mode,
            palette = palette,
            onSelect = { mode = it }
        )

        if (mode == 0) {
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(palette) {
                    Text("QUICK PLACE IDS", color = palette.muted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        quickGames.forEach { (gName, gId) ->
                            val selected = placeId == gId
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) palette.accent else palette.surfaceElevated)
                                    .border(1.dp, palette.cardBorder, CircleShape)
                                    .clickable { placeId = gId; onSavePlaceId(gId) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(gName, color = if (selected) Color(0xFF07080B) else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = placeId,
                        onValueChange = { placeId = it; onSavePlaceId(it) },
                        label = { Text("Roblox Place ID") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                busy = true; statusMsg = "Scanning public servers..."
                                thread {
                                    runCatching { ServerHopper.fetchServers(placeId, quietFirst = true) }
                                        .onSuccess { servers = it; statusMsg = "Found ${it.size} quiet/open servers" }
                                        .onFailure { statusMsg = "Lookup failed: ${it.message}" }
                                    busy = false
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                        ) { Text("Find Quiet") }
                        OutlinedButton(
                            onClick = { ServerHopper.joinDeepLink(context, placeId) },
                            modifier = Modifier.weight(1f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, palette.cardBorder)
                        ) { Text("Quick Join", color = Color.White) }
                    }
                    if (statusMsg.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(statusMsg, color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                }

                servers.take(15).forEach { srv ->
                    GlassCard(palette) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { ServerHopper.joinDeepLink(context, placeId, srv.jobId) },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("${srv.playing} / ${srv.maxPlayers} players", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("Job ${srv.jobId.take(14)}...", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPillBadge(
                                    label = "${srv.pingMs}ms",
                                    color = if (srv.pingMs in 1..110) palette.ok else palette.warn
                                )
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Join", tint = palette.accent)
                            }
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(palette) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("SYNAPS COMMUNITY HUB", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Text("Sync verified user flag packs live", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                        Button(
                            onClick = {
                                busy = true; statusMsg = "Syncing packs..."
                                thread {
                                    runCatching { SynapsWebClient.fetchCommunityPacks() }
                                        .onSuccess { packs = it; statusMsg = "Loaded ${it.size} packs" }
                                        .onFailure { statusMsg = "Sync error: ${it.message}" }
                                    busy = false
                                }
                            },
                            enabled = !busy,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                        ) { Text("Sync") }
                    }
                    if (statusMsg.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(statusMsg, color = palette.muted, fontSize = 11.sp)
                    }
                }

                packs.take(15).forEach { pk ->
                    GlassCard(palette) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatusPillBadge(pk.gameName, palette.accent)
                            Text("${pk.flagCount} flags", color = palette.ok, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(pk.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("by ${pk.authorLabel} · ${pk.downloads} uses", color = palette.muted, fontSize = 11.sp)
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                runCatching { FastFlagEngine.parseClientAppSettingsJson(pk.flagsJson) }
                                    .onSuccess { list -> onImportPack(list, pk.title) }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                        ) { Text("Import to Editor", fontSize = 12.sp) }
                    }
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
    availableUpdate: AndroidUpdateManifest?,
    updateProgress: Int?,
    updateStatusMsg: String,
    onCheckUpdates: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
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
        GlassCard(palette) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Text("SILENT TOGGLES & TOUCH MACROS", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
            Spacer(Modifier.height(8.dp))
            toggles.forEach { rule ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(rule.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("${rule.flagName} = ${if (rule.activeB) rule.valueB else rule.valueA}", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                    OutlinedButton(
                        onClick = { onToggleRuleFlip(rule) },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, palette.cardBorder)
                    ) { Text(if (rule.activeB) "Set A" else "Set B", color = palette.accent, fontSize = 11.sp) }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = if (a11yConnected) palette.ok else palette.warn, modifier = Modifier.size(16.dp))
                    Text(
                        "Accessibility Service: ${if (a11yConnected) "Ready" else "Off"}",
                        color = if (a11yConnected) palette.ok else palette.warn,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) { Text("Settings", color = Color.White, fontSize = 11.sp) }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val svc = SynapsAccessibilityService.instance
                    if (svc != null) {
                        if (macroRunning) svc.stopMacroLoop()
                        else macros.firstOrNull()?.let { svc.startTapMacro(it.xFraction, it.yFraction, it.intervalMs) }
                    }
                },
                enabled = a11yConnected,
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = if (macroRunning) palette.danger else palette.accent, contentColor = Color(0xFF07080B))
            ) { Text(if (macroRunning) "Stop Auto-Tap Macro" else "Start Auto-Tap Macro", fontWeight = FontWeight.SemiBold) }
        }

        GlassCard(palette) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Key, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                    Text("LICENSE KEY", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
                StatusPillBadge(license.statusLabel, if (license.proUnlocked) palette.ok else palette.muted)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                placeholder = { Text("XXXX-XXXX-XXXX") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    licMsg = "Verifying..."
                    thread {
                        SynapsWebClient.activateLicense(keyInput, repo.getOrCreateDeviceId())
                            .onSuccess { st -> repo.saveLicenseState(st); onUpdateLicense(st); licMsg = "Activated: ${st.statusLabel}" }
                            .onFailure { err -> licMsg = err.message ?: "Activation failed" }
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
            ) { Text("Activate Key") }
            if (licMsg.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(licMsg, color = palette.muted, fontSize = 11.sp)
            }
        }

        GlassCard(palette) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Text("THEME STUDIO · v${BuildConfig.VERSION_NAME}", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                SynapsThemes.palettes.forEachIndexed { idx, pal ->
                    val selected = idx == themeIndex
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) pal.surfaceElevated else pal.surface)
                            .border(1.5.dp, if (selected) pal.accent else palette.cardBorder, CircleShape)
                            .clickable { onSelectTheme(idx) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(Modifier.size(14.dp).clip(CircleShape).background(pal.accent))
                        Text(pal.name, color = if (selected) pal.accent else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        GlassCard(palette) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                    Text("AUTO-UPDATES · v${BuildConfig.VERSION_NAME}", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
                StatusPillBadge(
                    if (availableUpdate != null) "v${availableUpdate.version} READY" else "CURRENT",
                    if (availableUpdate != null) palette.ok else palette.muted
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onCheckUpdates,
                    enabled = updateProgress == null,
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, palette.cardBorder)
                ) { Text("Check Updates", color = Color.White, fontSize = 12.sp) }
                if (availableUpdate != null) {
                    Button(
                        onClick = onDownloadAndInstallUpdate,
                        enabled = updateProgress == null,
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.ok, contentColor = Color(0xFF07080B))
                    ) { Text(if (updateProgress != null) "Downloading $updateProgress%" else "Install v${availableUpdate.version}", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
            }
            if (updateProgress != null) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(progress = { updateProgress / 100f }, modifier = Modifier.fillMaxWidth(), color = palette.ok)
            }
            if (updateStatusMsg.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(updateStatusMsg, color = palette.muted, fontSize = 11.sp)
            }
        }

        GlassCard(palette) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Feedback, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Text("SUGGESTIONS & BUGS → ADMIN", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = fbTitle, onValueChange = { fbTitle = it }, placeholder = { Text("Short title...") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = fbDetails, onValueChange = { fbDetails = it }, placeholder = { Text("Idea, suggestion, or bug details...") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().height(84.dp))
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    fbMsg = "Sending..."
                    thread {
                        SynapsWebClient.submitFeedback("suggestion", fbTitle, fbDetails, "Android-v${BuildConfig.VERSION_NAME}")
                            .onSuccess { id -> fbMsg = "Sent to Admin (#$id)"; fbTitle = ""; fbDetails = "" }
                            .onFailure { err -> fbMsg = err.message ?: "Error" }
                    }
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
            ) { Text("Send Feedback") }
            if (fbMsg.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(fbMsg, color = palette.muted, fontSize = 11.sp)
            }
        }
    }
}
