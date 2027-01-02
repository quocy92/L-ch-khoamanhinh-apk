package com.licham.viet

import android.content.Context
import org.json.JSONObject
import java.io.File

data class StarDetail(
    val element: String,
    val meaning: String,
    val career: String,
    val finance: String,
    val health: String
)

object UtilityDataLoader {
    private const val ASSET_PRAYERS = "utilities/vankhan_full.json"
    private const val ASSET_STARS = "utilities/tuvi_stars.json"
    private const val OVERRIDE_DIR = "utilities_override"

    @Volatile
    private var cachedPrayers: List<Prayer>? = null

    @Volatile
    private var cachedStars: Map<String, StarDetail>? = null

    private fun readJson(context: Context, fileName: String, assetPath: String): JSONObject? {
        val overrideFile = File(context.filesDir, "$OVERRIDE_DIR/$fileName")
        val raw = when {
            overrideFile.exists() -> runCatching { overrideFile.readText() }.getOrNull()
            else -> runCatching {
                context.assets.open(assetPath).bufferedReader().use { it.readText() }
            }.getOrNull()
        } ?: return null
        return runCatching { JSONObject(raw) }.getOrNull()
    }

    fun prayers(context: Context): List<Prayer> {
        cachedPrayers?.let { return it }
        val obj = readJson(context, "vankhan_full.json", ASSET_PRAYERS) ?: return PRAYERS
        val arr = obj.optJSONArray("prayers") ?: return PRAYERS
        val parsed = buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val title = item.optString("title").trim()
                val offerings = item.optString("offerings").trim()
                val body = item.optString("body").trim()
                if (title.isNotEmpty() && body.isNotEmpty()) {
                    add(Prayer(title, offerings, body))
                }
            }
        }
        val result = if (parsed.isNotEmpty()) parsed else PRAYERS
        cachedPrayers = result
        return result
    }

    fun starDetails(context: Context): Map<String, StarDetail> {
        cachedStars?.let { return it }
        val obj = readJson(context, "tuvi_stars.json", ASSET_STARS) ?: return emptyMap()
        val starsObj = obj.optJSONObject("stars") ?: return emptyMap()
        val parsed = buildMap {
            val keys = starsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = starsObj.optJSONObject(key) ?: continue
                val meaning = item.optString("meaning").trim()
                if (meaning.isEmpty()) continue
                put(
                    key,
                    StarDetail(
                        element = item.optString("element").trim(),
                        meaning = meaning,
                        career = item.optString("career").trim(),
                        finance = item.optString("finance").trim(),
                        health = item.optString("health").trim()
                    )
                )
            }
        }
        cachedStars = parsed
        return parsed
    }

    /** Ghi đè gói JSON tải về (từ GitHub/CDN hoặc SAF import) sau khi đã kiểm tra hợp lệ. */
    fun installOverrideJson(context: Context, fileName: String, rawJson: String): Boolean {
        val safeName = when (fileName) {
            "vankhan_full.json", "tuvi_stars.json" -> fileName
            else -> return false
        }
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return false
        if (safeName == "vankhan_full.json" && root.optJSONArray("prayers") == null) return false
        if (safeName == "tuvi_stars.json" && root.optJSONObject("stars") == null) return false

        val dir = File(context.filesDir, OVERRIDE_DIR).apply { mkdirs() }
        File(dir, safeName).writeText(rawJson)
        cachedPrayers = null
        cachedStars = null
        return true
    }
}
