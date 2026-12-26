package app.synaps.studio.ui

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.synaps.studio.data.*

@Composable
fun EditorStudioTab(
    palette: SynapsPalette,
    flags: List<FastFlagEntry>,
    onUpdateFlags: (List<FastFlagEntry>) -> Unit,
    onImportFileRequest: (replaceMode: Boolean) -> Unit,
    onExportFileRequest: (jsonText: String) -> Unit,
    onShareJsonRequest: (jsonText: String) -> Unit,
    onMessage: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var subMode by remember { mutableIntStateOf(0) } // 0=Editor, 1=Library, 2=Presets, 3=Files/JSON
    var searchQuery by remember { mutableStateOf("") }
    var prefixFilter by remember { mutableStateOf("All") }
    var selectedPrefix by remember { mutableStateOf("Auto") }
    var flagName by remember { mutableStateOf("") }
    var flagValue by remember { mutableStateOf("") }
    var composerExpanded by remember { mutableStateOf(true) }
    var showMoreMenu by remember { mutableStateOf(false) }

    // Library filtering
    var libQuery by remember { mutableStateOf("") }
    var libCategory by remember { mutableStateOf("All") }
    var libPrefix by remember { mutableStateOf("All") }

    // Files / JSON controls
    var jsonImportInput by remember { mutableStateOf("") }
    var replaceOnImport by remember { mutableStateOf(false) }

    // Edit Dialog state
    var editingEntry by remember { mutableStateOf<FastFlagEntry?>(null) }

    val filteredFlags = remember(flags, searchQuery, prefixFilter) {
        flags.filter { entry ->
            val matchesSearch = searchQuery.isBlank() ||
                entry.name.contains(searchQuery, ignoreCase = true) ||
                entry.value.contains(searchQuery, ignoreCase = true)
            val matchesPrefix = prefixFilter == "All" || entry.name.startsWith(prefixFilter, ignoreCase = true)
            matchesSearch && matchesPrefix
        }
    }

    val filteredLibrary = remember(libQuery, libCategory, libPrefix) {
        FFlagLibraryCatalog.items.filter { item ->
            val mCat = libCategory == "All" || item.category.equals(libCategory, ignoreCase = true)
            val mPfx = libPrefix == "All" || item.prefix.equals(libPrefix, ignoreCase = true)
            val mQ = libQuery.isBlank() ||
                item.name.contains(libQuery, ignoreCase = true) ||
                item.description.contains(libQuery, ignoreCase = true)
            mCat && mPfx && mQ
        }
    }

    val prefixChoices = listOf("Auto", "FFlag", "DFFlag", "SFFlag", "FInt", "DFInt", "FString", "DFString", "FLog", "DFLog")
    val quickValues = listOf("true", "false", "0", "1", "60", "120", "144", "240", "360", "9999")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SegmentedStrip(
            options = listOf(
                "Flags (${flags.size})",
                "Library (${FFlagLibraryCatalog.items.size})",
                "Presets (${PresetsCatalog.presets.size})",
                "Files"
            ),
            selectedIndex = subMode,
            palette = palette,
            onSelect = { subMode = it }
        )

        when (subMode) {
            0 -> {
                // Toolbar row: Toggle Composer, Quick Import File, Export File, More Options
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { composerExpanded = !composerExpanded },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, if (composerExpanded) palette.accent else palette.cardBorder),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(if (composerExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.Add, null, tint = palette.accent, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (composerExpanded) "Hide" else "Add Flag", color = Color.White, fontSize = 11.sp)
                    }

                    OutlinedButton(
                        onClick = { onImportFileRequest(false) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Rounded.FileOpen, null, tint = palette.ok, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Import", color = Color.White, fontSize = 11.sp)
                    }

                    OutlinedButton(
                        onClick = { onExportFileRequest(FastFlagEngine.toClientAppSettingsJson(flags, true)) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Rounded.Save, null, tint = palette.accent, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export", color = Color.White, fontSize = 11.sp)
                    }

                    Spacer(Modifier.weight(1f))

                    Box {
                        OutlinedButton(
                            onClick = { showMoreMenu = true },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(Icons.Rounded.MoreVert, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("Options", color = Color.White, fontSize = 11.sp)
                        }
                        DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Enable All (${flags.size})") },
                                leadingIcon = { Icon(Icons.Rounded.CheckCircleOutline, null) },
                                onClick = {
                                    showMoreMenu = false
                                    onUpdateFlags(flags.map { it.copy(enabled = true) })
                                    onMessage("Enabled all ${flags.size} flags")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Disable All") },
                                leadingIcon = { Icon(Icons.Rounded.Block, null) },
                                onClick = {
                                    showMoreMenu = false
                                    onUpdateFlags(flags.map { it.copy(enabled = false) })
                                    onMessage("Disabled all flags")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Normalize Types & Prefixes") },
                                leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, null) },
                                onClick = {
                                    showMoreMenu = false
                                    onUpdateFlags(FastFlagEngine.normalizeEntryList(flags))
                                    onMessage("Normalized all values by prefix")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Debloat Telemetry & Duplicates") },
                                leadingIcon = { Icon(Icons.Rounded.CleaningServices, null) },
                                onClick = {
                                    showMoreMenu = false
                                    val (cleaned, removed) = FastFlagEngine.debloatAndDeduplicate(flags)
                                    onUpdateFlags(cleaned)
                                    onMessage("Removed $removed bloat/duplicate entries")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Remove Disabled Rows") },
                                leadingIcon = { Icon(Icons.Rounded.DeleteSweep, null) },
                                onClick = {
                                    showMoreMenu = false
                                    val kept = flags.filter { it.enabled }
                                    onUpdateFlags(kept)
                                    onMessage("Kept ${kept.size} enabled flags")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Share ClientAppSettings.json") },
                                leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                onClick = {
                                    showMoreMenu = false
                                    onShareJsonRequest(FastFlagEngine.toClientAppSettingsJson(flags, true))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Reset to Default Flags", color = palette.danger) },
                                leadingIcon = { Icon(Icons.Rounded.Restore, null, tint = palette.danger) },
                                onClick = {
                                    showMoreMenu = false
                                    val defaults = listOf(
                                        FastFlagEntry("DFIntTaskSchedulerTargetFps", "9999", true),
                                        FastFlagEntry("FFlagEnableAndroidVsync", "false", true),
                                        FastFlagEntry("FFlagDebugDisableTelemetryV2Counter", "true", true),
                                    )
                                    onUpdateFlags(defaults)
                                    onMessage("Reset editor to clean defaults")
                                }
                            )
                        }
                    }
                }

                if (composerExpanded) {
                    GlassCard(palette) {
                        Text("PREFIX BUILDER", color = palette.muted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            prefixChoices.forEach { pfx ->
                                val active = selectedPrefix == pfx
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) palette.accent else palette.surfaceElevated)
                                        .border(1.dp, if (active) palette.accent else palette.cardBorder, CircleShape)
                                        .clickable { selectedPrefix = pfx }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        pfx,
                                        color = if (active) Color(0xFF07080B) else Color.White,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = flagName,
                                onValueChange = { flagName = it },
                                placeholder = { Text(if (selectedPrefix == "Auto") "FFlagDebugSkyGray..." else "Flag name body...", fontSize = 12.sp) },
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
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            quickValues.forEach { qv ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0x3D000000))
                                        .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(8.dp))
                                        .clickable { flagValue = qv }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(qv, color = palette.ok, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val fullName = FastFlagEngine.applyPrefix(flagName, selectedPrefix)
                                    val v = flagValue.trim().ifEmpty {
                                        FFlagLibraryCatalog.findByName(fullName)?.recommendedValue ?: ""
                                    }
                                    if (fullName.isNotEmpty() && v.isNotEmpty()) {
                                        val next = flags.toMutableList()
                                        val idx = next.indexOfFirst { it.name.equals(fullName, ignoreCase = true) }
                                        if (idx >= 0) next[idx] = FastFlagEntry(fullName, v, true)
                                        else next.add(0, FastFlagEntry(fullName, v, true))
                                        onUpdateFlags(next)
                                        onMessage("Saved $fullName = $v")
                                        flagName = ""
                                        flagValue = ""
                                    } else {
                                        onMessage("Enter both a flag name and value")
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                            ) { Text("+ Save Flag", fontWeight = FontWeight.SemiBold) }

                            OutlinedButton(
                                onClick = { subMode = 1 },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, palette.cardBorder)
                            ) { Text("Browse Library", color = Color.White, fontSize = 12.sp) }
                        }
                    }
                }

                // Search & Prefix filter chips
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    placeholder = { Text("Search ${flags.size} active flags...", fontSize = 12.sp) },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("All", "FFlag", "DFFlag", "DFInt", "FInt", "FString", "DFString", "FLog").forEach { pf ->
                        val active = prefixFilter == pf
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) palette.accent else palette.surface)
                                .border(1.dp, palette.cardBorder, CircleShape)
                                .clickable { prefixFilter = pf }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(pf, color = if (active) Color(0xFF07080B) else palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(filteredFlags, key = { it.name }) { row ->
                        val pfx = FastFlagEngine.detectPrefix(row.name) ?: "Custom"
                        val libRef = FFlagLibraryCatalog.findByName(row.name)
                        val isBool = FastFlagEngine.isBooleanEntry(row.name, row.value)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier.clickable { editingEntry = row }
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
                                            color = if (row.enabled) Color.White else palette.muted,
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (row.enabled) palette.ok.copy(alpha = 0.14f) else Color(0x22FFFFFF))
                                                .clickable {
                                                    if (isBool) {
                                                        val flipped = FastFlagEngine.flipBooleanValue(row.value)
                                                        onUpdateFlags(flags.map { if (it.name == row.name) it.copy(value = flipped) else it })
                                                    } else {
                                                        editingEntry = row
                                                    }
                                                }
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                if (isBool) "${row.value} ⇄" else row.value,
                                                color = if (row.enabled) palette.ok else palette.muted,
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (libRef != null) {
                                            Text(
                                                "def:${libRef.defaultValue}",
                                                color = palette.muted,
                                                fontSize = 10.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { editingEntry = row },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Flag", tint = palette.accent, modifier = Modifier.size(16.dp))
                                    }
                                    Switch(
                                        checked = row.enabled,
                                        onCheckedChange = { checked ->
                                            onUpdateFlags(flags.map { if (it.name == row.name) it.copy(enabled = checked) else it })
                                        }
                                    )
                                    IconButton(
                                        onClick = { onUpdateFlags(flags.filterNot { it.name == row.name }) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = palette.danger, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // FFLAG LIBRARY TAB (with Prefix, Default Value, Recommended Value, Category filter)
                OutlinedTextField(
                    value = libQuery,
                    onValueChange = { libQuery = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    placeholder = { Text("Search ${FFlagLibraryCatalog.items.size} library flags & defaults...", fontSize = 12.sp) },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("All", "Performance", "Graphics", "LOD", "Network", "HUD", "UI", "Privacy").forEach { cat ->
                        val active = libCategory == cat
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) palette.accent else palette.surface)
                                .border(1.dp, palette.cardBorder, CircleShape)
                                .clickable { libCategory = cat }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(cat, color = if (active) Color(0xFF07080B) else palette.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("All", "FFlag", "DFFlag", "DFInt", "FInt", "FString").forEach { pfx ->
                        val active = libPrefix == pfx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) palette.surfaceElevated else Color.Transparent)
                                .border(1.dp, if (active) palette.accent else palette.cardBorder, RoundedCornerShape(8.dp))
                                .clickable { libPrefix = pfx }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(pfx, color = if (active) palette.accent else palette.muted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredLibrary, key = { it.name }) { item ->
                        val existing = flags.firstOrNull { it.name.equals(item.name, ignoreCase = true) }
                        GlassCard(palette) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusPillBadge(item.prefix, palette.accent)
                                    StatusPillBadge(item.category.uppercase(), palette.muted)
                                }
                                if (existing != null) {
                                    StatusPillBadge("ACTIVE: ${existing.value}", palette.ok)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(item.name, color = Color.White, fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text(item.description, color = palette.muted, fontSize = 11.sp)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                MetricTile("DEFAULT", item.defaultValue.ifEmpty { "\"\"" }, Color.White, palette, Modifier.weight(1f))
                                MetricTile("RECOMMENDED", item.recommendedValue, palette.ok, palette, Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val next = flags.toMutableList()
                                        val idx = next.indexOfFirst { it.name.equals(item.name, ignoreCase = true) }
                                        val newEntry = FastFlagEntry(item.name, item.recommendedValue, true)
                                        if (idx >= 0) next[idx] = newEntry else next.add(0, newEntry)
                                        onUpdateFlags(next)
                                        onMessage("Added ${item.name} = ${item.recommendedValue}")
                                    },
                                    modifier = Modifier.weight(1.2f),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                                ) { Text("+ Use Recommended", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }

                                OutlinedButton(
                                    onClick = {
                                        val next = flags.toMutableList()
                                        val idx = next.indexOfFirst { it.name.equals(item.name, ignoreCase = true) }
                                        val defEntry = FastFlagEntry(item.name, item.defaultValue, true)
                                        if (idx >= 0) next[idx] = defEntry else next.add(0, defEntry)
                                        onUpdateFlags(next)
                                        onMessage("Set default ${item.name} = ${item.defaultValue}")
                                    },
                                    modifier = Modifier.weight(0.8f),
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, palette.cardBorder)
                                ) { Text("Set Default", color = Color.White, fontSize = 11.sp) }
                            }
                        }
                    }
                }
            }

            2 -> {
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

            3 -> {
                val previewJson = remember(flags) { FastFlagEngine.toClientAppSettingsJson(flags, true) }
                val compactJson = remember(flags) { FastFlagEngine.toClientAppSettingsJson(flags, false) }
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassCard(palette, elevated = true) {
                        Text("FILE IMPORT & EXPORT", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        Spacer(Modifier.height(4.dp))
                        Text("Import .json or .txt (Key=Value) flag files, or export your active ClientAppSettings.json.", color = Color.White, fontSize = 12.sp)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onImportFileRequest(false) },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                            ) {
                                Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Merge File", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { onImportFileRequest(true) },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, palette.cardBorder)
                            ) { Text("Replace From File", color = Color.White, fontSize = 12.sp) }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onExportFileRequest(previewJson) },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, palette.cardBorder)
                            ) {
                                Icon(Icons.Rounded.Save, null, tint = palette.ok, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save .json", color = Color.White, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { onShareJsonRequest(previewJson) },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, palette.cardBorder)
                            ) {
                                Icon(Icons.Rounded.Share, null, tint = palette.accent, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }

                    GlassCard(palette) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("PASTE JSON / KEY=VALUE", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(if (replaceOnImport) "Replace" else "Merge", color = palette.accent, fontSize = 11.sp)
                                Switch(checked = replaceOnImport, onCheckedChange = { replaceOnImport = it })
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = jsonImportInput,
                            onValueChange = { jsonImportInput = it },
                            placeholder = { Text("Paste ClientAppSettings.json or FFlagX=true lines...", fontSize = 12.sp) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(110.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    runCatching { FastFlagEngine.parseFlexibleFlagsInput(jsonImportInput) }
                                        .onSuccess { parsed ->
                                            if (parsed.isEmpty()) {
                                                onMessage("No valid flags detected in input")
                                                return@onSuccess
                                            }
                                            val next = if (replaceOnImport) {
                                                parsed
                                            } else {
                                                val map = LinkedHashMap<String, FastFlagEntry>()
                                                flags.forEach { map[it.name] = it }
                                                parsed.forEach { map[it.name] = it }
                                                map.values.toList()
                                            }
                                            onUpdateFlags(next)
                                            jsonImportInput = ""
                                            subMode = 0
                                            onMessage("Imported ${parsed.size} flags (${if (replaceOnImport) "replaced" else "merged"})")
                                        }
                                        .onFailure { onMessage("Parse failed: ${it.message}") }
                                },
                                modifier = Modifier.weight(1f),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                            ) { Text(if (replaceOnImport) "Replace Active Flags" else "Merge Into Active Flags") }
                        }
                    }

                    GlassCard(palette) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("ACTIVE CLIENTAPPSETTINGS.JSON", color = palette.muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(compactJson))
                                        onMessage("Copied minified JSON")
                                    },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, palette.cardBorder),
                                    modifier = Modifier.height(30.dp)
                                ) { Text("Minify", color = palette.muted, fontSize = 10.sp) }
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(previewJson))
                                        onMessage("Copied ClientAppSettings.json")
                                    },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, palette.cardBorder),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy", color = Color.White, fontSize = 10.sp)
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(previewJson, color = Color(0xFFD4D8E4), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }

    editingEntry?.let { entry ->
        EditFlagDialog(
            palette = palette,
            entry = entry,
            onDismiss = { editingEntry = null },
            onDuplicate = { newEntry ->
                val next = flags.toMutableList()
                next.add(0, newEntry)
                onUpdateFlags(next)
                editingEntry = null
                onMessage("Duplicated as ${newEntry.name}")
            },
            onSave = { oldName, updated ->
                val next = flags.map {
                    if (it.name == oldName) updated else it
                }.distinctBy { it.name.lowercase() }
                onUpdateFlags(next)
                editingEntry = null
                onMessage("Updated ${updated.name} = ${updated.value}")
            }
        )
    }
}

@Composable
private fun EditFlagDialog(
    palette: SynapsPalette,
    entry: FastFlagEntry,
    onDismiss: () -> Unit,
    onDuplicate: (FastFlagEntry) -> Unit,
    onSave: (oldName: String, updated: FastFlagEntry) -> Unit,
) {
    var editName by remember(entry) { mutableStateOf(entry.name) }
    var editValue by remember(entry) { mutableStateOf(entry.value) }
    var editEnabled by remember(entry) { mutableStateOf(entry.enabled) }
    val libItem = remember(entry.name, editName) {
        FFlagLibraryCatalog.findByName(editName) ?: FFlagLibraryCatalog.findByName(entry.name)
    }
    val prefixes = listOf("FFlag", "DFFlag", "SFFlag", "FInt", "DFInt", "FString", "DFString", "FLog", "DFLog")
    val quickVals = listOf("true", "false", "0", "1", "60", "120", "240", "9999")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        title = { Text("Edit FastFlag", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("PREFIX", color = palette.muted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    val curPfx = FastFlagEngine.detectPrefix(editName)
                    prefixes.forEach { pfx ->
                        val active = curPfx == pfx
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) palette.accent else palette.surface)
                                .border(1.dp, palette.cardBorder, CircleShape)
                                .clickable { editName = FastFlagEngine.applyPrefix(editName, pfx) }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(pfx, color = if (active) Color(0xFF07080B) else Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it },
                    label = { Text("Flag Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = editValue,
                    onValueChange = { editValue = it },
                    label = { Text("Value") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    quickVals.forEach { qv ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x3D000000))
                                .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(8.dp))
                                .clickable { editValue = qv }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) { Text(qv, color = palette.ok, fontSize = 10.sp, fontFamily = FontFamily.Monospace) }
                    }
                }
                if (libItem != null) {
                    Text(libItem.description, color = palette.muted, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { editValue = libItem.defaultValue },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier.weight(1f)
                        ) { Text("Default (${libItem.defaultValue})", color = Color.White, fontSize = 10.sp) }
                        OutlinedButton(
                            onClick = { editValue = libItem.recommendedValue },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, palette.ok),
                            modifier = Modifier.weight(1f)
                        ) { Text("Rec (${libItem.recommendedValue})", color = palette.ok, fontSize = 10.sp) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Flag Enabled", color = Color.White, fontSize = 13.sp)
                    Switch(checked = editEnabled, onCheckedChange = { editEnabled = it })
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = {
                    val base = editName.trim().ifEmpty { entry.name }
                    onDuplicate(FastFlagEntry("${base}_Copy", editValue.trim(), editEnabled))
                }) { Text("Duplicate", color = palette.muted) }
                Button(
                    onClick = {
                        val n = editName.trim()
                        if (n.isNotEmpty()) {
                            onSave(entry.name, FastFlagEntry(n, editValue.trim(), editEnabled))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF07080B))
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = palette.muted) }
        }
    )
}
