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

// Bảng màu Tím than hiện đại & Chữ sáng
private val BgNavy = Color(0xFF161822)          // Nền thẻ chính tím than đậm
private val BgNavySurface = Color(0xFF222636)   // Thẻ con / ô giờ phút tím than sáng
private val BgNavyHighlight = Color(0xFF2E344B) // Nhãn pill / ngày hôm nay nổi bật
private val DividerDark = Color(0xFF2D3246)     // Đường kẻ phân tách mảnh
private val TextWhite = Color(0xFFFFFFFF)       // Chữ chính trắng sáng
private val TextMuted = Color(0xFF9CA3AF)       // Chữ phụ xám bạc
private val TextDim = Color(0xFF4B5563)         // Ngày ngoài tháng
private val AccentGold = Color(0xFFFBBF24)      // Điểm nhấn Âm lịch / Can Chi vàng ấm
private val AccentCoral = Color(0xFFF87171)     // Điểm nhấn Chủ Nhật / Hôm nay đỏ san hô dịu
private val AccentMint = Color(0xFF34D399)      // Điểm nhấn Hoàng đạo xanh ngọc sáng

data class WidgetEventItem(val name: String, val date: LocalDate, val daysLeft: Long)

private fun titleDay(d: LocalDate) = if (d.dayOfWeek.value == 7) "Chủ Nhật"
else "Thứ " + listOf("Hai", "Ba", "Tư", "Năm", "Sáu", "Bảy")[d.dayOfWeek.value - 1]

private fun shortDay(d: LocalDate) = if (d.dayOfWeek.value == 7) "CN"
else "Thứ ${d.dayOfWeek.value + 1}"

@Composable
private fun T(
    text: String,
    size: Int,
    color: Color = TextWhite,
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
    .background(BgNavy)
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

/** 1. Widget Lịch Ngày 2x2 - Nền tím than + Chữ trắng sáng */
class DayWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val isSun = d.dayOfWeek.value == 7

        Column(
            card(0).padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                T("THÁNG ${d.monthValue}", 11, TextMuted, bold = true, modifier = GlanceModifier.defaultWeight())
                T(
                    text = if (isGood) "● Hoàng đạo" else "● Hắc đạo",
                    size = 11,
                    color = if (isGood) AccentMint else TextMuted,
                    bold = isGood
                )
            }

            Column(
                GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                T("${d.dayOfMonth}", 52, if (isSun) AccentCoral else TextWhite, bold = true)
                T(titleDay(d), 14, if (isSun) AccentCoral else TextMuted, bold = true)
            }

            Box(
                GlanceModifier
                    .fillMaxWidth()
                    .background(BgNavySurface)
                    .cornerRadius(12.dp)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                Alignment.Center
            ) {
                T("${l.day}/${l.month} ÂL · ${LunarCalendar.canChiYear(l)}", 11, AccentGold, bold = true)
            }
        }
    }
}

/** 2. Widget Sự Kiện - Nền tím than + 3 thẻ sự kiện sáng màu */
class TetWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        Column(card(1).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (events.isEmpty()) {
                Box(GlanceModifier.fillMaxSize(), Alignment.Center) {
                    T("Chưa có sự kiện nào", 13, TextMuted)
                }
            } else {
                events.forEachIndexed { index, item ->
                    val l = LunarCalendar.toLunar(item.date)
                    Row(
                        GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight()
                            .background(if (item.daysLeft == 0L) BgNavyHighlight else BgNavySurface)
                            .cornerRadius(14.dp)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(GlanceModifier.defaultWeight()) {
                            T(item.name, 13, TextWhite, bold = true)
                            T(
                                "%02d/%02d · ${l.day}/${l.month} ÂL".format(item.date.dayOfMonth, item.date.monthValue),
                                11, TextMuted
                            )
                        }
                        T(
                            text = when (item.daysLeft) {
                                0L -> "Hôm nay"
                                1L -> "Ngày mai"
                                else -> "Còn ${item.daysLeft}d"
                            },
                            size = 11,
                            color = if (item.daysLeft <= 3L) AccentGold else AccentMint,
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

/** 3. Widget Lịch 4x2 - Thẻ tím than sáng bên trái + Lưới lịch tháng chữ trắng bên phải */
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
            card(0).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Cột trái: Thẻ bo góc tím than sáng
            Column(
                GlanceModifier
                    .width(96.dp)
                    .fillMaxHeight()
                    .background(BgNavySurface)
                    .cornerRadius(18.dp)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                T(shortDay(d), 12, TextMuted, bold = true)
                T("${d.dayOfMonth}", 42, if (isSun) AccentCoral else TextWhite, bold = true)
                T("${l.day}/${l.month} ÂL", 12, AccentGold, bold = true)
                Spacer(GlanceModifier.height(2.dp))
                T(
                    text = if (isGood) "● Hoàng đạo" else "● Hắc đạo",
                    size = 10,
                    color = if (isGood) AccentMint else TextMuted,
                    bold = isGood
                )
            }

            Spacer(GlanceModifier.width(14.dp))

            // Cột phải: Tiêu đề tháng + Lưới lịch tháng chữ sáng
            Column(
                GlanceModifier.defaultWeight().fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                T("Tháng ${d.monthValue}", 13, TextWhite, bold = true)

                Spacer(GlanceModifier.height(6.dp))

                Row(GlanceModifier.fillMaxWidth()) {
                    listOf("2", "3", "4", "5", "6", "7", "CN").forEachIndexed { idx, label ->
                        Box(GlanceModifier.defaultWeight(), Alignment.Center) {
                            T(label, 11, if (idx == 6) AccentCoral else TextMuted, bold = true)
                        }
                    }
                }

                Spacer(GlanceModifier.height(3.dp))
                Box(GlanceModifier.fillMaxWidth().height(1.dp).background(DividerDark)) {}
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
                                                .background(AccentGold)
                                                .cornerRadius(6.dp),
                                            Alignment.Center
                                        ) {
                                            T("${cellDate.dayOfMonth}", 11, BgNavy, bold = true)
                                        }
                                    } else {
                                        T(
                                            text = "${cellDate.dayOfMonth}",
                                            size = 11,
                                            color = if (isCellSun) AccentCoral else TextWhite,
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

/** 4. Widget Ngày & Giờ (Strip 4x1 / 2x1) - Nền tím than + Chữ sáng */
class StripWidget : LichWidget() {
    override val sizeMode = SizeMode.Exact

    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val isSun = d.dayOfWeek.value == 7
        val isCompact = LocalSize.current.width < 210.dp

        val dayLabel = shortDay(d)

        Row(
            card(0).padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                GlanceModifier
                    .width(if (isCompact) 48.dp else 56.dp)
                    .height(if (isCompact) 48.dp else 56.dp)
                    .background(BgNavySurface)
                    .cornerRadius(16.dp),
                Alignment.CenterVertically,
                Alignment.CenterHorizontally
            ) {
                T("${d.dayOfMonth}", if (isCompact) 20 else 22, if (isSun) AccentCoral else TextWhite, bold = true)
                T("T.${d.monthValue}", if (isCompact) 10 else 11, TextMuted, bold = true)
            }

            Spacer(GlanceModifier.width(if (isCompact) 10.dp else 14.dp))

            Column(
                GlanceModifier.defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                T(
                    text = if (isCompact) "$dayLabel, ${l.day}/${l.month}"
                    else "$dayLabel, ${l.day}/${l.month} - ${LunarCalendar.canChiYear(l)}",
                    size = if (isCompact) 13 else 15,
                    color = TextWhite,
                    bold = true
                )
                Spacer(GlanceModifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T(
                        text = LunarCalendar.canChiDay(d),
                        size = if (isCompact) 11 else 13,
                        color = AccentGold,
                        bold = true
                    )
                    T(
                        text = "  •  ",
                        size = if (isCompact) 11 else 13,
                        color = TextMuted
                    )
                    T(
                        text = if (isGood) "Hoàng đạo" else "Hắc đạo",
                        size = if (isCompact) 11 else 13,
                        color = if (isGood) AccentMint else TextMuted,
                        bold = isGood
                    )
                }
            }
        }
    }
}

/** 5. Widget Lịch Tháng - Nền tím than + Chữ sáng */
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
                    T("Tháng ${d.monthValue}, ${d.year}", 20, TextWhite, bold = true)
                    T("Tháng ${a.month} – ${b.month} âm · ${LunarCalendar.canChiYear(l)}", 12, TextMuted)
                }
                T(
                    text = if (isGood) "Hoàng đạo" else "Hắc đạo",
                    size = 11,
                    color = if (isGood) AccentMint else TextMuted,
                    bold = true,
                    modifier = GlanceModifier
                        .background(BgNavySurface)
                        .cornerRadius(10.dp)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Spacer(GlanceModifier.height(8.dp))
            Column(GlanceModifier.fillMaxWidth().defaultWeight()) {
                Row(GlanceModifier.fillMaxWidth()) {
                    listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEachIndexed { i, n ->
                        Box(GlanceModifier.defaultWeight(), Alignment.Center) {
                            T(n, 11, if (i == 6) AccentCoral else TextMuted, bold = true)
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
            Box(GlanceModifier.fillMaxWidth().height(1.dp).background(DividerDark)) {}
            Spacer(GlanceModifier.height(6.dp))
            T("Hôm nay · ${l.day}/${l.month} âm · Ngày ${LunarCalendar.canChiDay(d)}", 13, TextWhite, bold = true)
            T("Giờ tốt: ${LunarCalendar.goodHourNames(d)}", 11, TextMuted, lines = 2)
        }
    }

    @Composable
    private fun Cell(date: LocalDate, today: LocalDate, sunday: Boolean, modifier: GlanceModifier) {
        val l = LunarCalendar.toLunar(date)
        val inMonth = date.monthValue == today.monthValue
        val isToday = date == today
        val solar = when {
            !inMonth -> TextDim
            isToday -> BgNavy
            sunday -> AccentCoral
            else -> TextWhite
        }
        val lunar = when {
            !inMonth -> TextDim
            isToday -> BgNavy
            l.day == 1 || l.day == 15 -> AccentMint
            else -> TextMuted
        }
        val bg = if (isToday) modifier.background(AccentGold).cornerRadius(12.dp) else modifier
        Column(bg, Alignment.CenterVertically, Alignment.CenterHorizontally) {
            T("${date.dayOfMonth}", 13, solar, bold = true)
            T(if (l.day == 1) "1/${l.month}" else "${l.day}", 9, lunar)
        }
    }
}

/** 6. Widget Đồng Hồ 2x2 - Nền tím than + Hai ô giờ/phút chữ trắng */
class ClockWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val isSun = d.dayOfWeek.value == 7
        val pkgName = LocalContext.current.packageName

        Column(
            card(0).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    GlanceModifier
                        .width(62.dp)
                        .height(62.dp)
                        .background(BgNavySurface)
                        .cornerRadius(16.dp),
                    Alignment.Center
                ) {
                    AndroidRemoteViews(
                        remoteViews = RemoteViews(pkgName, R.layout.widget_clock_hour)
                    )
                }
                Spacer(GlanceModifier.width(8.dp))
                Box(
                    GlanceModifier
                        .width(62.dp)
                        .height(62.dp)
                        .background(BgNavySurface)
                        .cornerRadius(16.dp),
                    Alignment.Center
                ) {
                    AndroidRemoteViews(
                        remoteViews = RemoteViews(pkgName, R.layout.widget_clock_minute)
                    )
                }
            }

            Spacer(GlanceModifier.height(7.dp))

            Box(GlanceModifier.width(124.dp).height(1.dp).background(DividerDark)) {}

            Spacer(GlanceModifier.height(5.dp))

            T(
                text = "${shortDay(d)}  |  ${d.dayOfMonth} tháng ${d.monthValue}",
                size = 12,
                color = if (isSun) AccentCoral else TextWhite,
                bold = true
            )

            Spacer(GlanceModifier.height(2.dp))

            T(
                text = "${l.day} / ${l.month} - ${LunarCalendar.canChiYear(l)}",
                size = 12,
                color = AccentGold,
                bold = true
            )

            Spacer(GlanceModifier.height(2.dp))

            T(
                text = if (isGood) "●  Hoàng đạo" else "●  Hắc đạo",
                size = 11,
                color = if (isGood) AccentMint else TextMuted,
                bold = isGood
            )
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
class ReceiverStrip : BaseReceiver() { override val glanceAppWidget = StripWidget() }
class ReceiverMonth : BaseReceiver() { override val glanceAppWidget = MonthWidget() }
class ReceiverClock : BaseReceiver() { override val glanceAppWidget = ClockWidget() }

suspend fun refreshAllWidgets(context: Context) =
    listOf(DayWidget(), TetWidget(), ThayWidget(), StripWidget(), MonthWidget(), ClockWidget()).forEach { it.refresh(context) }
