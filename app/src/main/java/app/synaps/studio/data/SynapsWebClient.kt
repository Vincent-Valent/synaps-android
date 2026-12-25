package app.synaps.studio.data

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class CommunityPackItem(
    val id: Int,
    val gameName: String,
    val title: String,
    val description: String,
    val flagsJson: String,
    val flagCount: Int,
    val authorLabel: String,
    val authorRole: String,
    val downloads: Int,
)

data class LicenseState(
    val proUnlocked: Boolean = false,
    val ownerUnlocked: Boolean = false,
    val formattedKey: String = "",
    val statusLabel: String = "Free Core",
)

object SynapsWebClient {
    const val BASE_URL = "https://synaps-web.vercel.app"
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun fetchCommunityPacks(query: String = ""): List<CommunityPackItem> {
        val url = if (query.isBlank()) "$BASE_URL/api/community/flags"
        else "$BASE_URL/api/community/flags?q=${java.net.URLEncoder.encode(query.trim(), "UTF-8")}"
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            val arr = JSONObject(raw).optJSONArray("packs") ?: JSONArray()
            val list = mutableListOf<CommunityPackItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(
                    CommunityPackItem(
                        id = o.optInt("id"),
                        gameName = o.optString("gameName", "General"),
                        title = o.optString("title", "Pack"),
                        description = o.optString("description", ""),
                        flagsJson = o.optString("flagsJson", "{}"),
                        flagCount = o.optInt("flagCount", 0),
                        authorLabel = o.optString("authorLabel", "Community"),
                        authorRole = o.optString("authorRole", "community"),
                        downloads = o.optInt("downloads", 0),
                    )
                )
            }
            return list
        }
    }

    fun searchRemoteOffsets(query: String = ""): List<Pair<String, String>> {
        val url = "$BASE_URL/api/offsets"
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("entries") ?: JSONArray()
            val qLower = query.trim().lowercase()
            val out = mutableListOf<Pair<String, String>>()
            for (i in 0 until arr.length()) {
                val tup = arr.optJSONArray(i) ?: continue
                val name = tup.optString(0)
                val offset = tup.optString(1)
                if (name.isNotEmpty() && (qLower.isEmpty() || name.lowercase().contains(qLower))) {
                    out.add(name to offset)
                    if (out.size >= 80) break
                }
            }
            return out
        }
    }

    fun activateLicense(key: String, deviceId: String): Result<LicenseState> {
        return try {
            val payload = JSONObject()
                .put("key", key.trim())
                .put("hwid", "android-$deviceId")
                .put("platform", "android")
                .toString()
            val req = Request.Builder()
                .url("$BASE_URL/api/license/activate")
                .post(payload.toRequestBody(JSON_MEDIA))
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val obj = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
                if (!resp.isSuccessful || !obj.optBoolean("valid", false)) {
                    val msg = obj.optString("error").ifEmpty { "Activation rejected (${resp.code})" }
                    return Result.failure(IllegalArgumentException(msg))
                }
                val role = obj.optString("keyRole", "standard").lowercase()
                val fmt = obj.optString("formattedKey", key.trim().uppercase())
                Result.success(
                    LicenseState(
                        proUnlocked = true,
                        ownerUnlocked = role == "owner" || role == "helper_fflag",
                        formattedKey = fmt,
                        statusLabel = if (role == "owner") "Owner Unlocked" else "Pro Active"
                    )
                )
            }
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    fun submitFeedback(
        category: String,
        title: String,
        details: String,
        contact: String,
    ): Result<Int> {
        return try {
            val payload = JSONObject()
                .put("category", category)
                .put("platform", "Android")
                .put("title", title)
                .put("details", details)
                .put("contact", contact)
                .toString()
            val req = Request.Builder()
                .url("$BASE_URL/api/feedback")
                .post(payload.toRequestBody(JSON_MEDIA))
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val obj = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
                if (!resp.isSuccessful || !obj.optBoolean("valid", false)) {
                    val msg = obj.optString("error").ifEmpty { "HTTP ${resp.code}" }
                    return Result.failure(IllegalArgumentException(msg))
                }
                Result.success(obj.optInt("id", 1))
            }
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }
}
