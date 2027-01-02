package com.licham.viet

import android.content.Context
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.*
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider
import java.time.LocalDate
import java.time.LocalDateTime

private val TICK = longPreferencesKey("tick")
val OPEN_TAB_KEY = ActionParameters.Key<Int>("open_tab")

/** Đọc lại mỗi lần vẽ; mọi widget dùng chung một kiểu nền. */
private var glass = true

private val BgPorcelain get() = if (glass) Color(0x33FFFFFF) else Color(0xFFF4F5F7)
private val NavyBlock = Color(0xFF1E2235)
private val SoftRedText get() = if (glass) Color(0xFFFFD5D5) else Color(0xFF991B1B)
private val SoftGreenText get() = if (glass) Color(0xFFC8FAD8) else Color(0xFF15803D)
private val Ink get() = if (glass) Color.White else Color(0xFF111827)
private val Gray get() = if (glass) Color(0xFFE5E7EB) else Color(0xFF6B7280)
private val Accent get() = if (glass) Color(0xFFFFE0B2) else Color(0xFFCC4E00)
private val OffMonth get() = if (glass) Color(0x66FFFFFF) else Color(0xFFD1D5DB)
private val CardBg get() = if (glass) R.drawable.bg_widget_glass else R.drawable.bg_widget_card_flat
private val InnerBg get() = if (glass) R.drawable.bg_inner_glass else R.drawable.bg_box_outline

data class WidgetEventItem(val name: String, val date: LocalDate, val daysLeft: Long)

private fun shortDay(d: LocalDate) = if (d.dayOfWeek.value == 7) "CN"
else "Thứ ${d.dayOfWeek.value + 1}"

private data class PillWeatherInfo(
    val tempText: String,
    val label: String,
    val iconRes: Int
)

private fun loadPillWeather(context: Context): PillWeatherInfo {
    val prefs = context.getSharedPreferences("weather_cache", Context.MODE_PRIVATE)
    val temp = prefs.getString("temp_text", null) ?: "--°"
    val label = prefs.getString("weather_label", null) ?: ReceiverWeather.getSavedCity(context)
    val iconRes = when (prefs.getString("weather_kind", "cloud_sun")) {
        "sun" -> R.drawable.ic_weather_sun
        "cloud" -> R.drawable.ic_weather_cloud
        "rain" -> R.drawable.ic_weather_rain
        else -> R.drawable.ic_weather_cloud_sun
    }
    return PillWeatherInfo(tempText = temp, label = label, iconRes = iconRes)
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

private fun card(tabIndex: Int = 0) = GlanceModifier
    .fillMaxSize()
    .background(ImageProvider(CardBg))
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
            glass = WidgetSkin.isGlass(context)
            val now = LocalDateTime.now(LunarCalendar.zone)
            Content(now.toLocalDate(), now.hour, now.minute, upcomingEvents)
        }
    }

    @Composable
    protected abstract fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>)

    suspend fun refresh(context: Context) {
        GlanceAppWidgetManager(context).getGlanceIds(javaClass).forEach { id ->
            updateAppWidgetState(context, id) { it[TICK] = System.currentTimeMillis() }
            update(context, id)
        }
    }
}

class DayWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val isSun = d.dayOfWeek.value == 7

        Column(
            modifier = card(0)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hàng trên: "Thứ 4" / "CN" bên trái, "Tháng 12" bên phải
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                T(
                    text = shortDay(d),
                    size = 12,
                    color = Gray,
                    bold = true
                )
                Spacer(GlanceModifier.defaultWeight())
                T(
                    text = "Tháng ${d.monthValue}",
                    size = 12,
                    color = Color(0xFF111827),
                    bold = true
                )
            }

            // Số ngày dương lịch lớn ở giữa
            Column(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                T(
                    text = "${d.dayOfMonth}",
                    size = 76,
                    color = if (isSun) SoftRedText else Ink,
                    bold = true
                )
            }

            // Dòng dưới: chấm + ngày âm lịch
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                T(
                    text = "●",
                    size = 11,
                    color = if (isGood) SoftGreenText else Gray
                )
                Spacer(GlanceModifier.width(8.dp))
                T(
                    text = "${l.day} tháng ${l.month} - ÂL",
                    size = 13,
                    color = SoftRedText,
                    bold = true
                )
            }
        }
    }
}

class TetWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        Column(card(1).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (events.isEmpty()) {
                Box(GlanceModifier.fillMaxSize(), Alignment.Center) {
                    T("Chưa có sự kiện nào", 13, Gray)
                }
            } else {
                events.forEachIndexed { index, item ->
                    val l = LunarCalendar.toLunar(item.date)
                    val isTodayEvent = item.daysLeft == 0L
                    Row(
                        GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight()
                            .background(if (isTodayEvent) NavyBlock else BgPorcelain)
                            .cornerRadius(14.dp)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(GlanceModifier.defaultWeight()) {
                            T(item.name, 13, if (isTodayEvent) Color.White else Ink, bold = true)
                            T(
                                "%02d/%02d · ${l.day}/${l.month} ÂL".format(item.date.dayOfMonth, item.date.monthValue),
                                11, if (isTodayEvent) Color(0xFFCBD5E1) else Gray
                            )
                        }
                        T(
                            text = when (item.daysLeft) {
                                0L -> "Hôm nay"
                                1L -> "Ngày mai"
                                else -> "Còn ${item.daysLeft}d"
                            },
                            size = 11,
                            color = if (isTodayEvent) Color(0xFFFCD34D) else if (item.daysLeft <= 3L) SoftRedText else SoftGreenText,
                            bold = true
                        )
                    }
                    if (index < events.lastIndex) {
                        Spacer(GlanceModifier.height(6.dp))
                    }
                }
            }
        }
    }
}

class ThayWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val isSun = d.dayOfWeek.value == 7

        val first = d.withDayOfMonth(1)
        val start = first.minusDays(first.dayOfWeek.value - 1L)
        val lastDayOfMonth = first.plusMonths(1).minusDays(1)
        val totalCells = (first.dayOfWeek.value - 1) + lastDayOfMonth.dayOfMonth
        val weekRows = if (totalCells > 35) 6 else 5

        Row(
            card(0).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                GlanceModifier
                    .width(96.dp)
                    .fillMaxHeight()
                    .background(ImageProvider(InnerBg))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                T(shortDay(d), 13, Gray, bold = true)
                T("${d.dayOfMonth}", 44, if (isSun) SoftRedText else Ink, bold = true)
                T("${l.day}/${l.month} ÂL", 12, SoftRedText, bold = true)
                Spacer(GlanceModifier.height(2.dp))
                T(
                    text = if (isGood) "• Hoàng đạo" else "• Hắc đạo",
                    size = 10,
                    color = if (isGood) SoftGreenText else Gray,
                    bold = isGood
                )
            }

            Spacer(GlanceModifier.width(16.dp))

            Column(
                GlanceModifier.defaultWeight().fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                T("Tháng ${d.monthValue}", 14, Ink, bold = true)
                Spacer(GlanceModifier.height(6.dp))
                Row(GlanceModifier.fillMaxWidth()) {
                    listOf("2", "3", "4", "5", "6", "7", "CN").forEachIndexed { idx, label ->
                        Box(GlanceModifier.defaultWeight(), Alignment.Center) {
                            T(label, 12, if (idx == 6) SoftRedText else Ink, bold = true)
                        }
                    }
                }
                Spacer(GlanceModifier.height(2.dp))
                Box(GlanceModifier.fillMaxWidth().height(1.5.dp).background(Ink)) {}
                Spacer(GlanceModifier.height(3.dp))
                Column(GlanceModifier.fillMaxWidth().defaultWeight()) {
                    repeat(weekRows) { w ->
                        Row(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                            repeat(7) { c ->
                                val cellDate = start.plusDays(w * 7L + c)
                                val inMonth = cellDate.monthValue == d.monthValue
                                val isToday = cellDate == d
                                val isCellSun = c == 6

                                Box(GlanceModifier.defaultWeight(), Alignment.Center) {
                                    if (!inMonth) {
                                        T(" ", 11)
                                    } else if (isToday) {
                                        Box(
                                            GlanceModifier
                                                .width(22.dp)
                                                .height(17.dp)
                                                .background(NavyBlock)
                                                .cornerRadius(5.dp),
                                            Alignment.Center
                                        ) {
                                            T("${cellDate.dayOfMonth}", 11, Color.White, bold = true)
                                        }
                                    } else {
                                        T(
                                            text = "${cellDate.dayOfMonth}",
                                            size = 11,
                                            color = if (isCellSun) SoftRedText else Ink,
                                            bold = isCellSun
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

class MonthWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val first = d.withDayOfMonth(1)
        val start = first.minusDays(first.dayOfWeek.value - 1L)
        val a = LunarCalendar.toLunar(first)
        val b = LunarCalendar.toLunar(first.plusMonths(1).minusDays(1))
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        Column(card(0).padding(14.dp)) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(GlanceModifier.defaultWeight()) {
                    T("Tháng ${d.monthValue},${d.year}", 20, Ink, bold = true)
                    T("Tháng ${a.month} – ${b.month} âm · ${LunarCalendar.canChiYear(l)}", 12, Gray)
                }
                T(
                    text = if (isGood) "Hoàng đạo" else "Hắc đạo",
                    size = 11,
                    color = if (isGood) Color(0xFF6EE7B7) else Color.White,
                    bold = true,
                    modifier = GlanceModifier
                        .background(NavyBlock)
                        .cornerRadius(10.dp)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Spacer(GlanceModifier.height(8.dp))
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
            Box(GlanceModifier.fillMaxWidth().height(1.dp).background(Color(0xFFE5E7EB))) {}
            Spacer(GlanceModifier.height(6.dp))
            T("Hôm nay · ${l.day}/${l.month} âm · Ngày ${LunarCalendar.canChiDay(d)}", 13, Ink, bold = true)
            T("Giờ tốt: ${LunarCalendar.goodHourNames(d)}", 11, Gray, lines = 2)
        }
    }

    @Composable
    private fun Cell(date: LocalDate, today: LocalDate, sunday: Boolean, modifier: GlanceModifier) {
        val l = LunarCalendar.toLunar(date)
        val inMonth = date.monthValue == today.monthValue
        val isToday = date == today
        val solar = when {
            !inMonth -> OffMonth
            isToday -> Color.White
            sunday -> SoftRedText
            else -> Ink
        }
        val lunar = when {
            !inMonth -> OffMonth
            isToday -> Color(0xFFFCD34D)
            l.day == 1 || l.day == 15 -> SoftGreenText
            else -> Gray
        }
        val bg = if (isToday) modifier.background(NavyBlock).cornerRadius(12.dp) else modifier
        Column(bg, Alignment.CenterVertically, Alignment.CenterHorizontally) {
            T("${date.dayOfMonth}", 13, solar, bold = true)
            T(if (l.day == 1) "1/${l.month}" else "${l.day}", 9, lunar)
        }
    }
}

class ClockPillWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val context = LocalContext.current
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val pkgName = context.packageName
        val weather = remember(d, hour, minute) { loadPillWeather(context) }

        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(CardBg))
                .cornerRadius(24.dp)
                .clickable(actionStartActivity<MainActivity>(actionParametersOf(OPEN_TAB_KEY to 0)))
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(GlanceModifier.width(105.dp), Alignment.CenterStart) {
                AndroidRemoteViews(
                    remoteViews = RemoteViews(
                        pkgName,
                        if (glass) R.layout.widget_clock_full_glass else R.layout.widget_clock_full
                    )
                )
            }

            Box(GlanceModifier.width(1.5.dp).height(30.dp).background(Ink)) {}
            Spacer(GlanceModifier.width(12.dp))

            Column(GlanceModifier.defaultWeight()) {
                T("${shortDay(d)}, ${d.dayOfMonth}/${d.monthValue}/${d.year}", 13, Ink, bold = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T("${l.day}/${l.month} ÂL", 12, SoftRedText, bold = true)
                    T("  •  ", 12, Gray)
                    T(
                        text = if (isGood) "Hoàng đạo" else "Hắc đạo",
                        size = 12,
                        color = if (isGood) SoftGreenText else Gray,
                        bold = isGood
                    )
                }
            }

            Spacer(GlanceModifier.width(10.dp))

            // Cột thời tiết bên phải
            Column(
                horizontalAlignment = Alignment.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        provider = ImageProvider(weather.iconRes),
                        contentDescription = "Thời tiết",
                        modifier = GlanceModifier.size(18.dp)
                    )
                    Spacer(GlanceModifier.width(4.dp))
                    T(weather.tempText, 14, Ink, bold = true)
                }
                T(weather.label, 10, Gray, lines = 1)
            }
        }
    }
}

class ClockPillWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val pkgName = LocalContext.current.packageName

        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(CardBg))
                .cornerRadius(24.dp)
                .clickable(actionStartActivity<MainActivity>(actionParametersOf(OPEN_TAB_KEY to 0)))
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(GlanceModifier.width(105.dp), Alignment.CenterStart) {
                AndroidRemoteViews(remoteViews = RemoteViews(pkgName,
                    if (glass) R.layout.widget_clock_full_glass else R.layout.widget_clock_full))
            }

            Box(GlanceModifier.width(1.5.dp).height(30.dp).background(Ink)) {}
            Spacer(GlanceModifier.width(14.dp))

            Column(GlanceModifier.defaultWeight()) {
                T("${shortDay(d)},${d.dayOfMonth}/${d.monthValue}/${d.year}", 13, Ink, bold = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T("${l.day}/${l.month} ÂL", 12, SoftRedText, bold = true)
                    T("  •  ", 12, Gray)
                    T(
                        text = if (isGood) "Hoàng đạo" else "Hắc đạo",
                        size = 12,
                        color = if (isGood) SoftGreenText else Gray,
                        bold = isGood
                    )
                }
            }
        }
    }
}

abstract class BaseReceiver : GlanceAppWidgetReceiver() {
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        Scheduler.schedule(context.applicationContext)
    }
}

class ReceiverDay : BaseReceiver() { override val glanceAppWidget = DayWidget() }
class ReceiverTet : BaseReceiver() { override val glanceAppWidget = TetWidget() }
class ReceiverThay : BaseReceiver() { override val glanceAppWidget = ThayWidget() }
class ReceiverMonth : BaseReceiver() { override val glanceAppWidget = MonthWidget() }
class ReceiverClock : BaseReceiver() { override val glanceAppWidget = ClockWidget() }
class ReceiverClockPill : BaseReceiver() { override val glanceAppWidget = ClockPillWidget() }

suspend fun refreshAllWidgets(context: Context) = listOf(
    DayWidget(), TetWidget(), ThayWidget(), MonthWidget(),
    ClockWidget(), ClockPillWidget()
).forEach { it.refresh(context) }
