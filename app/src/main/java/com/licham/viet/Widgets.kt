package com.licham.viet

import android.content.Context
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

/** 1. Widget Lịch Ngày */
class DayWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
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
                Thay(GlanceModifier.width(52.dp).height(84.dp))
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

/** 2. Widget Sự Kiện - Hiển thị 3 sự kiện sắp tới (tối giản không tiêu đề) */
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

/** 3. Widget Thầy Dặn - Đồng hồ dọc bên trái + Lịch Âm/Dương & Lời thầy dặn ở giữa + Ông đồ bên phải */
class ThayWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val isSun = d.dayOfWeek.value == 7

        Row(
            card(0).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Cột trái: Đồng hồ dọc 2 tầng (Giờ / Phút)
            Column(
                GlanceModifier.width(68.dp).fillMaxHeight(),
                Alignment.CenterVertically,
                Alignment.CenterHorizontally
            ) {
                T("%02d".format(hour), 36, Ink, bold = true)
                T("%02d".format(minute), 36, Ink, bold = true)
            }

            Spacer(GlanceModifier.width(12.dp))

            // Cột giữa: Ngày Dương lịch, Âm lịch - Can Chi, Hoàng/Hắc đạo & Lời thầy dặn
            Column(
                GlanceModifier.defaultWeight().fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                T(
                    text = "${shortDay(d)}, ${d.dayOfMonth} Tháng ${d.monthValue}",
                    size = 15,
                    color = if (isSun) SoftRedText else Ink,
                    bold = true
                )
                Spacer(GlanceModifier.height(3.dp))
                T(
                    text = "ÂL ${l.day}/${l.month} - ${LunarCalendar.canChiDay(d)}",
                    size = 12,
                    color = SoftRedText,
                    bold = true
                )
                Spacer(GlanceModifier.height(2.dp))
                T(
                    text = if (isGood) "Hoàng đạo" else "Hắc đạo",
                    size = 12,
                    color = if (isGood) SoftGreenText else Gray,
                    bold = isGood
                )
                Spacer(GlanceModifier.defaultWeight())
                T(
                    text = LunarCalendar.advice(d),
                    size = 12,
                    color = Ink,
                    lines = 2
                )
            }

            Spacer(GlanceModifier.width(8.dp))

            // Cột phải: Hình ông đồ rõ nét
            Thay(GlanceModifier.width(66.dp).height(106.dp))
        }
    }
}

/** 4. Widget Ngày & Giờ (Strip) - Ô vuông hồng phấn bên trái + Thứ/Âm lịch/Can Chi ở giữa + Ông đồ bên phải */
class StripWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val isSun = d.dayOfWeek.value == 7

        Row(
            card(0).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ô vuông hồng phấn bên trái: Ngày dương lịch & Tháng
            Column(
                GlanceModifier
                    .width(56.dp)
                    .height(56.dp)
                    .background(SoftRedBg)
                    .cornerRadius(16.dp),
                Alignment.CenterVertically,
                Alignment.CenterHorizontally
            ) {
                T("${d.dayOfMonth}", 22, if (isSun) SoftRedText else Ink, bold = true)
                T("T.${d.monthValue}", 11, Gray, bold = true)
            }

            Spacer(GlanceModifier.width(12.dp))

            // Cột giữa: Thứ, Ngày Âm lịch + Can Chi ngày & Hoàng/Hắc đạo
            Column(
                GlanceModifier.defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                T(
                    text = "${shortDay(d)}, ${l.day}/${l.month} ÂL",
                    size = 15,
                    color = SoftRedText,
                    bold = true
                )
                Spacer(GlanceModifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T(
                        text = LunarCalendar.canChiDay(d),
                        size = 13,
                        color = SoftRedText,
                        bold = true
                    )
                    Spacer(GlanceModifier.width(14.dp))
                    T(
                        text = if (isGood) "Hoàng đạo" else "Hắc đạo",
                        size = 13,
                        color = if (isGood) SoftGreenText else Gray,
                        bold = isGood
                    )
                }
            }

            Spacer(GlanceModifier.width(8.dp))

            // Cột phải: Hình ông đồ rõ nét
            Thay(GlanceModifier.width(44.dp).height(64.dp))
        }
    }
}

/** 5. Widget Lịch Tháng */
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
                Thay(GlanceModifier.width(46.dp).height(72.dp))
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

class ReceiverDay : GlanceAppWidgetReceiver() { override val glanceAppWidget = DayWidget() }
class ReceiverTet : GlanceAppWidgetReceiver() { override val glanceAppWidget = TetWidget() }
class ReceiverThay : GlanceAppWidgetReceiver() { override val glanceAppWidget = ThayWidget() }
class ReceiverStrip : GlanceAppWidgetReceiver() { override val glanceAppWidget = StripWidget() }
class ReceiverMonth : GlanceAppWidgetReceiver() { override val glanceAppWidget = MonthWidget() }

suspend fun refreshAllWidgets(context: Context) =
    listOf(DayWidget(), TetWidget(), ThayWidget(), StripWidget(), MonthWidget()).forEach { it.refresh(context) }
