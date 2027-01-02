package com.licham.viet

import android.content.Context
import org.json.JSONObject
import java.io.File

data class PrayerItem(
    val id: String,
    val category: String,
    val title: String,
    val offerings: String,
    val content: String
) {
    fun fill(name: String, address: String, today: String): String = content
        .replace("{ten}", name.trim().ifEmpty { "(họ và tên)" })
        .replace("{diachi}", address.trim().ifEmpty { "(địa chỉ)" })
        .replace("{ngay}", today)
}

data class JsonStarDetail(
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
    private var cachedPrayerItems: List<PrayerItem>? = null

    @Volatile
    private var cachedStars: Map<String, JsonStarDetail>? = null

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

    private fun fallbackPrayerItems(): List<PrayerItem> = PRAYERS.mapIndexed { idx, p ->
        val category = when {
            "gia tiên" in p.title.lowercase() || "giỗ" in p.title.lowercase() || "hóa vàng" in p.title.lowercase() || "thanh minh" in p.title.lowercase() -> "Gia tiên"
            "thần tài" in p.title.lowercase() || "khai trương" in p.title.lowercase() || "xe" in p.title.lowercase() -> "Tài lộc"
            "động thổ" in p.title.lowercase() || "nhập trạch" in p.title.lowercase() || "thần linh" in p.title.lowercase() -> "Nhà cửa"
            else -> "Lễ tiết"
        }
        PrayerItem(
            id = "prayer-$idx",
            category = category,
            title = p.title,
            offerings = p.offerings,
            content = p.body
        )
    }

    fun prayerItems(context: Context): List<PrayerItem> {
        cachedPrayerItems?.let { return it }
        val obj = readJson(context, "vankhan_full.json", ASSET_PRAYERS)
        val arr = obj?.optJSONArray("prayers")
        val parsed = if (arr != null) {
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val title = item.optString("title").trim()
                    val offerings = item.optString("offerings").trim()
                    val body = item.optString("body").trim()
                    if (title.isEmpty() || body.isEmpty()) continue
                    add(
                        PrayerItem(
                            id = item.optString("id").trim().ifEmpty { "json-$i" },
                            category = item.optString("category").trim().ifEmpty { "Lễ tiết" },
                            title = title,
                            offerings = offerings,
                            content = body
                        )
                    )
                }
            }
        } else {
            emptyList()
        }
        val result = if (parsed.isNotEmpty()) parsed else fallbackPrayerItems()
        cachedPrayerItems = result
        return result
    }

    fun prayers(context: Context): List<Prayer> =
        prayerItems(context).map { Prayer(it.title, it.offerings, it.content) }

    fun starDetails(context: Context): Map<String, JsonStarDetail> {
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
                    JsonStarDetail(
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
        cachedPrayerItems = null
        cachedStars = null
        return true
    }
}
