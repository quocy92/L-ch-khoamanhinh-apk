package com.licham.viet

import android.content.Context
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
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

/** 1. Widget Lịch Ngày - Hiển thị Năm Can Chi (Bính Ngọ) */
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
                T("${l.day}/${l.month} ÂL · ${LunarCalendar.canChiYear(l)}", 11, SoftRedText, bold = true)
            }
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

/** 3. Widget Đồng Hồ - Bóng đổ trên-phải + Lớp sau nằm từ giữa ô đồng hồ trễ xuống dưới */
class ThayWidget : LichWidget() {
    companion object {
        private val SIZE_2X2 = DpSize(120.dp, 110.dp)
        private val SIZE_4X2 = DpSize(250.dp, 110.dp)
    }

    override val sizeMode = SizeMode.Responsive(setOf(SIZE_2X2, SIZE_4X2))

    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val isSun = d.dayOfWeek.value == 7
        val isCompact = LocalSize.current.width < 210.dp
        val pkgName = LocalContext.current.packageName

        val tileSize = if (isCompact) 58.dp else 64.dp
        val gap = 8.dp
        val stripWidth = if (isCompact) 136.dp else 150.dp
        val padH = if (isCompact) 10.dp else 16.dp
        val padV = if (isCompact) 10.dp else 14.dp

        Row(
            card(0).padding(horizontal = padH, vertical = padV),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = if (isCompact) Alignment.CenterHorizontally else Alignment.Start
        ) {
            Column(
                modifier = if (isCompact) GlanceModifier.fillMaxSize() else GlanceModifier.defaultWeight().fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = if (isCompact) Alignment.CenterHorizontally else Alignment.Start
            ) {
                // Khối xếp lớp: Lớp sau cao bằng 1/2 ô đồng hồ, nằm từ giữa ô đồng hồ trễ xuống dưới
                Box(contentAlignment = Alignment.TopCenter) {
                    val dayLabel = if (d.dayOfWeek.value == 7) "Chủ Nhật" else "Thứ ${d.dayOfWeek.value + 1}"
                    val backTop = if (isCompact) 36.dp else 40.dp
                    val backHeight = if (isCompact) 38.dp else 44.dp
                    val backPadTop = if (isCompact) 18.dp else 20.dp

                    // LỚP DƯỚI: Thanh Thứ | Ngày - Tháng
                    Box(
                        GlanceModifier
                            .padding(top = backTop)
                            .width(stripWidth)
                            .height(backHeight)
                            .background(ImageProvider(R.drawable.bg_widget_3d))
                            .padding(top = backPadTop, end = 2.dp),
                        Alignment.Center
                    ) {
                        T(
                            text = "$dayLabel  |  %02d - %02d".format(d.dayOfMonth, d.monthValue),
                            size = if (isCompact) 11 else 12,
                            color = if (isSun) SoftRedText else Ink,
                            bold = true
                        )
                    }

                    // LỚP TRÊN: 2 ô giờ & phút 3D bóng đổ trên - phải đè chồng lên nửa trên của lớp sau
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            GlanceModifier
                                .width(tileSize)
                                .height(tileSize)
                                .background(ImageProvider(R.drawable.bg_widget_3d))
                                .padding(top = 2.dp, end = 2.dp),
                            Alignment.Center
                        ) {
                            AndroidRemoteViews(
                                remoteViews = RemoteViews(pkgName, R.layout.widget_clock_hour)
                            )
                        }
                        Spacer(GlanceModifier.width(gap))
                        Box(
                            GlanceModifier
                                .width(tileSize)
                                .height(tileSize)
                                .background(ImageProvider(R.drawable.bg_widget_3d))
                                .padding(top = 2.dp, end = 2.dp),
                            Alignment.Center
                        ) {
                            AndroidRemoteViews(
                                remoteViews = RemoteViews(pkgName, R.layout.widget_clock_minute)
                            )
                        }
                    }
                }

                Spacer(GlanceModifier.height(6.dp))

                // Hàng 3: Ngày / Tháng Âm - Năm Can Chi
                T(
                    text = "${l.day} / ${l.month} - ${LunarCalendar.canChiYear(l)}",
                    size = if (isCompact) 13 else 14,
                    color = SoftRedText,
                    bold = true
                )

                Spacer(GlanceModifier.height(2.dp))

                // Hàng 4: Can Chi ngày • Hoàng/Hắc đạo
                Row(verticalAlignment = Alignment.CenterVertically) {
                    T(
                        text = LunarCalendar.canChiDay(d),
                        size = if (isCompact) 11 else 12,
                        color = Gray
                    )
                    T(
                        text = "  •  ",
                        size = if (isCompact) 11 else 12,
                        color = Gray
                    )
                    T(
                        text = if (isGood) "Hoàng đạo" else "Hắc đạo",
                        size = if (isCompact) 11 else 12,
                        color = if (isGood) SoftGreenText else Gray,
                        bold = isGood
                    )
                }
            }

            if (!isCompact) {
                Spacer(GlanceModifier.width(8.dp))
                Thay(GlanceModifier.width(74.dp).height(112.dp))
            }
        }
    }
}

/** 4. Widget Ngày & Giờ (Strip 4x1 / 2x1) - Ô vuông ngày 3D viền đen bóng cứng */
class StripWidget : LichWidget() {
    override val sizeMode = SizeMode.Exact

    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val isSun = d.dayOfWeek.value == 7
        val isCompact = LocalSize.current.width < 210.dp

        val dayLabel = if (d.dayOfWeek.value == 7) "Chủ Nhật" else "Thứ ${d.dayOfWeek.value + 1}"

        Row(
            card(0).padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ô vuông ngày 3D nổi khối bên trái
            Column(
                GlanceModifier
                    .width(if (isCompact) 50.dp else 58.dp)
                    .height(if (isCompact) 50.dp else 58.dp)
                    .background(ImageProvider(R.drawable.bg_widget_3d))
                    .padding(end = 2.dp, bottom = 2.dp),
                Alignment.CenterVertically,
                Alignment.CenterHorizontally
            ) {
                T("${d.dayOfMonth}", if (isCompact) 20 else 22, if (isSun) SoftRedText else Ink, bold = true)
                T("T.${d.monthValue}", if (isCompact) 10 else 11, Gray, bold = true)
            }

            Spacer(GlanceModifier.width(if (isCompact) 8.dp else 12.dp))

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

            if (!isCompact) {
                Spacer(GlanceModifier.width(8.dp))
                Thay(GlanceModifier.width(44.dp).height(64.dp))
            }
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
