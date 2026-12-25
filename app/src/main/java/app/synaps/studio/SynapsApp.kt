package app.synaps.studio

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class SynapsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java) ?: return
            val vpn = NotificationChannel(
                CHANNEL_VPN,
                "SYNAPS Network Proxy",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Local DNS & Telemetry Filter for Roblox"
            }
            val hud = NotificationChannel(
                CHANNEL_HUD,
                "SYNAPS Floating HUD",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Quick FFlag Toggles & Macro Overlay"
            }
            mgr.createNotificationChannels(listOf(vpn, hud))
        }
    }

    companion object {
        const val CHANNEL_VPN = "synaps_vpn"
        const val CHANNEL_HUD = "synaps_hud"
    }
}
