package app.synaps.studio.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class RobloxServerInfo(
    val jobId: String,
    val playing: Int,
    val maxPlayers: Int,
    val pingMs: Int,
    val fps: Double,
)

object ServerHopper {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun fetchServers(placeId: String, quietFirst: Boolean = true): List<RobloxServerInfo> {
        val cleanId = placeId.filter { it.isDigit() }
        require(cleanId.isNotEmpty()) { "Enter a valid numeric Place ID" }
        val sort = if (quietFirst) "Asc" else "Desc"
        val url = "https://games.roblox.com/v1/games/$cleanId/servers/Public?sortOrder=$sort&limit=50"
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("Roblox API HTTP ${resp.code}")
            val arr = JSONObject(raw).optJSONArray("data") ?: JSONArray()
            val out = mutableListOf<RobloxServerInfo>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id")
                val playing = o.optInt("playing", 0)
                val maxP = o.optInt("maxPlayers", 0)
                if (id.isNotEmpty() && playing < maxP) {
                    out.add(
                        RobloxServerInfo(
                            jobId = id,
                            playing = playing,
                            maxPlayers = maxP,
                            pingMs = o.optInt("ping", 0),
                            fps = o.optDouble("fps", 0.0),
                        )
                    )
                }
            }
            return out
        }
    }

    fun joinDeepLink(context: Context, placeId: String, jobId: String? = null): Boolean {
        val cleanId = placeId.filter { it.isDigit() }
        if (cleanId.isEmpty()) return false
        val uriStr = if (!jobId.isNullOrBlank()) {
            "roblox://experiences/start?placeId=$cleanId&gameInstanceId=${jobId.trim()}"
        } else {
            "roblox://experiences/start?placeId=$cleanId"
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriStr)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
