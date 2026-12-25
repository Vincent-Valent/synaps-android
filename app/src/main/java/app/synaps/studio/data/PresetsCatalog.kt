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
    )
}
