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

/** 1. Widget Lịch Ngày 2x2 - Thẻ 3D ở giữa + Tháng & Hoàng/Hắc đạo trên + Âm lịch/Năm dưới (Hình 3) */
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
            Row(
                GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                T("Tháng ${d.monthValue}", 13, SoftRedText, bold = true)
                Spacer(GlanceModifier.width(10.dp))
                T(
                    text = if (isGood) "●  Hoàng đạo" else "●  Hắc đạo",
                    size = 11,
                    color = if (isGood) SoftGreenText else Gray,
                    bold = isGood
                )
            }

            Spacer(GlanceModifier.defaultWeight())

            Column(
                GlanceModifier
                    .width(96.dp)
                    .height(104.dp)
                    .background(ImageProvider(R.drawable.bg_widget_3d))
                    .padding(top = 3.dp, end = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                T("${d.dayOfMonth}", 46, if (isSun) SoftRedText else Ink, bold = true)
                T(titleDay(d).uppercase(), 12, Gray, bold = true)
            }

            Spacer(GlanceModifier.defaultWeight())

            T(
                text = "${l.day}/${l.month} - ${LunarCalendar.canChiYear(l)}",
                size = 13,
                color = SoftRedText,
                bold = true
            )
        }
    }
}

/** 2. Widget Sự Kiện - Hiển thị 3 sự kiện sắp tới */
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
                    Row(
                        GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight()
                            .background(if (item.daysLeft == 0L) SoftRedBg else BgPorcelain)
                            .cornerRadius(12.dp)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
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
                        Spacer(GlanceModifier.height(6.dp))
                    }
                }
            }
        }
    }
}

/** 3. Widget Lịch 4x2 - Thẻ dọc 3D bên trái + Lưới lịch tháng mini bên phải (Hình 1) */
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
            // Cột trái: Thẻ dọc 3D viền đen bóng cứng
            Column(
                GlanceModifier
                    .width(96.dp)
                    .fillMaxHeight()
                    .background(ImageProvider(R.drawable.bg_widget_3d))
                    .padding(top = 4.dp, end = 4.dp, start = 6.dp, bottom = 6.dp),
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

            // Cột phải: Nhãn Tháng viền mảnh + Lưới lịch tuần & ngày
            Column(
                GlanceModifier.defaultWeight().fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    GlanceModifier
                        .background(ImageProvider(R.drawable.bg_pill_thin))
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                    Alignment.Center
                ) {
                    T("Tháng ${d.monthValue}", 12, SoftRedText, bold = true)
                }

                Spacer(GlanceModifier.height(6.dp))

                // Tiêu đề cột: 2 3 4 5 6 7 CN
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

                // Lưới các ngày trong tháng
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
                                                .background(Ink)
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

/** 4. Widget Ngày & Giờ (Strip 4x1 / 2x1) - Ô vuông ngày 3D (Hình 2) */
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
                    .width(if (isCompact) 50.dp else 58.dp)
                    .height(if (isCompact) 50.dp else 58.dp)
                    .background(ImageProvider(R.drawable.bg_widget_3d))
                    .padding(top = 3.dp, end = 3.dp),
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

/** 5. Widget Lịch Tháng - Không hình ông đồ */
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
                    color = if (isGood) SoftGreenText else SoftRedText,
                    bold = true,
                    modifier = GlanceModifier
                        .background(if (isGood) SoftGreenBg else SoftRedBg)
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

/** 6. Widget Đồng Hồ 2x2 - 2 ô đồng hồ 3D + Đường kẻ ngang + Thứ | Ngày + Âm lịch + Hoàng/Hắc đạo (Hình 4) */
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
            // 2 ô giờ & phút 3D bóng đổ trên - phải
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    GlanceModifier
                        .width(62.dp)
                        .height(62.dp)
                        .background(ImageProvider(R.drawable.bg_widget_3d))
                        .padding(top = 3.dp, end = 3.dp),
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
                        .background(ImageProvider(R.drawable.bg_widget_3d))
                        .padding(top = 3.dp, end = 3.dp),
                    Alignment.Center
                ) {
                    AndroidRemoteViews(
                        remoteViews = RemoteViews(pkgName, R.layout.widget_clock_minute)
                    )
                }
            }

            Spacer(GlanceModifier.height(7.dp))

            // Đường kẻ ngang đen mảnh
            Box(GlanceModifier.width(128.dp).height(1.2.dp).background(Ink)) {}

            Spacer(GlanceModifier.height(5.dp))

            // Thứ | Ngày tháng Dương lịch
            T(
                text = "${shortDay(d)}  |  ${d.dayOfMonth} tháng ${d.monthValue}",
                size = 12,
                color = if (isSun) SoftRedText else Ink,
                bold = true
            )

            Spacer(GlanceModifier.height(2.dp))

            // Ngày / Tháng Âm - Năm Can Chi
            T(
                text = "${l.day} / ${l.month} - ${LunarCalendar.canChiYear(l)}",
                size = 12,
                color = SoftRedText,
                bold = true
            )

            Spacer(GlanceModifier.height(2.dp))

            // Hoàng đạo / Hắc đạo
            T(
                text = if (isGood) "•  Hoàng đạo" else "•  Hắc đạo",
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
