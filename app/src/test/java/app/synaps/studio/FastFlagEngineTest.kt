package app.synaps.studio

import app.synaps.studio.data.FastFlagEngine
import app.synaps.studio.data.FastFlagEntry
import app.synaps.studio.data.PresetsCatalog
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class FastFlagEngineTest {
    @Test
    fun typedSerializationRespects13Prefixes() {
        val entries = listOf(
            FastFlagEntry("FFlagEnableAndroidVsync", "false", true),
            FastFlagEntry("DFIntTaskSchedulerTargetFps", "9999", true),
            FastFlagEntry("FStringGraphicsMode", "Vulkan", true),
            FastFlagEntry("DFFlagDisabledRow", "true", false),
        )
        val obj = JSONObject(FastFlagEngine.toClientAppSettingsJson(entries, pretty = false))
        assertEquals(false, obj.getBoolean("FFlagEnableAndroidVsync"))
        assertEquals(9999L, obj.getLong("DFIntTaskSchedulerTargetFps"))
        assertEquals("Vulkan", obj.getString("FStringGraphicsMode"))
        assertFalse(obj.has("DFFlagDisabledRow"))
    }

    @Test
    fun parseAndDebloatRemovesTelemetryAndDuplicates() {
        val parsed = FastFlagEngine.parseClientAppSettingsJson(
            """{"FFlagDebugSkyGray":true,"FFlagTelemetryUpload":true,"DFIntTargetFps":120}"""
        )
        val next = parsed + FastFlagEntry("DFIntTargetFps", "240", true)
        val (cleaned, removed) = FastFlagEngine.debloatAndDeduplicate(next)
        assertTrue(removed >= 2)
        assertEquals(2, cleaned.size)
        assertEquals("240", cleaned.first { it.name == "DFIntTargetFps" }.value)
    }

    @Test
    fun presetsAllProduceValidJson() {
        assertTrue(PresetsCatalog.presets.size >= 5)
        for (p in PresetsCatalog.presets) {
            val json = FastFlagEngine.toClientAppSettingsJson(p.flags, pretty = false)
            val parsed = JSONObject(json)
            assertTrue(parsed.length() > 0)
        }
    }
}
