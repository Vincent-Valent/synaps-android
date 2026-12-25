package app.synaps.studio.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class SynapsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("synaps_android_v1", Context.MODE_PRIVATE)

    fun loadFlags(): List<FastFlagEntry> {
        val raw = prefs.getString("flags_json", null)
        if (raw.isNullOrBlank()) {
            return listOf(
                FastFlagEntry("DFIntTaskSchedulerTargetFps", "9999", true),
                FastFlagEntry("FFlagEnableAndroidVsync", "false", true),
                FastFlagEntry("FFlagDebugDisableTelemetryV2Counter", "true", true),
            )
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val name = o.optString("name")
                if (name.isBlank()) null
                else FastFlagEntry(name, o.optString("value"), o.optBoolean("enabled", true))
            }
        }.getOrDefault(emptyList())
    }

    fun saveFlags(flags: List<FastFlagEntry>) {
        val arr = JSONArray()
        for (f in flags) {
            arr.put(
                JSONObject()
                    .put("name", f.name)
                    .put("value", f.value)
                    .put("enabled", f.enabled)
            )
        }
        prefs.edit().putString("flags_json", arr.toString()).apply()
    }

    fun loadToggles(): List<ToggleFflagRule> {
        val raw = prefs.getString("toggles_json", null)
        if (raw.isNullOrBlank()) {
            return listOf(
                ToggleFflagRule("1", "Gray Sky", "FFlagDebugSkyGray", "false", "true", false),
                ToggleFflagRule("2", "FPS Counter", "FFlagDebugDisplayFPS", "false", "true", false),
                ToggleFflagRule("3", "Pause Shadows", "DFFlagDebugPauseVoxelizer", "false", "true", false),
            )
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                ToggleFflagRule(
                    id = o.optString("id", i.toString()),
                    label = o.optString("label", "Toggle"),
                    flagName = o.optString("flagName", ""),
                    valueA = o.optString("valueA", "false"),
                    valueB = o.optString("valueB", "true"),
                    activeB = o.optBoolean("activeB", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveToggles(list: List<ToggleFflagRule>) {
        val arr = JSONArray()
        for (t in list) {
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("label", t.label)
                    .put("flagName", t.flagName)
                    .put("valueA", t.valueA)
                    .put("valueB", t.valueB)
                    .put("activeB", t.activeB)
            )
        }
        prefs.edit().putString("toggles_json", arr.toString()).apply()
    }

    fun loadMacros(): List<MacroPoint> {
        val raw = prefs.getString("macros_json", null)
        if (raw.isNullOrBlank()) {
            return listOf(
                MacroPoint("m1", "Quick Auto-Tap Center", 0.50f, 0.50f, 110L, false),
                MacroPoint("m2", "PvP Action Tap (Bottom-Right)", 0.84f, 0.72f, 95L, false),
            )
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                MacroPoint(
                    id = o.optString("id", "m$i"),
                    name = o.optString("name", "Macro"),
                    xFraction = o.optDouble("x", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                    yFraction = o.optDouble("y", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                    intervalMs = o.optLong("interval", 120L).coerceIn(40L, 5000L),
                    enabled = o.optBoolean("enabled", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveMacros(list: List<MacroPoint>) {
        val arr = JSONArray()
        for (m in list) {
            arr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("name", m.name)
                    .put("x", m.xFraction.toDouble())
                    .put("y", m.yFraction.toDouble())
                    .put("interval", m.intervalMs)
                    .put("enabled", m.enabled)
            )
        }
        prefs.edit().putString("macros_json", arr.toString()).apply()
    }

    var unlockFpsProp: Boolean
        get() = prefs.getBoolean("unlock_fps_prop", true)
        set(v) = prefs.edit().putBoolean("unlock_fps_prop", v).apply()

    var blockTelemetry: Boolean
        get() = prefs.getBoolean("block_telemetry", true)
        set(v) = prefs.edit().putBoolean("block_telemetry", v).apply()

    var themeIndex: Int
        get() = prefs.getInt("theme_idx", 0)
        set(v) = prefs.edit().putInt("theme_idx", v).apply()

    var lastPlaceId: String
        get() = prefs.getString("last_place_id", "2753915549") ?: "2753915549"
        set(v) = prefs.edit().putString("last_place_id", v).apply()

    fun getLicenseState(): LicenseState = LicenseState(
        proUnlocked = prefs.getBoolean("lic_pro", false),
        ownerUnlocked = prefs.getBoolean("lic_owner", false),
        formattedKey = prefs.getString("lic_key", "") ?: "",
        statusLabel = prefs.getString("lic_label", "Free Core") ?: "Free Core"
    )

    fun saveLicenseState(state: LicenseState) {
        prefs.edit()
            .putBoolean("lic_pro", state.proUnlocked)
            .putBoolean("lic_owner", state.ownerUnlocked)
            .putString("lic_key", state.formattedKey)
            .putString("lic_label", state.statusLabel)
            .apply()
    }

    fun getOrCreateDeviceId(): String {
        val existing = prefs.getString("device_id", null)
        if (!existing.isNullOrBlank()) return existing
        val created = java.util.UUID.randomUUID().toString().replace("-", "").take(16)
        prefs.edit().putString("device_id", created).apply()
        return created
    }
}
