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

private val BgCard = Color(0xFFFFFFFF)
private val BgPorcelain = Color(0xFFF4F5F7)
private val NavyBlock = Color(0xFF1E2235)
private val SoftRedText = Color(0xFF991B1B)
private val SoftGreenText = Color(0xFF15803D)
private val Ink = Color(0xFF111827)
private val Gray = Color(0xFF6B7280)

data class WidgetEventItem(val name: String, val date: LocalDate, val daysLeft: Long)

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

/** 1. Widget Lịch Ngày 2x2 - Thứ | Tháng trên + Số ngày lớn giữa + Hoàng/Hắc đạo & Âm lịch dưới (Ảnh 2 dưới) */
class DayWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val isSun = d.dayOfWeek.value == 7

        Column(
            card(0).padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                T(shortDay(d), 12, if (isSun) SoftRedText else Ink, bold = true)
                T("  |  ", 12, Gray)
                T("Tháng ${d.monthValue}", 12, SoftRedText, bold = true)
            }

            Column(
                GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                T("${d.dayOfMonth}", 54, if (isSun) SoftRedText else Ink, bold = true)
            }

            T(
                text = if (isGood) "•  Hoàng đạo" else "•  Hắc đạo",
                size = 11,
                color = if (isGood) SoftGreenText else Gray,
                bold = isGood
            )

            Spacer(GlanceModifier.height(4.dp))

            T(
                text = "${l.day}/${l.month} - ${LunarCalendar.canChiYear(l)}",
                size = 12,
                color = SoftRedText,
                bold = true
            )
        }
    }
}

/** 2. Widget Sự Kiện - 3 thẻ sự kiện sắp tới */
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

/** 3. Widget Lịch 4x2 - Thẻ dọc viền đen bên trái + Lưới lịch tháng có gạch ngang đen bên phải (Ảnh 2 giữa) */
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
            // Cột trái: Thẻ dọc trắng viền đen mảnh
            Column(
                GlanceModifier
                    .width(96.dp)
                    .fillMaxHeight()
                    .background(ImageProvider(R.drawable.bg_box_outline))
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

            // Cột phải: Tiêu đề Tháng + Lưới lịch tuần & ngày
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

/** 4. Widget Ngày & Giờ (Strip 4x1) - Ô vuông viền đen bên trái + Thông tin bên phải (Ảnh 2 trên) */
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
                    .background(ImageProvider(R.drawable.bg_box_outline)),
                Alignment.CenterVertically,
                Alignment.CenterHorizontally
            ) {
                T("${d.dayOfMonth}", if (isCompact) 20 else 22, if (isSun) SoftRedText else Ink, bold = true)
                T("T.${d.monthValue}", if (isCompact) 10 else 11, Gray, bold = true)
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

/** 5. Widget Lịch Tháng - Nền trắng + Ô ngày hôm nay tím than */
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
            !inMonth -> Color(0xFFD1D5DB)
            isToday -> Color.White
            sunday -> SoftRedText
            else -> Ink
        }
        val lunar = when {
            !inMonth -> Color(0xFFD1D5DB)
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

/** 6. Widget Đồng Hồ 2x2 - Nền trong suốt + 2 ô đồng hồ viền đen trên + Viên thuốc Thứ | Ngày dưới (Ảnh 1) */
class ClockWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val isSun = d.dayOfWeek.value == 7
        val pkgName = LocalContext.current.packageName

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(Color.Transparent)
                .clickable(actionStartActivity<MainActivity>(actionParametersOf(OPEN_TAB_KEY to 0)))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hàng trên: 2 ô vuông trắng viền đen mảnh chứa Giờ & Phút (64 + 8 + 64 = 136dp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    GlanceModifier
                        .width(64.dp)
                        .height(64.dp)
                        .background(ImageProvider(R.drawable.bg_box_outline)),
                    Alignment.Center
                ) {
                    AndroidRemoteViews(
                        remoteViews = RemoteViews(pkgName, R.layout.widget_clock_hour)
                    )
                }
                Spacer(GlanceModifier.width(8.dp))
                Box(
                    GlanceModifier
                        .width(64.dp)
                        .height(64.dp)
                        .background(ImageProvider(R.drawable.bg_box_outline)),
                    Alignment.Center
                ) {
                    AndroidRemoteViews(
                        remoteViews = RemoteViews(pkgName, R.layout.widget_clock_minute)
                    )
                }
            }

            Spacer(GlanceModifier.height(7.dp))

            // Hàng dưới: Viên thuốc trắng viền đen mảnh Thứ 4 | 30 tháng 12 thẳng mép với 2 ô trên
            Box(
                GlanceModifier
                    .width(136.dp)
                    .background(ImageProvider(R.drawable.bg_pill_outline))
                    .padding(vertical = 4.dp, horizontal = 10.dp),
                Alignment.Center
            ) {
                T(
                    text = "${shortDay(d)}  |  ${d.dayOfMonth} tháng ${d.monthValue}",
                    size = 11,
                    color = if (isSun) SoftRedText else Ink,
                    bold = true
                )
            }
        }
    }
}

/** 7. Widget Đồng Hồ 2x1 - Thẻ trắng bo tròn + Giờ 18:18 lớn + Thứ | Ngày tháng dưới (Ảnh 2) */
class ClockMiniWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val isSun = d.dayOfWeek.value == 7
        val pkgName = LocalContext.current.packageName

        Column(
            modifier = card(0).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AndroidRemoteViews(
                remoteViews = RemoteViews(pkgName, R.layout.widget_clock_full)
            )
            T(
                text = "${shortDay(d)}  |  ${d.dayOfMonth} tháng ${d.monthValue}",
                size = 11,
                color = if (isSun) SoftRedText else Gray
            )
        }
    }
}
/** 8. Mẫu 1: Đồng Hồ Tết Đỏ Hoàng Kim (2x2) */
class ClockTetWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val pkgName = LocalContext.current.packageName

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(R.drawable.bg_tet_gold))
                .clickable(actionStartActivity<MainActivity>(actionParametersOf(OPEN_TAB_KEY to 0)))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            T("${shortDay(d)} · ${d.dayOfMonth}/${d.monthValue}", 12, Color(0xFFFFF8E7), bold = true)
            Spacer(GlanceModifier.height(4.dp))
            AndroidRemoteViews(remoteViews = RemoteViews(pkgName, R.layout.widget_clock_gold))
            Spacer(GlanceModifier.height(6.dp))
            Box(GlanceModifier.width(100.dp).height(1.dp).background(Color(0x55FCD34D))) {}
            Spacer(GlanceModifier.height(6.dp))
            T("${l.day}/${l.month} ÂL · ${LunarCalendar.canChiYear(l)}", 11, Color(0xFFFCD34D), bold = true)
            T(if (isGood) "● Hoàng đạo" else "● Hắc đạo", 10, if (isGood) Color(0xFF6EE7B7) else Color(0xFFE5E7EB))
        }
    }
}

/** 9. Mẫu 2: Đồng Hồ Kính Mờ Tối Giản (Glassmorphism 2x2) */
class ClockGlassWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val pkgName = LocalContext.current.packageName

        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(R.drawable.bg_glass_dark))
                .clickable(actionStartActivity<MainActivity>(actionParametersOf(OPEN_TAB_KEY to 0)))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Bên trái: Đồng hồ dọc 2 tầng
            Column(
                GlanceModifier.width(56.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AndroidRemoteViews(remoteViews = RemoteViews(pkgName, R.layout.widget_clock_white_hour))
                AndroidRemoteViews(remoteViews = RemoteViews(pkgName, R.layout.widget_clock_white_min))
            }

            Spacer(GlanceModifier.width(10.dp))
            Box(GlanceModifier.width(1.dp).height(76.dp).background(Color(0x44FFFFFF))) {}
            Spacer(GlanceModifier.width(10.dp))

            // Bên phải: Thông tin lịch dọc
            Column(GlanceModifier.defaultWeight()) {
                T(shortDay(d), 13, Color.White, bold = true)
                T("${d.dayOfMonth} Thg ${d.monthValue}", 12, Color(0xFFE5E7EB))
                Spacer(GlanceModifier.height(4.dp))
                T("${l.day}/${l.month} ÂL", 12, Color(0xFFFCD34D), bold = true)
                T(
                    text = if (isGood) "Hoàng đạo" else "Hắc đạo",
                    size = 11,
                    color = if (isGood) Color(0xFF6EE7B7) else Color(0xFF9CA3AF),
                    bold = isGood
                )
            }
        }
    }
}

/** 10. Mẫu 3: Đồng Hồ Tờ Lịch Xé Truyền Thống (2x2) */
class ClockBlocWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val pkgName = LocalContext.current.packageName

        Column(card(0)) {
            // Gáy lịch đỏ son trên cùng
            Box(
                GlanceModifier
                    .fillMaxWidth()
                    .background(Color(0xFFB91C1C))
                    .padding(vertical = 6.dp),
                Alignment.Center
            ) {
                T("THÁNG ${d.monthValue} · ${LunarCalendar.canChiYear(l).uppercase()}", 11, Color.White, bold = true)
            }

            // Thân tờ lịch giấy dó
            Column(
                GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .background(Color(0xFFFAF9F6))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AndroidRemoteViews(remoteViews = RemoteViews(pkgName, R.layout.widget_clock_full))
                Spacer(GlanceModifier.height(4.dp))
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    T("Dương: ${d.dayOfMonth}/${d.monthValue}", 11, Ink, bold = true, modifier = GlanceModifier.defaultWeight())
                    T("Âm: ${l.day}/${l.month}", 11, SoftRedText, bold = true)
                }
            }
        }
    }
}

/** 11. Mẫu 4: Đồng Hồ Viên Thuốc Ngang (Pill Bar 4x1) */
class ClockPillWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val pkgName = LocalContext.current.packageName

        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(R.drawable.bg_pill_bar))
                .clickable(actionStartActivity<MainActivity>(actionParametersOf(OPEN_TAB_KEY to 0)))
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(GlanceModifier.width(105.dp), Alignment.CenterStart) {
                AndroidRemoteViews(remoteViews = RemoteViews(pkgName, R.layout.widget_clock_full))
            }

            Box(GlanceModifier.width(1.5.dp).height(30.dp).background(Ink)) {}
            Spacer(GlanceModifier.width(14.dp))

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
        }
    }
}

/** 12. Mẫu 5: Đồng Hồ Giờ Hoàng Đạo (2x2) */
class ClockGoodHourWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val isGoodDay = LunarCalendar.isGoodDay(d)
        val pkgName = LocalContext.current.packageName

        Column(
            modifier = card(0).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            T("${shortDay(d)} · ${d.dayOfMonth}/${d.monthValue}", 11, Gray, bold = true)
            AndroidRemoteViews(remoteViews = RemoteViews(pkgName, R.layout.widget_clock_full))
            Spacer(GlanceModifier.height(4.dp))

            // Nhãn Can Chi giờ hiện tại
            Box(
                GlanceModifier
                    .fillMaxWidth()
                    .background(if (isGoodDay) Color(0xFFDCFCE7) else BgPorcelain)
                    .cornerRadius(10.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                Alignment.Center
            ) {
                T(
                    text = LunarCalendar.hourText(d, hour),
                    size = 11,
                    color = if (isGoodDay) SoftGreenText else Ink,
                    bold = true
                )
            }
            Spacer(GlanceModifier.height(3.dp))
            T("Giờ tốt: ${LunarCalendar.goodHourNames(d)}", 10, Gray, lines = 1)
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
class ReceiverClockMini : BaseReceiver() { override val glanceAppWidget = ClockMiniWidget() }
class ReceiverClockTet : BaseReceiver() { override val glanceAppWidget = ClockTetWidget() }
class ReceiverClockGlass : BaseReceiver() { override val glanceAppWidget = ClockGlassWidget() }
class ReceiverClockBloc : BaseReceiver() { override val glanceAppWidget = ClockBlocWidget() }
class ReceiverClockPill : BaseReceiver() { override val glanceAppWidget = ClockPillWidget() }
class ReceiverClockGoodHour : BaseReceiver() { override val glanceAppWidget = ClockGoodHourWidget() }

suspend fun refreshAllWidgets(context: Context) = listOf(
    DayWidget(), TetWidget(), ThayWidget(), StripWidget(), MonthWidget(),
    ClockWidget(), ClockMiniWidget(), ClockTetWidget(), ClockGlassWidget(),
    ClockBlocWidget(), ClockPillWidget(), ClockGoodHourWidget()
).forEach { it.refresh(context) }
