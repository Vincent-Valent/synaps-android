package app.synaps.studio.data

import org.json.JSONObject

data class FastFlagEntry(
    val name: String,
    val value: String,
    val enabled: Boolean = true,
)

data class ToggleFflagRule(
    val id: String,
    val label: String,
    val flagName: String,
    val valueA: String,
    val valueB: String,
    val activeB: Boolean = false,
)

data class MacroPoint(
    val id: String,
    val name: String,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f,
    val intervalMs: Long = 120L,
    val enabled: Boolean = false,
)

object FastFlagEngine {
    val PREFIXES = listOf(
        "FFlag", "DFFlag", "SFFlag",
        "FInt", "DFInt", "SFInt",
        "FString", "DFString", "SFString",
        "FLog", "DFLog",
        "FVariable", "DFVariable"
    )

    private val BOOL_PREFIXES = setOf("FFlag", "DFFlag", "SFFlag")
    private val INT_PREFIXES = setOf("FInt", "DFInt", "SFInt", "FLog", "DFLog")

    private val BLOAT_TOKENS = listOf(
        "Telemetry", "Analytics", "PointsEvents", "CrashUpload",
        "Backtrace", "EphemeralCounter", "HttpPoints", "DiagnosticsReport",
        "LogServiceUpload", "ABTest"
    )

    fun detectPrefix(name: String): String? =
        PREFIXES.firstOrNull { name.startsWith(it) && name.length > it.length }

    fun normalizeTypedValue(name: String, rawValue: String): Any {
        val trimmed = rawValue.trim()
        val prefix = detectPrefix(name)
        if (prefix != null && prefix in BOOL_PREFIXES) {
            return when (trimmed.lowercase()) {
                "true", "1", "yes", "on" -> true
                "false", "0", "no", "off" -> false
                else -> trimmed
            }
        }
        if (prefix != null && prefix in INT_PREFIXES) {
            trimmed.toLongOrNull()?.let { return it }
        }
        return when (trimmed.lowercase()) {
            "true" -> true
            "false" -> false
            else -> trimmed.toLongOrNull() ?: trimmed
        }
    }

    fun toClientAppSettingsJson(entries: List<FastFlagEntry>, pretty: Boolean = true): String {
        val obj = JSONObject()
        val seen = LinkedHashMap<String, Any>()
        for (entry in entries) {
            if (!entry.enabled) continue
            val cleanName = entry.name.trim()
            if (cleanName.isEmpty()) continue
            seen[cleanName] = normalizeTypedValue(cleanName, entry.value)
        }
        for ((k, v) in seen) {
            obj.put(k, v)
        }
        return if (pretty) obj.toString(2) else obj.toString()
    }

    fun parseClientAppSettingsJson(rawJson: String): List<FastFlagEntry> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        val obj = JSONObject(trimmed)
        val out = mutableListOf<FastFlagEntry>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next().trim()
            if (k.isEmpty()) continue
            val v = obj.opt(k)?.toString() ?: ""
            out.add(FastFlagEntry(name = k, value = v, enabled = true))
        }
        return out
    }

    fun debloatAndDeduplicate(entries: List<FastFlagEntry>): Pair<List<FastFlagEntry>, Int> {
        val deduped = LinkedHashMap<String, FastFlagEntry>()
        var removedCount = 0
        for (entry in entries) {
            val key = entry.name.trim()
            if (key.isEmpty()) {
                removedCount++
                continue
            }
            if (BLOAT_TOKENS.any { key.contains(it, ignoreCase = true) }) {
                removedCount++
                continue
            }
            if (deduped.containsKey(key)) removedCount++
            deduped[key] = entry.copy(name = key, value = entry.value.trim())
        }
        return deduped.values.toList() to removedCount
    }
}
