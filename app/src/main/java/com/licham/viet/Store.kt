package com.licham.viet

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class Store(context: Context) {
    private val p = context.getSharedPreferences("lich", Context.MODE_PRIVATE)
    val photo = File(context.filesDir, "lock_photo")

    private fun int(key: String, def: Int) = p.getInt(key, def)
    private fun put(key: String, v: Int) = p.edit().putInt(key, v).apply()

    var theme: Int get() = int("theme", 0); set(v) = put("theme", v)
    // Bản cũ: 0 cổ điển, 1 lịch bloc (đã bỏ), 2 âm lịch lớn
    var template: Int
        get() = int("template2", if (int("template", 0) == 2) 1 else 0)
        set(v) = put("template2", v)
    /** Kiểu hiển thị màn khoá: 0 tờ lịch, 1 tối giản, 2 thời tiết, 3 sự kiện. */
    var style: Int
        get() = int("style", if (p.getBoolean("minimal", false)) 1 else 0)
        set(v) = put("style", v)
    /** Nền tờ lịch: 0 đặc, 1 trong suốt, 2 kính lỏng. */
    var paper: Int
        get() = int("paper", if (p.getBoolean("clear", false)) 1 else 0)
        set(v) = put("paper", v)
    var widgetStyle: Int get() = int("widget_style", 0); set(v) = put("widget_style", v)
    var appliedAt: Long get() = p.getLong("applied_at", 0); set(v) = p.edit().putLong("applied_at", v).apply()
    /** 0 = con giáp, 1 = màu theo mẫu, 2 = màu đơn, 3 = ảnh của bạn */
    var background: Int get() = int("bg", 0); set(v) = put("bg", v)
    var zodiac: Int get() = int("zodiac", -1); set(v) = put("zodiac", v)
    var color: Int get() = int("color", 0xFF263238.toInt()); set(v) = put("color", v)
    var center: Boolean get() = p.getBoolean("center", false); set(v) = p.edit().putBoolean("center", v).apply()
    var auto: Boolean get() = p.getBoolean("auto", true); set(v) = p.edit().putBoolean("auto", v).apply()
    var appliedDay: Long get() = p.getLong("applied", -1); set(v) = p.edit().putLong("applied", v).apply()

    var events: List<Event>
        get() {
            val raw2 = p.getString("events2", null)
            val parsed2 = if (!raw2.isNullOrBlank()) {
                runCatching {
                    val a = JSONArray(raw2)
                    (0 until a.length()).mapNotNull { i ->
                        runCatching {
                            val o = a.getJSONObject(i)
                            val r = o.optJSONArray("remind") ?: JSONArray()
                            Event(
                                name = o.getString("name"),
                                day = o.getInt("day"),
                                month = o.getInt("month"),
                                lunar = o.optBoolean("lunar", false),
                                year = o.optInt("year", 2026),
                                type = o.optInt("type", 4),
                                repeat = o.optBoolean("repeat", true),
                                remind = (0 until r.length()).mapNotNull { k -> r.optInt(k, -1).takeIf { it >= 0 } }.toSet(),
                                hour = o.optInt("hour", 8),
                                minute = o.optInt("minute", 0),
                                note = o.optString("note", ""),
                                id = o.optLong("id", 0L),
                                every = o.optInt("every", 4)
                            )
                        }.getOrNull()
                    }
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            if (parsed2.isNotEmpty()) return parsed2
            return oldEvents()
        }
        set(v) {
            val a = JSONArray()
            v.forEach {
                a.put(JSONObject().put("name", it.name).put("day", it.day).put("month", it.month)
                    .put("lunar", it.lunar).put("year", it.year).put("type", it.type).put("repeat", it.repeat)
                    .put("remind", JSONArray(it.remind.toList())).put("hour", it.hour).put("minute", it.minute)
                    .put("note", it.note).put("id", it.id).put("every", it.every))
            }
            p.edit().putString("events2", a.toString()).apply()
        }

    /** Sự kiện lưu từ bản cũ. */
    private fun oldEvents() = p.getString("events", "").orEmpty().lines().mapNotNull { line ->
        val a = line.split("\t")
        if (a.size == 4) Event(a[0], a[1].toInt(), a[2].toInt(), a[3].toBoolean()) else null
    }
}
