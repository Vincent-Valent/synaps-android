package app.synaps.studio.data

data class FlagPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val flags: List<FastFlagEntry>,
)

object PresetsCatalog {
    val presets: List<FlagPreset> = listOf(
        FlagPreset(
            id = "fps_unlock",
            title = "120+ FPS Unlocker & VSync Off",
            subtitle = "Raises target FPS cap & disables Android VSync framing limit",
            category = "Performance",
            flags = listOf(
                FastFlagEntry("DFIntTaskSchedulerTargetFps", "9999"),
                FastFlagEntry("FFlagEnableAndroidVsync", "false"),
                FastFlagEntry("FFlagTaskSchedulerLimitTargetFpsTo2402", "false"),
            )
        ),
        FlagPreset(
            id = "fps_counter",
            title = "On-Screen FPS & Frametime Counter",
            subtitle = "Displays Roblox internal debug FPS overlay in-game",
            category = "HUD",
            flags = listOf(
                FastFlagEntry("FFlagDebugDisplayFPS", "true"),
            )
        ),
        FlagPreset(
            id = "low_gfx_gray_sky",
            title = "Competitive Low Graphics + Gray Sky",
            subtitle = "Smooth flat sky, zero grass, paused shadows, lowest textures",
            category = "Graphics",
            flags = listOf(
                FastFlagEntry("FFlagDebugSkyGray", "true"),
                FastFlagEntry("DFFlagDebugPauseVoxelizer", "true"),
                FastFlagEntry("FIntFRMMinGrassDistance", "0"),
                FastFlagEntry("FIntFRMMaxGrassDistance", "0"),
                FastFlagEntry("DFFlagTextureQualityOverrideEnabled", "true"),
                FastFlagEntry("DFIntTextureQualityOverride", "0"),
            )
        ),
        FlagPreset(
            id = "net_smooth",
            title = "Network Smoothness & Low Buffer Latency",
            subtitle = "Optimizes RakNet resend cadence & MTU packet sizing",
            category = "Network",
            flags = listOf(
                FastFlagEntry("DFIntConnectionMTUSize", "1392"),
                FastFlagEntry("DFIntRakNetResendBufferArrayLength", "128"),
                FastFlagEntry("FFlagDebugDisableTelemetryV2Counter", "true"),
                FastFlagEntry("FFlagDebugDisableTelemetryEphemeralCounter", "true"),
            )
        ),
        FlagPreset(
            id = "tsb_rivals",
            title = "TSB / Rivals / Blade Ball PvP Pack",
            subtitle = "Crisp frame pacing + minimal visual clutter + zero foliage",
            category = "Games",
            flags = listOf(
                FastFlagEntry("DFIntTaskSchedulerTargetFps", "240"),
                FastFlagEntry("FFlagEnableAndroidVsync", "false"),
                FastFlagEntry("FFlagDebugSkyGray", "true"),
                FastFlagEntry("FIntFRMMinGrassDistance", "0"),
                FastFlagEntry("FIntFRMMaxGrassDistance", "0"),
                FastFlagEntry("FIntRenderShadowIntensity", "0"),
            )
        ),
        FlagPreset(
            id = "blox_fruits",
            title = "Blox Fruits Grinding FPS Pack",
            subtitle = "Reduces particle overdraw & shader cost for long AFK sessions",
            category = "Games",
            flags = listOf(
                FastFlagEntry("DFFlagTextureQualityOverrideEnabled", "true"),
                FastFlagEntry("DFIntTextureQualityOverride", "1"),
                FastFlagEntry("FFlagDisablePostFx", "true"),
                FastFlagEntry("FIntRenderShadowIntensity", "0"),
                FastFlagEntry("DFIntTaskSchedulerTargetFps", "120"),
            )
        ),
        FlagPreset(
            id = "vulkan_android",
            title = "Vulkan GPU Pipeline (High Frame Pacing)",
            subtitle = "Prefers Android Vulkan graphics driver with manual alt controls",
            category = "Graphics",
            flags = listOf(
                FastFlagEntry("FFlagDebugGraphicsPreferVulkan", "true"),
                FastFlagEntry("FFlagDebugGraphicsPreferOpenGLES3", "false"),
                FastFlagEntry("FFlagDisablePostFx", "true"),
                FastFlagEntry("DFIntTaskSchedulerTargetFps", "240"),
            )
        ),
        FlagPreset(
            id = "balanced_144",
            title = "Balanced 144Hz Daily Driver",
            subtitle = "Smooth 144 FPS + clean textures + reduced grass sway without gray sky",
            category = "Performance",
            flags = listOf(
                FastFlagEntry("DFIntTaskSchedulerTargetFps", "144"),
                FastFlagEntry("FFlagEnableAndroidVsync", "false"),
                FastFlagEntry("DFFlagTextureQualityOverrideEnabled", "true"),
                FastFlagEntry("DFIntTextureQualityOverride", "2"),
                FastFlagEntry("FIntGrassMovementReducedMotionFactor", "1"),
            )
        ),
        FlagPreset(
            id = "zero_lod_potato",
            title = "Ultra-Light Potato / Zero LOD",
            subtitle = "Forces lowest CSG mesh LOD & lighting voxelization for low-RAM devices",
            category = "Performance",
            flags = listOf(
                FastFlagEntry("DFIntDebugFRMQualityLevelOverride", "1"),
                FastFlagEntry("DFIntCSGLevelOfDetailSwitchingDistance", "0"),
                FastFlagEntry("DFIntCSGLevelOfDetailSwitchingDistanceL12", "0"),
                FastFlagEntry("DFIntCSGLevelOfDetailSwitchingDistanceL23", "0"),
                FastFlagEntry("DFIntCSGLevelOfDetailSwitchingDistanceL34", "0"),
                FastFlagEntry("FFlagDebugSkyGray", "true"),
                FastFlagEntry("DFFlagDebugPauseVoxelizer", "true"),
                FastFlagEntry("FIntRenderShadowIntensity", "0"),
            )
        ),
    )
}

data class FFlagLibraryItem(
    val name: String,
    val prefix: String,
    val defaultValue: String,
    val recommendedValue: String,
    val category: String,
    val description: String,
)

object FFlagLibraryCatalog {
    val items: List<FFlagLibraryItem> = listOf(
        FFlagLibraryItem("DFIntTaskSchedulerTargetFps", "DFInt", "60", "240", "Performance", "Target FPS ceiling (set 240 or 9999 to uncap)"),
        FFlagLibraryItem("FFlagTaskSchedulerLimitTargetFpsTo2402", "FFlag", "true", "false", "Performance", "Lifts the internal 240 FPS hard scheduler limit"),
        FFlagLibraryItem("FFlagEnableAndroidVsync", "FFlag", "true", "false", "Performance", "Disable Android display VSync frame throttling"),
        FFlagLibraryItem("DFIntDebugFRMQualityLevelOverride", "DFInt", "0", "1", "Performance", "Override automatic graphics level (1 = fastest)"),
        FFlagLibraryItem("FFlagDisablePostFx", "FFlag", "false", "true", "Graphics", "Disables Bloom, SunRays, DepthOfField, and Blur"),
        FFlagLibraryItem("FFlagDebugSkyGray", "FFlag", "false", "true", "Graphics", "Replaces skybox rendering with solid lightweight gray"),
        FFlagLibraryItem("DFFlagDebugPauseVoxelizer", "DFFlag", "false", "true", "Graphics", "Freezes dynamic voxel lighting updates"),
        FFlagLibraryItem("FIntRenderShadowIntensity", "FInt", "1", "0", "Graphics", "Controls shadow opacity (0 removes shadows completely)"),
        FFlagLibraryItem("DFFlagTextureQualityOverrideEnabled", "DFFlag", "false", "true", "Graphics", "Enables manual texture mip-level override"),
        FFlagLibraryItem("DFIntTextureQualityOverride", "DFInt", "3", "0", "Graphics", "Texture resolution tier (0 = potato, 3 = full)"),
        FFlagLibraryItem("FIntDebugForceMSAASamples", "FInt", "0", "0", "Graphics", "Force MSAA sample count (0 = off, 4 = sharp edges)"),
        FFlagLibraryItem("FFlagDebugGraphicsPreferVulkan", "FFlag", "false", "true", "Graphics", "Prefer Vulkan renderer on supported GPUs"),
        FFlagLibraryItem("FFlagDebugGraphicsPreferOpenGLES3", "FFlag", "true", "false", "Graphics", "Prefer OpenGL ES 3 backend when Vulkan causes glitches"),
        FFlagLibraryItem("FIntFRMMinGrassDistance", "FInt", "100", "0", "LOD", "Minimum terrain grass render distance"),
        FFlagLibraryItem("FIntFRMMaxGrassDistance", "FInt", "290", "0", "LOD", "Maximum terrain grass render distance (0 hides grass)"),
        FFlagLibraryItem("FIntGrassMovementReducedMotionFactor", "FInt", "0", "0", "LOD", "Reduces foliage sway animation overhead"),
        FFlagLibraryItem("DFIntCSGLevelOfDetailSwitchingDistance", "DFInt", "250", "0", "LOD", "Mesh CSG L0->L1 switching distance"),
        FFlagLibraryItem("DFIntCSGLevelOfDetailSwitchingDistanceL12", "DFInt", "500", "0", "LOD", "Mesh CSG L1->L2 switching distance"),
        FFlagLibraryItem("DFIntCSGLevelOfDetailSwitchingDistanceL23", "DFInt", "750", "0", "LOD", "Mesh CSG L2->L3 switching distance"),
        FFlagLibraryItem("DFIntCSGLevelOfDetailSwitchingDistanceL34", "DFInt", "1000", "0", "LOD", "Mesh CSG L3->L4 switching distance"),
        FFlagLibraryItem("DFIntConnectionMTUSize", "DFInt", "1400", "1392", "Network", "Packet MTU size tuning for cellular/Wi-Fi stability"),
        FFlagLibraryItem("DFIntRakNetResendBufferArrayLength", "DFInt", "512", "128", "Network", "RakNet packet resend queue capacity"),
        FFlagLibraryItem("DFIntS2PhysicsSenderRate", "DFInt", "15", "60", "Network", "Client physics replication tick rate"),
        FFlagLibraryItem("DFIntDataSenderRate", "DFInt", "30", "60", "Network", "Upstream client packet send rate"),
        FFlagLibraryItem("FFlagDebugDisplayFPS", "FFlag", "false", "true", "HUD", "Shows Roblox native FPS & frametime overlay"),
        FFlagLibraryItem("FFlagDebugDisplayUnthemedInstances", "FFlag", "false", "false", "HUD", "Highlights unthemed CoreGui elements"),
        FFlagLibraryItem("DFFlagDisableDPIScale", "DFFlag", "false", "true", "UI", "Prevents OS DPI scaling blur on high-PPI screens"),
        FFlagLibraryItem("FIntFontSizePadding", "FInt", "1", "0", "UI", "Reduces extra vertical glyph padding in UI labels"),
        FFlagLibraryItem("FStringPartTexturePackTable2022", "FString", "", "{\"default\":{\"ids\":[]}}", "Graphics", "Part texture override mapping table"),
        FFlagLibraryItem("FFlagDebugDisableTelemetryV2Counter", "FFlag", "false", "true", "Privacy", "Stops v2 counter telemetry beacons"),
        FFlagLibraryItem("FFlagDebugDisableTelemetryEphemeralCounter", "FFlag", "false", "true", "Privacy", "Stops ephemeral counter metrics upload"),
        FFlagLibraryItem("FFlagDebugDisableTelemetryEphemeralStat", "FFlag", "false", "true", "Privacy", "Stops ephemeral stat reporting"),
        FFlagLibraryItem("FFlagDebugDisableTelemetryEventIngest", "FFlag", "false", "true", "Privacy", "Disables telemetry event ingestion pipeline"),
        FFlagLibraryItem("FFlagDebugDisableTelemetryPoint", "FFlag", "false", "true", "Privacy", "Disables analytics point submissions"),
    )

    fun findByName(name: String): FFlagLibraryItem? =
        items.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
}
