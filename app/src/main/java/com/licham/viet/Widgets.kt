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

// Nền widget Trắng tinh + Các khối nhấn màu Tím than chữ Trắng sáng
private val BgCard = Color(0xFFFFFFFF)           // Nền widget trắng tinh
private val BgPorcelain = Color(0xFFF4F5F7)      // Nền thẻ sự kiện phụ xám sáng
private val NavyBlock = Color(0xFF1E2235)        // Khối nhấn Tím than thay cho phần hồng nhạt
private val NavyTextLight = Color(0xFFFFFFFF)    // Chữ trắng sáng trên nền tím than
private val NavyTextMuted = Color(0xFFCBD5E1)    // Chữ phụ sáng bạc trên nền tím than
private val NavyTextGold = Color(0xFFFCD34D)     // Chữ nhấn vàng ấm trên nền tím than
private val NavyTextMint = Color(0xFF6EE7B7)     // Chữ Hoàng đạo xanh ngọc sáng trên nền tím than

private val SoftRedText = Color(0xFF991B1B)      // Chữ nhấn đỏ trầm trên nền trắng
private val SoftGreenText = Color(0xFF15803D)    // Chữ Hoàng đạo trên nền trắng
private val DividerLine = Color(0xFFE5E7EB)
private val Ink = Color(0xFF111827)
private val Gray = Color(0xFF6B7280)
private val Faint = Color(0xFFD1D5DB)

data class WidgetEventItem(val name: String, val date: LocalDate, val daysLeft: Long)

private fun titleDay(d: LocalDate) = if (d.dayOfWeek.value == 7) "Chủ Nhật"
else "Thứ " + listOf("Hai", "Ba", "Tư", "Năm", "Sáu", "Bảy")[d.dayOfWeek.value - 1]

private fun shortDay(d: LocalDate) = if (d.dayOfWeek.value == 7) "CN"
else "Thứ ${d.dayOfWeek.value + 1}"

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

/** 1. Widget Lịch Ngày 2x2 - Nền trắng + Nhãn Pill Tím than chữ trắng */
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
                T("THÁNG ${d.monthValue}", 11, SoftRedText, bold = true, modifier = GlanceModifier.defaultWeight())
                T(
                    text = if (isGood) "● Hoàng đạo" else "● Hắc đạo",
                    size = 11,
                    color = if (isGood) SoftGreenText else Gray,
                    bold = isGood
                )
            }

            Column(
                GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                T("${d.dayOfMonth}", 52, if (isSun) SoftRedText else Ink, bold = true)
                T(titleDay(d), 14, if (isSun) SoftRedText else Gray, bold = true)
            }

            Box(
                GlanceModifier
                    .fillMaxWidth()
                    .background(NavyBlock)
                    .cornerRadius(12.dp)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                Alignment.Center
            ) {
                T("${l.day}/${l.month} ÂL · ${LunarCalendar.canChiYear(l)}", 11, NavyTextLight, bold = true)
            }
        }
    }
}

/** 2. Widget Sự Kiện - Nền trắng + Sự kiện hôm nay màu Tím than chữ trắng */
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
                            T(item.name, 13, if (isTodayEvent) NavyTextLight else Ink, bold = true)
                            T(
                                "%02d/%02d · ${l.day}/${l.month} ÂL".format(item.date.dayOfMonth, item.date.monthValue),
                                11, if (isTodayEvent) NavyTextMuted else Gray
                            )
                        }
                        T(
                            text = when (item.daysLeft) {
                                0L -> "Hôm nay"
                                1L -> "Ngày mai"
                                else -> "Còn ${item.daysLeft}d"
                            },
                            size = 11,
                            color = if (isTodayEvent) NavyTextGold else if (item.daysLeft <= 3L) SoftRedText else SoftGreenText,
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

/** 3. Widget Lịch 4x2 - Nền trắng + Thẻ dọc Tím than chữ trắng bên trái + Lưới lịch tháng bên phải */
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
            // Cột trái: Thẻ dọc Tím than chữ trắng sáng
            Column(
                GlanceModifier
                    .width(96.dp)
                    .fillMaxHeight()
                    .background(NavyBlock)
                    .cornerRadius(18.dp)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                T(shortDay(d), 12, NavyTextMuted, bold = true)
                T("${d.dayOfMonth}", 42, if (isSun) NavyTextGold else NavyTextLight, bold = true)
                T("${l.day}/${l.month} ÂL", 12, NavyTextLight, bold = true)
                Spacer(GlanceModifier.height(2.dp))
                T(
                    text = if (isGood) "● Hoàng đạo" else "● Hắc đạo",
                    size = 10,
                    color = if (isGood) NavyTextMint else NavyTextMuted,
                    bold = isGood
                )
            }

            Spacer(GlanceModifier.width(14.dp))

            // Cột phải: Tiêu đề tháng + Lưới lịch tháng trên nền trắng
            Column(
                GlanceModifier.defaultWeight().fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                T("Tháng ${d.monthValue}", 13, SoftRedText, bold = true)

                Spacer(GlanceModifier.height(6.dp))

                Row(GlanceModifier.fillMaxWidth()) {
                    listOf("2", "3", "4", "5", "6", "7", "CN").forEachIndexed { idx, label ->
                        Box(GlanceModifier.defaultWeight(), Alignment.Center) {
                            T(label, 11, if (idx == 6) SoftRedText else Gray, bold = true)
                        }
                    }
                }

                Spacer(GlanceModifier.height(3.dp))
                Box(GlanceModifier.fillMaxWidth().height(1.dp).background(DividerLine)) {}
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
                                                .cornerRadius(6.dp),
                                            Alignment.Center
                                        ) {
                                            T("${cellDate.dayOfMonth}", 11, NavyTextLight, bold = true)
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

/** 4. Widget Ngày & Giờ (Strip 4x1 / 2x1) - Nền trắng + Ô vuông ngày Tím than chữ trắng */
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
                    .background(NavyBlock)
                    .cornerRadius(16.dp),
                Alignment.CenterVertically,
                Alignment.CenterHorizontally
            ) {
                T("${d.dayOfMonth}", if (isCompact) 20 else 22, if (isSun) NavyTextGold else NavyTextLight, bold = true)
                T("T.${d.monthValue}", if (isCompact) 10 else 11, NavyTextMuted, bold = true)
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
                    color = SoftRedText,
                    bold = true
                )
                Spacer(GlanceModifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T(
                        text = LunarCalendar.canChiDay(d),
                        size = if (isCompact) 11 else 13,
                        color = Gray
                    )
                    T(
                        text = "  •  ",
                        size = if (isCompact) 11 else 13,
                        color = Gray
                    )
                    T(
                        text = if (isGood) "Hoàng đạo" else "Hắc đạo",
                        size = if (isCompact) 11 else 13,
                        color = if (isGood) SoftGreenText else Gray,
                        bold = isGood
                    )
                }
            }
        }
    }
}

/** 5. Widget Lịch Tháng - Nền trắng + Ô ngày hôm nay & nhãn Hoàng đạo Tím than chữ trắng */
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
                    T("Tháng ${d.monthValue}, ${d.year}", 20, Ink, bold = true)
                    T("Tháng ${a.month} – ${b.month} âm · ${LunarCalendar.canChiYear(l)}", 12, Gray)
                }
                T(
                    text = if (isGood) "Hoàng đạo" else "Hắc đạo",
                    size = 11,
                    color = if (isGood) NavyTextMint else NavyTextLight,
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
            Box(GlanceModifier.fillMaxWidth().height(1.dp).background(DividerLine)) {}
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
            !inMonth -> Faint
            isToday -> NavyTextLight
            sunday -> SoftRedText
            else -> Ink
        }
        val lunar = when {
            !inMonth -> Faint
            isToday -> NavyTextGold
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

/** 6. Widget Đồng Hồ 2x2 - Nền trắng + Hai ô giờ/phút màu Tím than chữ trắng */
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
                        .background(NavyBlock)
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
                        .background(NavyBlock)
                        .cornerRadius(16.dp),
                    Alignment.Center
                ) {
                    AndroidRemoteViews(
                        remoteViews = RemoteViews(pkgName, R.layout.widget_clock_minute)
                    )
                }
            }

            Spacer(GlanceModifier.height(7.dp))

            Box(GlanceModifier.width(124.dp).height(1.dp).background(DividerLine)) {}

            Spacer(GlanceModifier.height(5.dp))

            T(
                text = "${shortDay(d)}  |  ${d.dayOfMonth} tháng ${d.monthValue}",
                size = 12,
                color = if (isSun) SoftRedText else Ink,
                bold = true
            )

            Spacer(GlanceModifier.height(2.dp))

            T(
                text = "${l.day} / ${l.month} - ${LunarCalendar.canChiYear(l)}",
                size = 12,
                color = SoftRedText,
                bold = true
            )

            Spacer(GlanceModifier.height(2.dp))

            T(
                text = if (isGood) "●  Hoàng đạo" else "●  Hắc đạo",
                size = 11,
                color = if (isGood) SoftGreenText else Gray,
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
