package app.synaps.studio

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.synaps.studio.data.*
import app.synaps.studio.service.SynapsOverlayService
import app.synaps.studio.service.SynapsVpnService
import app.synaps.studio.ui.*
import rikka.shizuku.Shizuku
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {

    private lateinit var repo: SynapsRepository
    private val shizukuStatusState = mutableStateOf(ShizukuStatus())
    private val snackbarMessage = mutableStateOf("")
    private val availableUpdateState = mutableStateOf<AndroidUpdateManifest?>(null)
    private val updateProgressState = mutableStateOf<Int?>(null)
    private val updateStatusMsgState = mutableStateOf("")
    private var pendingFlagsCallback: ((List<FastFlagEntry>, Boolean) -> Unit)? = null
    private var pendingImportReplaceMode = false
    private var pendingExportJson: String = "{}"

    private val permListener = Shizuku.OnRequestPermissionResultListener { _, _ -> refreshShizuku() }
    private val binderListener = Shizuku.OnBinderReceivedListener { refreshShizuku() }
    private val binderDeadListener = Shizuku.OnBinderDeadListener { refreshShizuku() }

    private val vpnLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            startVpnServiceNow()
        } else {
            snackbarMessage.value = "VPN permission declined."
        }
    }

    private val overlayLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (Settings.canDrawOverlays(this)) {
            startOverlayServiceNow()
        } else {
            snackbarMessage.value = "Overlay permission required for Floating HUD."
        }
    }

    private val importFileLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
        }.onSuccess { text ->
            runCatching { FastFlagEngine.parseFlexibleFlagsInput(text) }
                .onSuccess { parsed ->
                    if (parsed.isEmpty()) {
                        snackbarMessage.value = "No valid flags found in selected file"
                    } else {
                        pendingFlagsCallback?.invoke(parsed, pendingImportReplaceMode)
                        snackbarMessage.value = "Imported ${parsed.size} flags from file"
                    }
                }
                .onFailure { snackbarMessage.value = "Invalid flag file: ${it.message}" }
        }.onFailure {
            snackbarMessage.value = "Could not read file: ${it.message}"
        }
    }

    private val exportFileLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        runCatching {
            contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(pendingExportJson) }
        }.onSuccess {
            snackbarMessage.value = "Saved ClientAppSettings.json"
        }.onFailure {
            snackbarMessage.value = "Export failed: ${it.message}"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = SynapsRepository(this)
        Shizuku.addRequestPermissionResultListener(permListener)
        Shizuku.addBinderReceivedListenerSticky(binderListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        refreshShizuku()
        triggerUpdateCheck(silent = true)

        setContent {
            var themeIdx by remember { mutableIntStateOf(repo.themeIndex.coerceIn(0, SynapsThemes.palettes.lastIndex)) }
            val palette = SynapsThemes.palettes[themeIdx]
            var activeTab by remember { mutableIntStateOf(0) }
            var flags by remember { mutableStateOf(repo.loadFlags()) }
            var toggles by remember { mutableStateOf(repo.loadToggles()) }
            val macros = remember { repo.loadMacros() }
            var unlockFpsProp by remember { mutableStateOf(repo.unlockFpsProp) }
            var blockTelemetry by remember { mutableStateOf(repo.blockTelemetry) }
            var consoleLog by remember { mutableStateOf("") }
            var license by remember { mutableStateOf(repo.getLicenseState()) }
            val shizuku by shizukuStatusState
            val bannerMsg by snackbarMessage
            val availableUpdate by availableUpdateState
            val updateProgress by updateProgressState
            val updateStatusMsg by updateStatusMsgState

            val navItems = listOf(
                "Home" to Icons.Rounded.Home,
                "Editor" to Icons.Rounded.Tune,
                "Hopper" to Icons.Rounded.Public,
                "Tools" to Icons.Rounded.Settings,
            )

            SynapsTheme(palette) {
                Scaffold(
                    containerColor = palette.bg,
                    topBar = {
                        Surface(color = palette.bg) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(palette.surfaceElevated)
                                                .border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                        Column {
                                            Text("SYNAPS", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, letterSpacing = 2.4.sp)
                                            Text("v${BuildConfig.VERSION_NAME} · ${license.statusLabel}", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                        }
                                    }
                                    if (bannerMsg.isNotBlank()) {
                                        StatusPillBadge(bannerMsg, palette.ok)
                                    } else {
                                        StatusPillBadge(
                                            if (shizuku.permissionGranted) "SHIZUKU OK" else "MOBILE",
                                            if (shizuku.permissionGranted) palette.ok else palette.muted
                                        )
                                    }
                                }
                                HorizontalDivider(color = Color(0x16FFFFFF))
                            }
                        }
                    },
                    bottomBar = {
                        Column {
                            HorizontalDivider(color = Color(0x16FFFFFF))
                            NavigationBar(containerColor = palette.surface) {
                                navItems.forEachIndexed { idx, (label, icon) ->
                                    NavigationBarItem(
                                        selected = activeTab == idx,
                                        onClick = { activeTab = idx },
                                        icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp)) },
                                        label = { Text(label, fontSize = 11.sp, fontWeight = if (activeTab == idx) FontWeight.Bold else FontWeight.Medium) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = Color(0xFF07080B),
                                            selectedTextColor = Color.White,
                                            indicatorColor = palette.accent,
                                            unselectedIconColor = palette.muted,
                                            unselectedTextColor = palette.muted,
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPad ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPad).background(palette.bg)) {
                        when (activeTab) {
                            0 -> HomeTab(
                                context = this@MainActivity,
                                palette = palette,
                                shizuku = shizuku,
                                flags = flags,
                                unlockFpsProp = unlockFpsProp,
                                blockTelemetry = blockTelemetry,
                                consoleOutput = consoleLog,
                                availableUpdate = availableUpdate,
                                updateProgress = updateProgress,
                                onDownloadAndInstallUpdate = { downloadAndInstallAvailableUpdate() },
                                onRefreshStatus = { refreshShizuku() },
                                onApplyShizuku = { restart ->
                                    consoleLog = "Applying flags via Shizuku..."
                                    thread {
                                        val res = ShizukuInjector.applyFastFlags(this@MainActivity, flags, unlockFpsProp, restart)
                                        runOnUiThread { consoleLog = res.output }
                                    }
                                },
                                onInspectShizuku = {
                                    consoleLog = "Reading active flags..."
                                    thread {
                                        val res = ShizukuInjector.inspectActiveFlags()
                                        runOnUiThread { consoleLog = res.output }
                                    }
                                },
                                onCleanShizuku = {
                                    consoleLog = "Cleaning Android flags..."
                                    thread {
                                        val res = ShizukuInjector.removeAllFlags(true)
                                        runOnUiThread { consoleLog = res.output }
                                    }
                                },
                                onKillRoblox = {
                                    thread {
                                        val res = ShizukuInjector.killRoblox()
                                        runOnUiThread { consoleLog = res.output }
                                    }
                                },
                                onToggleFpsProp = {
                                    unlockFpsProp = it
                                    repo.unlockFpsProp = it
                                },
                                onToggleBlockTelemetry = {
                                    blockTelemetry = it
                                    repo.blockTelemetry = it
                                    SynapsVpnService.updateLivePayload(flags, it)
                                },
                                onQuickMergePreset = { preset ->
                                    val map = LinkedHashMap<String, FastFlagEntry>()
                                    flags.forEach { map[it.name] = it }
                                    preset.flags.forEach { map[it.name] = it }
                                    val merged = map.values.toList()
                                    flags = merged
                                    repo.saveFlags(merged)
                                    SynapsVpnService.updateLivePayload(merged, blockTelemetry)
                                    snackbarMessage.value = "+${preset.flags.size} flags (${preset.category})"
                                },
                                onRequestVpn = {
                                    val prep = VpnService.prepare(this@MainActivity)
                                    if (prep != null) vpnLauncher.launch(prep) else startVpnServiceNow()
                                },
                                onStopVpn = {
                                    startService(Intent(this@MainActivity, SynapsVpnService::class.java).apply {
                                        action = SynapsVpnService.ACTION_STOP
                                    })
                                },
                                onStartOverlay = {
                                    if (Settings.canDrawOverlays(this@MainActivity)) {
                                        startOverlayServiceNow()
                                    } else {
                                        overlayLauncher.launch(
                                            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                                        )
                                    }
                                },
                                onStopOverlay = {
                                    startService(Intent(this@MainActivity, SynapsOverlayService::class.java).apply {
                                        action = SynapsOverlayService.ACTION_STOP
                                    })
                                },
                            )
                            1 -> EditorTab(
                                palette = palette,
                                flags = flags,
                                onUpdateFlags = { next ->
                                    flags = next
                                    repo.saveFlags(next)
                                    SynapsVpnService.updateLivePayload(next, blockTelemetry)
                                },
                                onImportFileRequest = { replaceMode ->
                                    pendingImportReplaceMode = replaceMode
                                    pendingFlagsCallback = { imported, replace ->
                                        val next = if (replace) {
                                            imported
                                        } else {
                                            val map = LinkedHashMap<String, FastFlagEntry>()
                                            flags.forEach { map[it.name] = it }
                                            imported.forEach { map[it.name] = it }
                                            map.values.toList()
                                        }
                                        flags = next
                                        repo.saveFlags(next)
                                        SynapsVpnService.updateLivePayload(next, blockTelemetry)
                                    }
                                    importFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                onExportFileRequest = { jsonText ->
                                    pendingExportJson = jsonText
                                    exportFileLauncher.launch("ClientAppSettings.json")
                                },
                                onShareJsonRequest = { jsonText ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "SYNAPS ClientAppSettings.json")
                                        putExtra(Intent.EXTRA_TEXT, jsonText)
                                    }
                                    startActivity(Intent.createChooser(shareIntent, "Share FastFlags JSON"))
                                },
                                onMessage = { snackbarMessage.value = it }
                            )
                            2 -> HopperAndHubTab(
                                context = this@MainActivity,
                                palette = palette,
                                initialPlaceId = repo.lastPlaceId,
                                onSavePlaceId = { repo.lastPlaceId = it },
                                onImportPack = { imported, title ->
                                    val map = LinkedHashMap<String, FastFlagEntry>()
                                    flags.forEach { map[it.name] = it }
                                    imported.forEach { map[it.name] = it }
                                    val merged = map.values.toList()
                                    flags = merged
                                    repo.saveFlags(merged)
                                    SynapsVpnService.updateLivePayload(merged, blockTelemetry)
                                    snackbarMessage.value = "Loaded $title"
                                    activeTab = 1
                                }
                            )
                            3 -> ToolsAndSettingsTab(
                                context = this@MainActivity,
                                palette = palette,
                                themeIndex = themeIdx,
                                toggles = toggles,
                                macros = macros,
                                license = license,
                                availableUpdate = availableUpdate,
                                updateProgress = updateProgress,
                                updateStatusMsg = updateStatusMsg,
                                onCheckUpdates = { triggerUpdateCheck(silent = false) },
                                onDownloadAndInstallUpdate = { downloadAndInstallAvailableUpdate() },
                                onSelectTheme = { idx ->
                                    themeIdx = idx
                                    repo.themeIndex = idx
                                },
                                onToggleRuleFlip = { rule ->
                                    val nextToggles = toggles.map {
                                        if (it.id == rule.id) it.copy(activeB = !it.activeB) else it
                                    }
                                    toggles = nextToggles
                                    repo.saveToggles(nextToggles)
                                    val updated = nextToggles.first { it.id == rule.id }
                                    val valStr = if (updated.activeB) updated.valueB else updated.valueA
                                    val nextFlags = flags.toMutableList()
                                    val fi = nextFlags.indexOfFirst { it.name == updated.flagName }
                                    if (fi >= 0) nextFlags[fi] = nextFlags[fi].copy(value = valStr, enabled = true)
                                    else nextFlags.add(FastFlagEntry(updated.flagName, valStr, true))
                                    flags = nextFlags
                                    repo.saveFlags(nextFlags)
                                    SynapsVpnService.updateLivePayload(nextFlags, blockTelemetry)
                                    if (shizuku.permissionGranted) {
                                        thread { ShizukuInjector.applyFastFlags(this@MainActivity, nextFlags, unlockFpsProp, false) }
                                    }
                                    snackbarMessage.value = "${updated.label}: $valStr"
                                },
                                onUpdateLicense = { license = it }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshShizuku()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permListener)
        Shizuku.removeBinderReceivedListener(binderListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        super.onDestroy()
    }

    private fun refreshShizuku() {
        shizukuStatusState.value = ShizukuInjector.queryStatus(this)
    }

    private fun triggerUpdateCheck(silent: Boolean) {
        if (!silent) updateStatusMsgState.value = "Checking for updates..."
        thread {
            UpdateManager.checkForUpdate(BuildConfig.VERSION_NAME)
                .onSuccess { manifest ->
                    runOnUiThread {
                        availableUpdateState.value = manifest
                        updateStatusMsgState.value = if (manifest != null) {
                            "Update v${manifest.version} available (${manifest.source})"
                        } else if (!silent) {
                            "Up to date (v${BuildConfig.VERSION_NAME})"
                        } else {
                            ""
                        }
                    }
                }
                .onFailure { err ->
                    if (!silent) {
                        runOnUiThread {
                            updateStatusMsgState.value = "Check failed: ${err.message}"
                        }
                    }
                }
        }
    }

    private fun downloadAndInstallAvailableUpdate() {
        val manifest = availableUpdateState.value ?: return
        updateProgressState.value = 0
        updateStatusMsgState.value = "Downloading v${manifest.version}..."
        thread {
            UpdateManager.downloadApkAndVerify(this, manifest) { pct ->
                runOnUiThread { updateProgressState.value = pct }
            }.onSuccess { apkFile ->
                runOnUiThread {
                    updateProgressState.value = null
                    val launched = UpdateManager.installApk(this, apkFile)
                    updateStatusMsgState.value = if (launched) {
                        "Installer launched for v${manifest.version}"
                    } else {
                        "Grant 'Install unknown apps' permission, then tap Install again"
                    }
                }
            }.onFailure { err ->
                runOnUiThread {
                    updateProgressState.value = null
                    updateStatusMsgState.value = "Update failed: ${err.message}"
                }
            }
        }
    }

    private fun startVpnServiceNow() {
        val intent = Intent(this, SynapsVpnService::class.java).apply {
            action = SynapsVpnService.ACTION_START
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
    }

    private fun startOverlayServiceNow() {
        val intent = Intent(this, SynapsOverlayService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
    }
}
