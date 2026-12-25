package app.synaps.studio.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import rikka.shizuku.Shizuku

data class ShizukuStatus(
    val shizukuInstalled: Boolean = false,
    val binderAlive: Boolean = false,
    val permissionGranted: Boolean = false,
    val robloxInstalled: Boolean = false,
    val robloxVersion: String = "Not Installed",
)

data class ShellExecResult(
    val ok: Boolean,
    val output: String,
)

object ShizukuInjector {
    const val ROBLOX_PACKAGE = "com.roblox.client"
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    const val TMP_FLAGS_PATH = "/data/local/tmp/ClientAppSettings.json"
    const val EXT_SETTINGS_DIR = "/sdcard/Android/data/com.roblox.client/files/ClientSettings"
    const val EXT_FLAGS_PATH = "$EXT_SETTINGS_DIR/ClientAppSettings.json"
    const val FPS_PROP = "debug.graphics.game_default_frame_rate.disabled"

    fun queryStatus(context: Context): ShizukuStatus {
        val pm = context.packageManager
        val shizukuInstalled = isPackageInstalled(pm, SHIZUKU_PACKAGE)
        val binderAlive = try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }
        val granted = binderAlive && try {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
        val robloxVer = getPackageVersion(pm, ROBLOX_PACKAGE)
        return ShizukuStatus(
            shizukuInstalled = shizukuInstalled,
            binderAlive = binderAlive,
            permissionGranted = granted,
            robloxInstalled = robloxVer != null,
            robloxVersion = robloxVer ?: "Not Installed"
        )
    }

    fun requestPermission(code: Int = 100): Boolean {
        return try {
            if (Shizuku.pingBinder()) {
                Shizuku.requestPermission(code)
                true
            } else {
                false
            }
        } catch (_: Throwable) {
            false
        }
    }

    fun runShizukuShell(command: String): ShellExecResult {
        return try {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            method.isAccessible = true
            val proc = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
            val stdout = proc.inputStream.bufferedReader().readText()
            val stderr = proc.errorStream.bufferedReader().readText()
            val exitCode = proc.waitFor()
            val combined = (stdout + "\n" + stderr).trim()
            ShellExecResult(exitCode == 0, if (combined.isEmpty()) "Exit $exitCode" else combined)
        } catch (t: Throwable) {
            ShellExecResult(false, "Shizuku shell failed: ${t.message ?: t.javaClass.simpleName}")
        }
    }

    fun applyFastFlags(
        context: Context,
        entries: List<FastFlagEntry>,
        unlockFpsProp: Boolean,
        restartRoblox: Boolean,
    ): ShellExecResult {
        val json = FastFlagEngine.toClientAppSettingsJson(entries, pretty = true)
        val isEmpty = entries.none { it.enabled && it.name.isNotBlank() }

        val sb = StringBuilder()
        if (isEmpty) {
            sb.append("rm -f $TMP_FLAGS_PATH $EXT_FLAGS_PATH 2>/dev/null || true\n")
        } else {
            sb.append("cat > ${TMP_FLAGS_PATH}.new <<'SYNAPS_EOF'\n")
            sb.append(json).append("\n")
            sb.append("SYNAPS_EOF\n")
            sb.append("mv -f ${TMP_FLAGS_PATH}.new $TMP_FLAGS_PATH && chmod 0644 $TMP_FLAGS_PATH\n")
            // Also write to Android/data/.../ClientSettings when accessible by shell UID
            sb.append("mkdir -p $EXT_SETTINGS_DIR 2>/dev/null && cp -f $TMP_FLAGS_PATH $EXT_FLAGS_PATH 2>/dev/null && chmod 0644 $EXT_FLAGS_PATH 2>/dev/null || true\n")
        }
        sb.append("setprop $FPS_PROP ${if (unlockFpsProp) "true" else "false"} 2>/dev/null || true\n")
        if (restartRoblox) {
            sb.append("am force-stop $ROBLOX_PACKAGE 2>/dev/null || true\n")
        }
        sb.append("echo '=== /data/local/tmp ==='; ls -la $TMP_FLAGS_PATH 2>&1\n")
        sb.append("echo '=== ClientSettings ==='; ls -la $EXT_FLAGS_PATH 2>&1\n")

        val res = runShizukuShell(sb.toString())
        if (restartRoblox && res.ok) {
            launchRoblox(context)
        }
        return res
    }

    fun removeAllFlags(restartRoblox: Boolean): ShellExecResult {
        val sb = StringBuilder()
        sb.append("rm -f $TMP_FLAGS_PATH $EXT_FLAGS_PATH 2>/dev/null || true\n")
        sb.append("setprop $FPS_PROP false 2>/dev/null || true\n")
        if (restartRoblox) {
            sb.append("am force-stop $ROBLOX_PACKAGE 2>/dev/null || true\n")
        }
        sb.append("echo 'Cleaned all Android ClientAppSettings.json files.'")
        return runShizukuShell(sb.toString())
    }

    fun inspectActiveFlags(): ShellExecResult {
        return runShizukuShell(
            "echo '== $TMP_FLAGS_PATH =='\n" +
                "if [ -f $TMP_FLAGS_PATH ]; then cat $TMP_FLAGS_PATH; else echo '(not set)'; fi\n" +
                "echo ''\n" +
                "echo '== $EXT_FLAGS_PATH =='\n" +
                "if [ -f $EXT_FLAGS_PATH ]; then cat $EXT_FLAGS_PATH; else echo '(not set or scoped-restricted)'; fi\n" +
                "echo ''\n" +
                "echo \"fps_prop=\$(getprop $FPS_PROP 2>/dev/null)\""
        )
    }

    fun killRoblox(): ShellExecResult = runShizukuShell("am force-stop $ROBLOX_PACKAGE && echo 'Force-stopped Roblox.'")

    fun launchRoblox(context: Context): Boolean {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(ROBLOX_PACKAGE)
                ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun isPackageInstalled(pm: PackageManager, pkg: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, 0)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun getPackageVersion(pm: PackageManager, pkg: String): String? {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, 0)
            }
            info.versionName ?: "Installed"
        } catch (_: Throwable) {
            null
        }
    }
}
