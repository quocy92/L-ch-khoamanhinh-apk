package com.licham.viet

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.*
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

private val TICK = longPreferencesKey("tick")
val OPEN_TAB_KEY = ActionParameters.Key<Int>("open_tab")

private val BgCard = Color(0xFFFFFFFF)
private val BgPorcelain = Color(0xFFFAF9F6)
private val SoftRedBg = Color(0xFFFEF2F2)
private val SoftRedText = Color(0xFF991B1B)
private val SoftGreenBg = Color(0xFFDCFCE7)
private val SoftGreenText = Color(0xFF15803D)
private val DividerLine = Color(0xFFE5E7EB)
private val Ink = Color(0xFF111827)
private val Gray = Color(0xFF6B7280)
private val Faint = Color(0xFFD1D5DB)

data class WidgetEventItem(val name: String, val date: LocalDate, val daysLeft: Long)

data class DailyForecast(
    val dayLabel: String,
    val weatherCode: Int,
    val minTemp: Int,
    val maxTemp: Int,
    val rainProb: Int
)

data class WeatherInfo(
    val city: String,
    val temp: Int,
    val desc: String,
    val weatherCode: Int,
    val minTemp: Int,
    val maxTemp: Int,
    val rainProb: Int,
    val forecast: List<DailyForecast>
)

internal fun titleDay(d: LocalDate) = if (d.dayOfWeek.value == 7) "Chủ Nhật"
else "Thứ " + listOf("Hai", "Ba", "Tư", "Năm", "Sáu", "Bảy")[d.dayOfWeek.value - 1]

object WeatherFetcher {
    private fun descForCode(code: Int): String = when (code) {
        0 -> "Trời quang"
        1, 2 -> "Ít mây"
        3 -> "Nhiều mây"
        45, 48 -> "Sương mù"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "Có mưa"
        71, 73, 75, 77, 85, 86 -> "Có tuyết"
        95, 96, 99 -> "Dông bão"
        else -> "Mây rải rác"
    }

    @Suppress("DEPRECATION")
    private fun resolveCityName(context: Context, lat: Double, lon: Double): String? {
        return runCatching {
            val geocoder = Geocoder(context, Locale("vi", "VN"))
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            val addr = addresses?.firstOrNull()
            val sub = addr?.subAdminArea ?: addr?.locality
            val admin = addr?.adminArea
            when {
                !sub.isNullOrBlank() && !admin.isNullOrBlank() -> "$sub, $admin"
                !admin.isNullOrBlank() -> admin
                !sub.isNullOrBlank() -> sub
                else -> null
            }
        }.getOrNull()
    }

    @SuppressLint("MissingPermission")
    suspend fun fetch(context: Context, forceRefresh: Boolean = false): WeatherInfo = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences("smart_weather_cache", Context.MODE_PRIVATE)
        val lastFetch = prefs.getLong("last_fetch", 0L)
        val isCacheFresh = !forceRefresh && (System.currentTimeMillis() - lastFetch < 25 * 60 * 1000L)

        var lat = prefs.getFloat("lat", 0f).toDouble()
        var lon = prefs.getFloat("lon", 0f).toDouble()
        var cityName = prefs.getString("city", "") ?: ""

        if (!isCacheFresh || (lat == 0.0 && lon == 0.0)) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            if (hasPerm) {
                runCatching {
                    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                    val providers = lm.getProviders(true)
                    val loc = providers.mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
                    if (loc != null) {
                        lat = loc.latitude
                        lon = loc.longitude
                        resolveCityName(context, lat, lon)?.let { cityName = it }
                    }
                }
            }

            if (lat == 0.0 && lon == 0.0) {
                runCatching {
                    val ipHost = "http://" + "ip-api.com"
                    val ipPath = "/json/?fields=lat,lon,city,regionName"
                    val ipJson = JSONObject(URL(ipHost + ipPath).readText())
                    lat = ipJson.getDouble("lat")
                    lon = ipJson.getDouble("lon")
                    cityName = resolveCityName(context, lat, lon)
                        ?: ipJson.optString("city").ifBlank { "Việt Nam" }
                }.onFailure {
                    lat = 21.0285
                    lon = 105.8542
                    cityName = "Hà Nội"
                }
            }

            if (cityName.isBlank()) cityName = "Việt Nam"
            prefs.edit()
                .putFloat("lat", lat.toFloat())
                .putFloat("lon", lon.toFloat())
                .putString("city", cityName)
                .apply()
        }

        val rawJson = if (isCacheFresh && prefs.getString("json", null) != null) {
            prefs.getString("json", null)
        } else {
            runCatching {
                val host = "https://" + "api.open-meteo.com"
                val path = "/v1/forecast?latitude=$lat&longitude=$lon"
                val query = "&current=temperature_2m,weather_code" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                    "&timezone=auto&forecast_days=5"
                val text = URL(host + path + query).readText()
                prefs.edit()
                    .putString("json", text)
                    .putLong("last_fetch", System.currentTimeMillis())
                    .apply()
                text
            }.getOrElse {
                prefs.getString("json", null)
            }
        }

        if (rawJson != null) {
            runCatching {
                val json = JSONObject(rawJson)
                val current = json.getJSONObject("current")
                val curTemp = current.getDouble("temperature_2m").toInt()
                val curCode = current.getInt("weather_code")

                val daily = json.getJSONObject("daily")
                val times = daily.getJSONArray("time")
                val codes = daily.getJSONArray("weather_code")
                val maxs = daily.getJSONArray("temperature_2m_max")
                val mins = daily.getJSONArray("temperature_2m_min")
                val rains = daily.getJSONArray("precipitation_probability_max")

                val list = (0 until minOf(5, times.length())).map { i ->
                    val d = LocalDate.parse(times.getString(i))
                    val label = if (i == 0) "Nay" else if (d.dayOfWeek.value == 7) "CN" else "T${d.dayOfWeek.value + 1}"
                    DailyForecast(
                        dayLabel = label,
                        weatherCode = codes.getInt(i),
                        minTemp = mins.getDouble(i).toInt(),
                        maxTemp = maxs.getDouble(i).toInt(),
                        rainProb = rains.optInt(i, 0)
                    )
                }
                val todayF = list.firstOrNull()
                return@withContext WeatherInfo(
                    city = cityName,
                    temp = curTemp,
                    desc = descForCode(curCode),
                    weatherCode = curCode,
                    minTemp = todayF?.minTemp ?: curTemp,
                    maxTemp = todayF?.maxTemp ?: curTemp,
                    rainProb = todayF?.rainProb ?: 0,
                    forecast = list
                )
            }
        }

        WeatherInfo(
            city = cityName,
            temp = 24,
            desc = "Nhiều mây",
            weatherCode = 3,
            minTemp = 20,
            maxTemp = 27,
            rainProb = 15,
            forecast = listOf(
                DailyForecast("Nay", 3, 20, 27, 15),
                DailyForecast("T5", 2, 21, 28, 10),
                DailyForecast("T6", 0, 22, 29, 5),
                DailyForecast("T7", 2, 21, 28, 20),
                DailyForecast("CN", 61, 19, 25, 45)
            )
        )
    }
}

@Composable
private fun T(
    text: String,
    size: Int,
    color: Color = Ink,
    bold: Boolean = false,
    lines: Int = 1,
    modifier: GlanceModifier = GlanceModifier
) = Text(
    text = text,
    modifier = modifier,
    maxLines = lines,
    style = TextStyle(
        color = ColorProvider(color),
        fontSize = size.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
    )
)

@Composable
private fun Thay(modifier: GlanceModifier, id: Int = R.drawable.thay) =
    Image(ImageProvider(id), null, modifier, ContentScale.Fit)

private fun card(tabIndex: Int = 0) = GlanceModifier
    .fillMaxSize()
    .background(BgCard)
    .cornerRadius(24.dp)
    .clickable(actionStartActivity<MainActivity>(actionParametersOf(OPEN_TAB_KEY to tabIndex)))

private fun loadUpcomingEvents(context: Context): List<WidgetEventItem> {
    val today = LunarCalendar.today()
    val userEvents = Store(context).events
    return (userEvents + HOLIDAYS)
        .mapNotNull { e ->
            (0L..420L).asSequence()
                .map { today.plusDays(it) }
                .firstOrNull { e.on(it) }
                ?.let { d -> WidgetEventItem(e.name, d, d.toEpochDay() - today.toEpochDay()) }
        }
        .sortedBy { it.daysLeft }
        .take(3)
}

abstract class LichWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val upcomingEvents = loadUpcomingEvents(context)
        provideContent {
            currentState(TICK)
            val now = LocalDateTime.now(LunarCalendar.zone)
            Content(now.toLocalDate(), now.hour, upcomingEvents)
        }
    }

    @Composable
    protected abstract fun Content(d: LocalDate, hour: Int, events: List<WidgetEventItem>)

    suspend fun refresh(context: Context) {
        GlanceAppWidgetManager(context).getGlanceIds(javaClass).forEach { id ->
            updateAppWidgetState(context, id) { it[TICK] = System.currentTimeMillis() }
            update(context, id)
        }
    }
}

/** 1. Widget Lịch Ngày */
class DayWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val isSun = d.dayOfWeek.value == 7
        Column(card(0).padding(14.dp)) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                T("THÁNG ${d.monthValue}", 12, SoftRedText, bold = true, modifier = GlanceModifier.defaultWeight())
                T(
                    text = if (isGood) "● Hoàng đạo" else "● Hắc đạo",
                    size = 11,
                    color = if (isGood) SoftGreenText else Gray,
                    bold = true
                )
            }
            Row(
                GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(GlanceModifier.defaultWeight()) {
                    T("${d.dayOfMonth}", 46, if (isSun) SoftRedText else Ink, bold = true)
                    T(titleDay(d), 13, if (isSun) SoftRedText else Gray, bold = true)
                }
                Thay(GlanceModifier.width(50.dp).height(82.dp))
            }
            Box(
                GlanceModifier
                    .fillMaxWidth()
                    .background(SoftRedBg)
                    .cornerRadius(12.dp)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                Alignment.Center
            ) {
                T("${l.day}/${l.month} ÂL · ${LunarCalendar.canChiDay(d)}", 11, SoftRedText, bold = true)
            }
        }
    }
}

/** 2. Widget Sự Kiện - Hiển thị 3 sự kiện sắp tới */
class TetWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, events: List<WidgetEventItem>) {
        Column(card(1).padding(14.dp)) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                T("SỰ KIỆN SẮP TỚI", 12, SoftRedText, bold = true, modifier = GlanceModifier.defaultWeight())
                T("Xem tất cả ›", 11, Gray)
            }
            Spacer(GlanceModifier.height(8.dp))
            if (events.isEmpty()) {
                Box(GlanceModifier.fillMaxSize(), Alignment.Center) {
                    T("Chưa có sự kiện nào", 13, Gray)
                }
            } else {
                Column(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                    events.forEachIndexed { index, item ->
                        val l = LunarCalendar.toLunar(item.date)
                        Row(
                            GlanceModifier
                                .fillMaxWidth()
                                .background(if (item.daysLeft == 0L) SoftRedBg else BgPorcelain)
                                .cornerRadius(12.dp)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(GlanceModifier.defaultWeight()) {
                                T(item.name, 13, Ink, bold = true)
                                T(
                                    "%02d/%02d · ${l.day}/${l.month} ÂL".format(item.date.dayOfMonth, item.date.monthValue),
                                    11, Gray
                                )
                            }
                            T(
                                text = when (item.daysLeft) {
                                    0L -> "Hôm nay"
                                    1L -> "Ngày mai"
                                    else -> "Còn ${item.daysLeft}d"
                                },
                                size = 11,
                                color = if (item.daysLeft <= 3L) SoftRedText else SoftGreenText,
                                bold = true
                            )
                        }
                        if (index < events.lastIndex) {
                            Spacer(GlanceModifier.height(5.dp))
                        }
                    }
                }
            }
        }
    }
}

/** 3. Widget Thầy Dặn */
class ThayWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val isSun = d.dayOfWeek.value == 7
        Row(card(0).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(
                GlanceModifier
                    .width(96.dp)
                    .fillMaxHeight()
                    .background(SoftRedBg)
                    .cornerRadius(18.dp)
                    .padding(8.dp),
                Alignment.CenterVertically,
                Alignment.CenterHorizontally
            ) {
                T(titleDay(d).uppercase(), 11, SoftRedText, bold = true)
                T("${d.dayOfMonth}", 40, if (isSun) SoftRedText else Ink, bold = true)
                T("Tháng ${d.monthValue}", 12, Gray, bold = true)
                Spacer(GlanceModifier.height(2.dp))
                T("${l.day}/${l.month} ÂL", 11, SoftRedText, bold = true)
            }
            Spacer(GlanceModifier.width(12.dp))
            Column(GlanceModifier.defaultWeight().fillMaxHeight()) {
                T("LỜI THẦY DẶN", 11, SoftRedText, bold = true)
                Spacer(GlanceModifier.height(4.dp))
                Row(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.Bottom) {
                    Column(GlanceModifier.defaultWeight().fillMaxHeight()) {
                        T(
                            LunarCalendar.advice(d), 14, Ink, bold = true, lines = 3,
                            modifier = GlanceModifier.defaultWeight()
                        )
                        T("${LunarCalendar.canChiDay(d)} · ${LunarCalendar.canChiMonth(l)}", 11, Gray)
                    }
                    Thay(GlanceModifier.width(56.dp).height(94.dp))
                }
            }
        }
    }
}

/** 4. Widget Ngày & Giờ (Strip) */
class StripWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        Row(
            card(0).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                GlanceModifier
                    .width(54.dp)
                    .height(52.dp)
                    .background(SoftRedBg)
                    .cornerRadius(16.dp),
                Alignment.CenterVertically,
                Alignment.CenterHorizontally
            ) {
                T("${l.day}", 20, SoftRedText, bold = true)
                T("TH.${l.month}", 10, SoftRedText, bold = true)
            }
            Column(GlanceModifier.defaultWeight().padding(start = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T("Ngày ${LunarCalendar.canChiDay(d)}", 15, Ink, bold = true)
                    Spacer(GlanceModifier.width(6.dp))
                    T(
                        if (isGood) "● Hoàng đạo" else "● Hắc đạo",
                        11,
                        if (isGood) SoftGreenText else Gray,
                        bold = true
                    )
                }
                Spacer(GlanceModifier.height(2.dp))
                T(LunarCalendar.hourText(d, hour), 12, Gray)
            }
            Thay(GlanceModifier.width(34.dp).height(54.dp))
        }
    }
}

/** 5. Widget Lịch Tháng */
class MonthWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, events: List<WidgetEventItem>) {
        val first = d.withDayOfMonth(1)
        val start = first.minusDays(first.dayOfWeek.value - 1L)
        val a = LunarCalendar.toLunar(first)
        val b = LunarCalendar.toLunar(first.plusMonths(1).minusDays(1))
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        Column(card(0).padding(14.dp)) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(GlanceModifier.defaultWeight()) {
                    T("Tháng ${d.monthValue}, ${d.year}", 20, Ink, bold = true)
                    T("Tháng ${a.month} – ${b.month} âm · ${LunarCalendar.canChiYear(l)}", 12, Gray)
                    Spacer(GlanceModifier.height(5.dp))
                    T(
                        text = if (isGood) "Ngày Hoàng đạo · ${LunarCalendar.canChiDay(d)}" else "Ngày ${LunarCalendar.canChiDay(d)}",
                        size = 11,
                        color = if (isGood) SoftGreenText else SoftRedText,
                        bold = true,
                        modifier = GlanceModifier
                            .background(if (isGood) SoftGreenBg else SoftRedBg)
                            .cornerRadius(10.dp)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Thay(GlanceModifier.width(44.dp).height(70.dp))
            }
            Spacer(GlanceModifier.height(6.dp))
            Column(GlanceModifier.fillMaxWidth().defaultWeight()) {
                Row(GlanceModifier.fillMaxWidth()) {
                    listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEachIndexed { i, n ->
                        Box(GlanceModifier.defaultWeight(), Alignment.Center) {
                            T(n, 11, if (i == 6) SoftRedText else Gray, bold = true)
                        }
                    }
                }
                repeat(6) { w ->
                    Row(GlanceModifier.fillMaxWidth().defaultWeight()) {
                        repeat(7) { c ->
                            val date = start.plusDays(w * 7L + c)
                            Cell(date, d, c == 6, GlanceModifier.defaultWeight().fillMaxHeight())
                        }
                    }
                }
            }
            Box(GlanceModifier.fillMaxWidth().height(1.dp).background(DividerLine)) {}
            Spacer(GlanceModifier.height(6.dp))
            T("Hôm nay · ${l.day}/${l.month} âm", 13, Ink, bold = true)
            T("Giờ tốt: ${LunarCalendar.goodHourNames(d)}", 11, Gray, lines = 2)
        }
    }

    @Composable
    private fun Cell(date: LocalDate, today: LocalDate, sunday: Boolean, modifier: GlanceModifier) {
        val l = LunarCalendar.toLunar(date)
        val inMonth = date.monthValue == today.monthValue
        val isToday = date == today
        val solar = when {
            !inMonth -> Faint
            isToday -> SoftRedText
            sunday -> SoftRedText
            else -> Ink
        }
        val lunar = when {
            !inMonth -> Faint
            isToday -> SoftRedText
            l.day == 1 || l.day == 15 -> SoftGreenText
            else -> Gray
        }
        val bg = if (isToday) modifier.background(SoftRedBg).cornerRadius(12.dp) else modifier
        Column(bg, Alignment.CenterVertically, Alignment.CenterHorizontally) {
            T("${date.dayOfMonth}", 13, solar, bold = true)
            T(if (l.day == 1) "1/${l.month}" else "${l.day}", 9, lunar)
        }
    }
}

class RefreshSmartWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        SmartWidget().refresh(context, forceWeather = true)
    }
}

/** 6. Widget Tổng Hợp Co Giãn (4x2 -> 4x5) giống video */
class SmartWidget : GlanceAppWidget() {
    companion object {
        private val SIZE_4X2 = DpSize(250.dp, 110.dp)
        private val SIZE_4X3 = DpSize(250.dp, 190.dp)
        private val SIZE_4X4 = DpSize(250.dp, 280.dp)
        private val SIZE_4X5 = DpSize(250.dp, 370.dp)
        private val FORCE_WEATHER = booleanPreferencesKey("force_weather")
    }

    override val sizeMode = SizeMode.Responsive(setOf(SIZE_4X2, SIZE_4X3, SIZE_4X4, SIZE_4X5))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val force = prefs[FORCE_WEATHER] ?: false
            val weather = runBlocking { WeatherFetcher.fetch(context, force) }
            val events = loadUpcomingEvents(context)
            val now = LocalDateTime.now(LunarCalendar.zone)
            val h = LocalSize.current.height
            val tier = when {
                h >= 350.dp -> 4
                h >= 260.dp -> 3
                h >= 175.dp -> 2
                else -> 1
            }
            val bitmap = SmartWidgetPainter.render(context, now, weather, events, tier)
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(24.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.TopStart
            ) {
                Image(
                    provider = ImageProvider(bitmap),
                    contentDescription = "Lịch & Thời tiết Tết",
                    contentScale = ContentScale.FillBounds,
                    modifier = GlanceModifier.fillMaxSize()
                )
                Box(
                    modifier = GlanceModifier
                        .width(200.dp)
                        .height(44.dp)
                        .clickable(actionRunCallback<RefreshSmartWidgetAction>())
                ) {}
            }
        }
    }

    suspend fun refresh(context: Context, forceWeather: Boolean = false) {
        GlanceAppWidgetManager(context).getGlanceIds(javaClass).forEach { id ->
            updateAppWidgetState(context, id) {
                it[TICK] = System.currentTimeMillis()
                it[FORCE_WEATHER] = forceWeather
            }
            update(context, id)
        }
    }
}

class ReceiverDay : GlanceAppWidgetReceiver() { override val glanceAppWidget = DayWidget() }
class ReceiverTet : GlanceAppWidgetReceiver() { override val glanceAppWidget = TetWidget() }
class ReceiverThay : GlanceAppWidgetReceiver() { override val glanceAppWidget = ThayWidget() }
class ReceiverStrip : GlanceAppWidgetReceiver() { override val glanceAppWidget = StripWidget() }
class ReceiverMonth : GlanceAppWidgetReceiver() { override val glanceAppWidget = MonthWidget() }
class ReceiverSmart : GlanceAppWidgetReceiver() { override val glanceAppWidget = SmartWidget() }

suspend fun refreshAllWidgets(context: Context, forceWeather: Boolean = false) {
    listOf(DayWidget(), TetWidget(), ThayWidget(), StripWidget(), MonthWidget()).forEach { it.refresh(context) }
    SmartWidget().refresh(context, forceWeather)
}
