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
    var minimal: Boolean get() = p.getBoolean("minimal", false); set(v) = p.edit().putBoolean("minimal", v).apply()
    /** 0 = con giáp, 1 = màu theo mẫu, 2 = màu đơn, 3 = ảnh của bạn */
    var background: Int get() = int("bg", 0); set(v) = put("bg", v)
    var zodiac: Int get() = int("zodiac", -1); set(v) = put("zodiac", v)
    var color: Int get() = int("color", 0xFF263238.toInt()); set(v) = put("color", v)
    var center: Boolean get() = p.getBoolean("center", false); set(v) = p.edit().putBoolean("center", v).apply()
    var clear: Boolean get() = p.getBoolean("clear", false); set(v) = p.edit().putBoolean("clear", v).apply()
    var auto: Boolean get() = p.getBoolean("auto", true); set(v) = p.edit().putBoolean("auto", v).apply()
    var appliedDay: Long get() = p.getLong("applied", -1); set(v) = p.edit().putLong("applied", v).apply()

    var events: List<Event>
        get() {
            val json = p.getString("events2", null) ?: return oldEvents()
            val a = JSONArray(json)
            return (0 until a.length()).map { a.getJSONObject(it) }.map { o ->
                val r = o.getJSONArray("remind")
                Event(o.getString("name"), o.getInt("day"), o.getInt("month"), o.getBoolean("lunar"),
                    o.getInt("year"), o.getInt("type"), o.getBoolean("repeat"),
                    (0 until r.length()).map { r.getInt(it) }.toSet(), o.getInt("hour"), o.getInt("minute"),
                    o.getString("note"), o.getLong("id"), o.optInt("every", 4))
            }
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
    private fun oldEvents() = p.getString("events", "")!!.lines().mapNotNull { line ->
        val a = line.split("\t")
        if (a.size == 4) Event(a[0], a[1].toInt(), a[2].toInt(), a[3].toBoolean()) else null
    }
}
