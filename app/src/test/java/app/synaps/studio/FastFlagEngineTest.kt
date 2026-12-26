package app.synaps.studio

import app.synaps.studio.data.FFlagLibraryCatalog
import app.synaps.studio.data.FastFlagEngine
import app.synaps.studio.data.FastFlagEntry
import app.synaps.studio.data.PresetsCatalog
import app.synaps.studio.data.UpdateManager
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
    fun prefixBuilderAndFlexibleImportWork() {
        assertEquals("DFFlagDebugSkyGray", FastFlagEngine.applyPrefix("FFlagDebugSkyGray", "DFFlag"))
        assertEquals("DFIntTaskSchedulerTargetFps", FastFlagEngine.applyPrefix("TaskSchedulerTargetFps", "DFInt"))
        assertEquals("false", FastFlagEngine.flipBooleanValue("true"))

        val parsedText = FastFlagEngine.parseFlexibleFlagsInput(
            """
            # comment line
            FFlagDebugSkyGray = true
            DFIntTaskSchedulerTargetFps: 240
            """.trimIndent()
        )
        assertEquals(2, parsedText.size)
        assertEquals("240", parsedText.first { it.name == "DFIntTaskSchedulerTargetFps" }.value)

        assertNotNull(FFlagLibraryCatalog.findByName("DFIntTaskSchedulerTargetFps"))
        assertTrue(FFlagLibraryCatalog.items.size >= 30)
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

    @Test
    fun semverUpdateComparisonWorks() {
        assertTrue(UpdateManager.isNewerVersion("1.5.7", "1.5.6"))
        assertTrue(UpdateManager.isNewerVersion("v2.0.0", "1.9.9"))
        assertFalse(UpdateManager.isNewerVersion("1.5.6", "1.5.6"))
        assertFalse(UpdateManager.isNewerVersion("1.5.5", "1.5.6"))
    }
}
