package com.licham.viet

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.time.LocalDate
import java.time.LocalDateTime

private val TICK = longPreferencesKey("tick")
val OPEN_TAB_KEY = ActionParameters.Key<Int>("open_tab")

private val BgCard = Color(0xFFFFFFFF)
private val BgGlass = Color(0x24FFFFFF)
private val BgGlassChip = Color(0x18FFFFFF)
private val BgPorcelain = Color(0xFFF4F5F7)
private val NavyBlock = Color(0xFF1E2235)
private val SoftRedText = Color(0xFF991B1B)
private val SoftGreenText = Color(0xFF15803D)
private val Ink = Color(0xFF111827)
private val Gray = Color(0xFF6B7280)

data class WidgetEventItem(val name: String, val date: LocalDate, val daysLeft: Long)

private fun shortDay(d: LocalDate) = if (d.dayOfWeek.value == 7) "CN"
else "Thứ ${d.dayOfWeek.value + 1}"

private fun isGlassWidget(context: Context): Boolean =
    runCatching { Store(context).widgetStyle == 1 }.getOrDefault(false)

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

private fun card(context: Context, tabIndex: Int = 0): GlanceModifier {
    val glass = isGlassWidget(context)
    val mod = GlanceModifier
        .fillMaxSize()
        .let {
            if (glass) it.background(ImageProvider(R.drawable.bg_glance_glass_24))
            else it.background(BgCard)
        }
        .cornerRadius(24.dp)
    return mod.clickable(actionStartActivity<MainActivity>(actionParametersOf(OPEN_TAB_KEY to tabIndex)))
}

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

class DayWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val context = LocalContext.current
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val isSun = d.dayOfWeek.value == 7

        Column(
            modifier = card(context, 0).padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                T("Tháng ${d.monthValue}", 12, Ink, bold = true)
                Spacer(GlanceModifier.defaultWeight())
                T(
                    text = shortDay(d),
                    size = 12,
                    color = if (isSun) SoftRedText else Color(0xFFCC4E00),
                    bold = true
                )
            }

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

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                T("●", 11, if (isGood) SoftGreenText else Gray)
                Spacer(GlanceModifier.width(8.dp))
                T(
                    text = "${l.day} tháng ${l.month} - ÂL",
                    size = 13,
                    color = Color(0xFFCC4E00),
                    bold = true
                )
            }
        }
    }
}

class TetWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val context = LocalContext.current
        val glass = isGlassWidget(context)
        Column(card(context, 1).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (events.isEmpty()) {
                Box(GlanceModifier.fillMaxSize(), Alignment.Center) {
                    T("Chưa có sự kiện nào", 13, Gray)
                }
            } else {
                events.forEachIndexed { index, item ->
                    val l = LunarCalendar.toLunar(item.date)
                    val isTodayEvent = item.daysLeft == 0L
                    val rowBg = when {
                        isTodayEvent -> NavyBlock
                        glass -> BgGlassChip
                        else -> BgPorcelain
                    }
                    Row(
                        GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight()
                            .background(rowBg)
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
        val context = LocalContext.current
        val glass = isGlassWidget(context)
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val isSun = d.dayOfWeek.value == 7

        val first = d.withDayOfMonth(1)
        val start = first.minusDays(first.dayOfWeek.value - 1L)
        val lastDayOfMonth = first.plusMonths(1).minusDays(1)
        val totalCells = (first.dayOfWeek.value - 1) + lastDayOfMonth.dayOfMonth
        val weekRows = if (totalCells > 35) 6 else 5

        Row(
            card(context, 0).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val leftMod = GlanceModifier
                .width(96.dp)
                .fillMaxHeight()
                .let {
                    if (glass) it.background(ImageProvider(R.drawable.bg_glance_glass_24)).cornerRadius(24.dp)
                    else it.background(ImageProvider(R.drawable.bg_box_outline))
                }
                .padding(8.dp)

            Column(
                modifier = leftMod,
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
        val context = LocalContext.current
        val first = d.withDayOfMonth(1)
        val start = first.minusDays(first.dayOfWeek.value - 1L)
        val a = LunarCalendar.toLunar(first)
        val b = LunarCalendar.toLunar(first.plusMonths(1).minusDays(1))
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        Column(card(context, 0).padding(14.dp)) {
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

class ClockWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val context = LocalContext.current
        val glass = isGlassWidget(context)
        val isSun = d.dayOfWeek.value == 7
        val pkgName = context.packageName
        val compactDay = if (isSun) "CN" else "T${d.dayOfWeek.value + 1}"

        val boxMod = GlanceModifier.width(66.dp).height(66.dp).let {
            if (glass) it.background(ImageProvider(R.drawable.bg_glance_glass_24)).cornerRadius(24.dp)
            else it.background(ImageProvider(R.drawable.bg_box_outline))
        }
        val dateMod = GlanceModifier.width(140.dp).height(66.dp).let {
            if (glass) it.background(ImageProvider(R.drawable.bg_glance_glass_24)).cornerRadius(24.dp)
            else it.background(ImageProvider(R.drawable.bg_box_outline))
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(Color.Transparent)
                .clickable(actionStartActivity<MainActivity>(actionParametersOf(OPEN_TAB_KEY to 0)))
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(boxMod, Alignment.Center) {
                    AndroidRemoteViews(remoteViews = RemoteViews(pkgName, R.layout.widget_clock_hour))
                }
                Spacer(GlanceModifier.width(8.dp))
                Box(boxMod, Alignment.Center) {
                    AndroidRemoteViews(remoteViews = RemoteViews(pkgName, R.layout.widget_clock_minute))
                }
            }

            Spacer(GlanceModifier.height(8.dp))

            Column(
                modifier = dateMod.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                    T(text = compactDay, size = 15, color = if (isSun) SoftRedText else Ink, bold = true)
                }
                Row(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.Bottom) {
                    T(text = "${d.dayOfMonth}", size = 30, color = if (isSun) SoftRedText else Ink, bold = true)
                    Spacer(GlanceModifier.width(6.dp))
                    T(
                        text = "Thg ${d.monthValue}",
                        size = 12,
                        color = Ink,
                        bold = true,
                        modifier = GlanceModifier.padding(bottom = 4.dp)
                    )
                }
            }
        }
    }
}

class ClockPillWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int, minute: Int, events: List<WidgetEventItem>) {
        val context = LocalContext.current
        val glass = isGlassWidget(context)
        val l = LunarCalendar.toLunar(d)
        val isGood = LunarCalendar.isGoodDay(d)
        val pkgName = context.packageName

        val pillMod = GlanceModifier
            .fillMaxSize()
            .let {
                if (glass) it.background(ImageProvider(R.drawable.bg_glance_pill_glass)).cornerRadius(999.dp)
                else it.background(ImageProvider(R.drawable.bg_pill_bar))
            }
            .clickable(actionStartActivity<MainActivity>(actionParametersOf(OPEN_TAB_KEY to 0)))
            .padding(horizontal = 18.dp, vertical = 6.dp)

        Row(modifier = pillMod, verticalAlignment = Alignment.CenterVertically) {
            Box(GlanceModifier.width(105.dp), Alignment.CenterStart) {
                AndroidRemoteViews(remoteViews = RemoteViews(pkgName, R.layout.widget_clock_full))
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

suspend fun refreshAllWidgets(context: Context) {
    listOf(
        DayWidget(), TetWidget(), ThayWidget(), MonthWidget(),
        ClockWidget(), ClockPillWidget()
    ).forEach { it.refresh(context) }
    ReceiverWeather.updateAllWidgets(context)
    val qrManager = AppWidgetManager.getInstance(context)
    val qrIds = qrManager.getAppWidgetIds(ComponentName(context, ReceiverBankQr::class.java))
    qrIds.forEach { ReceiverBankQr.updateAppWidget(context, qrManager, it) }
}
