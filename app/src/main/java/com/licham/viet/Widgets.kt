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
    val bg = if (isGlassWidget(context)) BgGlass else BgCard
    return GlanceModifier
        .fillMaxSize()
        .background(bg)
        .cornerRadius(24.dp)
        .clickable(actionStartActivity<MainActivity>(actionParametersOf(OPEN_TAB_KEY to tabIndex)))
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
                    if (glass) it.background(BgGlassChip).cornerRadius(16.dp)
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
            if (glass) it.background(BgGlass).cornerRadius(16.dp)
            else it.background(ImageProvider(R.drawable.bg_box_outline))
        }
        val dateMod = GlanceModifier.width(140.dp).height(66.dp).let {
            if (glass) it.background(BgGlass).cornerRadius(16.dp)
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
                if (glass) it.background(BgGlass).cornerRadius(999.dp)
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
```[cite: 11]

### 2. `app/src/main/java/com/licham/viet/Painter.kt`

```kotlin
package com.licham.viet

import android.content.Context
import android.graphics.*
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

class Palette(val name: String, val head: Int, val deep: Int, val paper: Int)

val PALETTES = listOf(
    Palette("Đỏ son", 0xFFB91C1C.toInt(), 0xFF7F1D1D.toInt(), 0xFFFFFFFF.toInt()),
    Palette("Ngọc lục bảo", 0xFF15803D.toInt(), 0xFF14532D.toInt(), 0xFFFFFFFF.toInt()),
    Palette("Than chì", 0xFF1F2937.toInt(), 0xFF111827.toInt(), 0xFFFFFFFF.toInt()),
    Palette("Nâu trầm", 0xFF78350F.toInt(), 0xFF451A03.toInt(), 0xFFFAF8F5.toInt()),
    Palette("Xanh chàm", 0xFF1E3A8A.toInt(), 0xFF172554.toInt(), 0xFFFFFFFF.toInt()),
    Palette("Hồng đào", 0xFFBE185D.toInt(), 0xFF831843.toInt(), 0xFFFFFFFF.toInt()),
)
val TEMPLATES = listOf("Cổ điển", "Âm lịch lớn")
val ZODIAC = "Tý Sửu Dần Mão Thìn Tỵ Ngọ Mùi Thân Dậu Tuất Hợi".split(" ")
val ZODIAC_ART = intArrayOf(
    R.drawable.giap_0, R.drawable.giap_1, R.drawable.giap_2, R.drawable.giap_3,
    R.drawable.giap_4, R.drawable.giap_5, R.drawable.giap_6, R.drawable.giap_7,
    R.drawable.giap_8, R.drawable.giap_9, R.drawable.giap_10, R.drawable.giap_11
)

private val QUOTES = listOf(
    "Thất bại là mẹ thành công.", "Chị ngã em nâng.", "Có công mài sắt, có ngày nên kim.",
    "Ăn quả nhớ kẻ trồng cây.", "Một cây làm chẳng nên non.", "Đi một ngày đàng, học một sàng khôn.",
    "Lá lành đùm lá rách.", "Uống nước nhớ nguồn.", "Kiến tha lâu cũng đầy tổ.", "Học thầy không tày học bạn."
)
private const val GOLD = 0xFFE9C46A.toInt()
private const val INK = 0xFF111827.toInt()
private const val MUTED = 0xFF6B7280.toInt()
private const val BORDER_GRAY = 0xFFE5E7EB.toInt()

fun weekday(d: LocalDate) = if (d.dayOfWeek.value == 7) "CHỦ NHẬT"
else listOf("HAI", "BA", "TƯ", "NĂM", "SÁU", "BẢY")[d.dayOfWeek.value - 1].let { "THỨ $it" }

/** Vẽ tờ lịch phong cách hiện đại phẳng & hình nền khoá. */
object Painter {
    private fun paint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun Canvas.text(
        s: String, x: Float, y: Float, size: Float, color: Int,
        maxW: Float = 10000f, bold: Boolean = false, shadow: Boolean = false,
        spacing: Float = 0f
    ) {
        val p = paint(color).apply {
            textSize = size
            textAlign = Paint.Align.CENTER
            letterSpacing = spacing
            typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
        if (shadow) p.setShadowLayer(size * 0.12f, 0f, size * 0.04f, 0xCC000000.toInt())
        val width = p.measureText(s)
        if (width > maxW) p.textSize = size * maxW / width
        drawText(s, x, y, p)
    }

    private fun drawBlossom(c: Canvas, cx: Float, cy: Float, radius: Float, petalColor: Int) {
        val p = paint(petalColor)
        for (i in 0 until 5) {
            val angle = Math.toRadians((i * 72 - 90).toDouble())
            val px = cx + (cos(angle) * radius * 0.85).toFloat()
            val py = cy + (sin(angle) * radius * 0.85).toFloat()
            c.drawCircle(px, py, radius * 0.55f, p)
        }
        c.drawCircle(cx, cy, radius * 0.32f, paint(0xCCB71C1C.toInt()))
    }

    /** Vẽ đèn lồng đỏ Tết treo ở góc trên. */
    private fun drawLantern(c: Canvas, cx: Float, topY: Float, radius: Float) {
        c.drawLine(cx, 0f, cx, topY, paint(0xCCE9C46A.toInt()).apply { strokeWidth = radius * 0.08f })
        val bodyTop = topY + radius * 0.15f
        val bodyBottom = bodyTop + radius * 1.45f
        val rect = RectF(cx - radius, bodyTop, cx + radius, bodyBottom)

        c.drawOval(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, rect.centerY(), radius * 1.2f,
                0xFFFF5252.toInt(), 0xFF8E0000.toInt(), Shader.TileMode.CLAMP
            )
        })
        val ribPaint = paint(0x88FFD54F.toInt()).apply {
            style = Paint.Style.STROKE
            strokeWidth = radius * 0.05f
        }
        c.drawOval(RectF(cx - radius * 0.55f, bodyTop, cx + radius * 0.55f, bodyBottom), ribPaint)
        c.drawOval(rect, ribPaint)

        val capW = radius * 0.55f
        val capH = radius * 0.18f
        c.drawRoundRect(RectF(cx - capW, bodyTop - capH * 0.5f, cx + capW, bodyTop + capH * 0.5f), 4f, 4f, paint(GOLD))
        c.drawRoundRect(RectF(cx - capW, bodyBottom - capH * 0.5f, cx + capW, bodyBottom + capH * 0.5f), 4f, 4f, paint(GOLD))

        val tasselPaint = paint(0xCCFFD54F.toInt()).apply { strokeWidth = radius * 0.05f }
        for (i in -2..2) {
            c.drawLine(
                cx + i * radius * 0.12f,
                bodyBottom + capH * 0.5f,
                cx + i * radius * 0.16f,
                bodyBottom + radius * 0.85f,
                tasselPaint
            )
        }
    }

    /** Vẽ pháo hoa tia vàng mảnh. */
    private fun drawFirework(c: Canvas, cx: Float, cy: Float, maxR: Float, color: Int) {
        val p = paint(color).apply {
            strokeCap = Paint.Cap.ROUND
            strokeWidth = maxR * 0.035f
        }
        for (i in 0 until 16) {
            val a = Math.toRadians(i * 22.5)
            val r1 = maxR * 0.25f
            val r2 = if (i % 2 == 0) maxR else maxR * 0.72f
            c.drawLine(
                cx + (cos(a) * r1).toFloat(),
                cy + (sin(a) * r1).toFloat(),
                cx + (cos(a) * r2).toFloat(),
                cy + (sin(a) * r2).toFloat(),
                p
            )
        }
    }

    /** Vẽ mây cát tường uốn lượn nhẹ hai bên linh vật. */
    private fun drawLuckyCloud(c: Canvas, cx: Float, cy: Float, scale: Float, flip: Boolean) {
        val dir = if (flip) -1f else 1f
        val p = paint(0x33FFD54F)
        c.drawCircle(cx, cy, scale * 0.35f, p)
        c.drawCircle(cx + dir * scale * 0.28f, cy + scale * 0.06f, scale * 0.26f, p)
        c.drawCircle(cx - dir * scale * 0.25f, cy + scale * 0.08f, scale * 0.22f, p)
        c.drawRoundRect(
            RectF(cx - scale * 0.55f, cy + scale * 0.08f, cx + scale * 0.55f, cy + scale * 0.26f),
            scale * 0.1f, scale * 0.1f, p
        )
    }

    /** Một tờ lịch đơn lẻ, tỉ lệ rộng:cao = 5:6 (hoặc mở rộng đáy cho nút Xem chi tiết). */
    fun sheet(context: Context, d: LocalDate, width: Int, includeButtonArea: Boolean = false): Bitmap {
        val store = Store(context)
        val baseH = width * 6 / 5
        val totalH = if (includeButtonArea) (baseH * 1.13f).toInt() else baseH
        val bmp = Bitmap.createBitmap(width, totalH, Bitmap.Config.ARGB_8888)
        drawSheet(
            Canvas(bmp), store, d,
            r = RectF(0f, 0f, width.toFloat(), baseH.toFloat()),
            fullBottom = totalH.toFloat()
        )
        return bmp
    }

    private fun drawSheet(
        c: Canvas, store: Store, d: LocalDate,
        r: RectF, clear: Boolean = false, fullBottom: Float = r.bottom, outline: Boolean = true
    ) {
        val pal = PALETTES[store.theme.coerceIn(PALETTES.indices)]
        val w = r.width()
        val h = r.height()
        val x = r.centerX()
        fun y(f: Float) = r.top + h * f
        fun t(
            s: String, tx: Float, ty: Float, size: Float, color: Int,
            maxW: Float = 10000f, bold: Boolean = false, spacing: Float = 0f
        ) = c.text(
            s, tx, ty, size,
            if (!clear) color else if (color == pal.head) GOLD else Color.WHITE,
            maxW, bold, clear, spacing
        )

        val round = w * 0.055f
        val fullRect = RectF(r.left, r.top, r.right, fullBottom)
        if (clear) {
            if (outline) {
                c.drawRoundRect(r, round, round, paint(0x99FFFFFF.toInt()).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = w * 0.004f
                })
            }
        } else {
            c.drawRoundRect(fullRect, round, round, paint(pal.paper))
            c.drawRoundRect(fullRect, round, round, paint(BORDER_GRAY).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * 0.003f
            })
        }

        t("THÁNG ${d.monthValue}  •  ${d.year}", x, y(0.085f), w * 0.036f, pal.head, bold = true, spacing = 0.14f)

        val l = LunarCalendar.toLunar(d)
        val lunarBig = store.template == 1
        val full = LunarCalendar.toLunar(d.plusDays((30 - l.day).toLong())).day == 30
        val mainNumColor = if (clear) Color.WHITE else if (d.dayOfWeek.value == 7) 0xFFB91C1C.toInt() else INK

        t(if (lunarBig) "${l.day}" else "${d.dayOfMonth}", x, y(0.385f), w * 0.35f, mainNumColor, bold = true)
        t(
            if (lunarBig) "ÂM LỊCH THÁNG ${l.text.substringAfter('/')}" else weekday(d),
            x, y(0.468f), w * 0.048f, mainNumColor, w * 0.9f, bold = true, spacing = 0.08f
        )

        val note = store.events.firstOrNull { it.on(d) }?.name ?: LunarCalendar.holiday(d)
        t(
            note ?: "“${QUOTES[Math.floorMod(d.toEpochDay(), QUOTES.size.toLong()).toInt()]}”",
            x, y(0.535f), w * 0.038f,
            if (note != null) pal.head else if (clear) Color.WHITE else MUTED,
            w * 0.88f
        )

        if (!clear) {
            c.drawLine(r.left + w * 0.07f, y(0.578f), r.right - w * 0.07f, y(0.578f), paint(BORDER_GRAY).apply {
                strokeWidth = w * 0.0025f
            })
            if (!lunarBig) {
                val pillW = w * 0.25f
                val pillH = h * 0.17f
                val pillRect = RectF(x - pillW / 2, y(0.602f), x + pillW / 2, y(0.602f) + pillH)
                val tintBg = (pal.head and 0x00FFFFFF) or 0x12000000
                c.drawRoundRect(pillRect, pillW * 0.22f, pillW * 0.22f, paint(tintBg))
            }
        }

        val left = r.left + w * 0.18f
        val right = r.right - w * 0.18f
        val small = w * 0.038f
        val colW = w * 0.28f
        val subColor = if (clear) Color.WHITE else MUTED
        val valColor = if (clear) Color.WHITE else INK

        t("Tháng ${l.text.substringAfter('/')}", left, y(0.648f), small, subColor, colW)
        t(if (full) "Tháng đủ" else "Tháng thiếu", left, y(0.696f), small, valColor, colW, true)
        t("Năm ${LunarCalendar.canChiYear(l)}", left, y(0.744f), small, subColor, colW)

        if (lunarBig) {
            t("DƯƠNG LỊCH", x, y(0.644f), w * 0.028f, MUTED, colW, bold = true, spacing = 0.06f)
            t("${d.dayOfMonth}/${d.monthValue}", x, y(0.736f), w * 0.072f, pal.head, colW, bold = true)
        } else {
            t("ÂM LỊCH", x, y(0.644f), w * 0.030f, pal.head, colW, bold = true, spacing = 0.08f)
            t("${l.day}", x, y(0.736f), w * 0.095f, pal.head, colW, true)
        }

        t("Ngày ${LunarCalendar.canChiDay(d)}", right, y(0.648f), small, subColor, colW)
        t("Tháng ${LunarCalendar.canChiMonth(l)}", right, y(0.696f), small, subColor, colW)
        val isGoodDay = LunarCalendar.isGoodDay(d)
        t(
            if (isGoodDay) "Hoàng đạo" else "Hắc đạo",
            right, y(0.744f), small,
            if (clear) GOLD else if (isGoodDay) 0xFF15803D.toInt() else MUTED, colW, true
        )

        if (!clear) {
            c.drawLine(r.left + w * 0.07f, y(0.782f), r.right - w * 0.07f, y(0.782f), paint(BORDER_GRAY).apply {
                strokeWidth = w * 0.0025f
            })
        }

        val hours = LunarCalendar.goodHours(d).split(", ")
        t("GIỜ HOÀNG ĐẠO", x, y(0.828f), w * 0.032f, pal.head, bold = true, spacing = 0.1f)
        hours.chunked(3).forEachIndexed { i, row ->
            t(row.joinToString("  •  "), x, y(0.876f + i * 0.042f), w * 0.035f, valColor, w * 0.90f)
        }
        t("Tiết ${LunarCalendar.solarTerm(d)}", x, y(0.972f), w * 0.034f, subColor)
    }

    /** Toàn bộ hình nền màn hình khoá. */
    fun wallpaper(context: Context, d: LocalDate, w: Int, h: Int): Bitmap {
        val store = Store(context)
        val pal = PALETTES[store.theme.coerceIn(PALETTES.indices)]
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        fun gradient(top: Int, bottom: Int) = c.drawPaint(Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), top, bottom, Shader.TileMode.CLAMP)
        })
        val photo = if (store.background == 3) decodePhoto(store, max(w, h)) else null
        when {
            photo != null -> {
                val s = max(w.toFloat() / photo.width, h.toFloat() / photo.height)
                val dx = (w - photo.width * s) / 2
                val dy = (h - photo.height * s) / 2
                c.drawBitmap(photo, null, RectF(dx, dy, w - dx, h - dy), Paint(Paint.FILTER_BITMAP_FLAG))
            }
            store.background == 2 -> c.drawColor(store.color)
            store.background == 1 -> gradient(pal.head, pal.deep)
            else -> {
                gradient(0xFFB71C1C.toInt(), 0xFF3E0404.toInt())

                drawFirework(c, w * 0.22f, h * 0.20f, w * 0.11f, 0x28FFD54F)
                drawFirework(c, w * 0.80f, h * 0.24f, w * 0.09f, 0x24FFE082)
                drawFirework(c, w * 0.16f, h * 0.52f, w * 0.08f, 0x1EFFD54F)

                drawLantern(c, w * 0.13f, h * 0.045f, w * 0.048f)
                drawLantern(c, w * 0.87f, h * 0.065f, w * 0.042f)

                val dot = paint(0x55FFE082)
                for (i in 0 until 42) {
                    val bx = ((i * 397 + 73) % w).toFloat()
                    val by = ((i * 911 + 131) % h).toFloat()
                    when {
                        i % 7 == 0 -> drawBlossom(c, bx, by, w * 0.017f, 0x77FFD54F)
                        i % 9 == 0 -> drawBlossom(c, bx, by, w * 0.015f, 0x66F48FB1)
                        i % 3 == 0 -> {
                            c.save()
                            c.rotate((i * 37 % 360).toFloat(), bx, by)
                            c.drawOval(RectF(bx - w * 0.009f, by - w * 0.004f, bx + w * 0.009f, by + w * 0.004f), paint(0x55FFE082))
                            c.restore()
                        }
                        else -> c.drawCircle(bx, by, w * 0.004f, dot)
                    }
                }
            }
        }

        val kind = store.style
        val paper = store.paper
        val events = if (kind == 3) upcoming(store, d) else emptyList()
        val sheetW = w * when (kind) { 2 -> 0.92f; 3 -> 0.90f; else -> 0.76f }
        val sheetH = when (kind) {
            1 -> sheetW * 0.48f
            2 -> w * 0.25f
            3 -> w * 0.34f
            else -> sheetW * 1.2f
        }
        val bottomEdge = if (kind >= 2) 0.86f else 0.9f
        val top = if (store.center) (h - sheetH) / 2 + h * 0.07f else h * bottomEdge - sheetH
        val x = w / 2f
        if (store.background == 0 && kind < 2) {
            val chi = if (store.zodiac >= 0) store.zodiac
            else (LunarCalendar.toLunar(d).year + 8) % 12
            val side = w * 0.34f
            val bottom = top - w * 0.015f
            val mascotCenterY = bottom - side * 0.5f

            c.drawCircle(x, mascotCenterY, side * 0.85f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(x, mascotCenterY, side * 0.85f, 0x66FFD54F, 0x00FFD54F, Shader.TileMode.CLAMP)
            })
            val auraRing = paint(0x33FFD54F).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * 0.004f
            }
            c.drawCircle(x, mascotCenterY, side * 0.56f, auraRing)
            c.drawCircle(x, mascotCenterY, side * 0.63f, auraRing.apply { strokeWidth = w * 0.002f })

            drawLuckyCloud(c, x - side * 0.62f, bottom - side * 0.22f, side * 0.36f, flip = false)
            drawLuckyCloud(c, x + side * 0.62f, bottom - side * 0.26f, side * 0.34f, flip = true)

            val art = BitmapFactory.decodeResource(context.resources, ZODIAC_ART[chi])
            c.drawBitmap(
                art, null,
                RectF(x - side / 2, bottom - side, x + side / 2, bottom),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
        }
        val rect = RectF((w - sheetW) / 2, top, (w + sheetW) / 2, top + sheetH)
        val round = w * 0.045f
        if (paper == 2) glass(c, bmp, rect, if (kind == 0) sheetW * 0.055f else round * 1.4f)
        if (paper == 0 && kind != 0) {
            c.drawRoundRect(rect, round, round, paint(pal.head))
            c.drawRoundRect(rect, round, round, paint(0x66E9C46A).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * 0.004f
            })
        }
        when (kind) {
            0 -> drawSheet(c, store, d, rect, clear = paper != 0, outline = paper == 1)
            2 -> drawWeather(c, LockWeather.cached(context), d, rect, w.toFloat())
            3 -> drawEvents(c, events, LockWeather.cached(context), d, rect, w.toFloat())
            else -> drawMinimal(c, d, rect)
        }
        return bmp
    }

    private fun drawMinimal(c: Canvas, d: LocalDate, rect: RectF) {
        val l = LunarCalendar.toLunar(d)
        val sheetW = rect.width()
        val sheetH = rect.height()
        val top = rect.top
        val w = sheetW / 0.76f
        listOf(rect.left + sheetW * 0.26f, rect.right - sheetW * 0.26f).forEachIndexed { i, cx ->
            val color = if (i == 0) Color.WHITE else GOLD
            c.text(if (i == 0) "DƯƠNG LỊCH" else "ÂM LỊCH", cx, top + sheetH * 0.2f, w * 0.028f, color,
                shadow = true, spacing = 0.08f)
            c.text("${if (i == 0) d.dayOfMonth else l.day}", cx, top + sheetH * 0.55f, w * 0.14f, color,
                bold = true, shadow = true)
            c.text("Tháng ${if (i == 0) "${d.monthValue}" else l.text.substringAfter('/')}",
                cx, top + sheetH * 0.72f, w * 0.035f, color, bold = true, shadow = true)
            c.text(if (i == 0) weekday(d) else "Năm ${LunarCalendar.canChiYear(l)}",
                cx, top + sheetH * 0.87f, w * 0.03f, color, sheetW * 0.45f, shadow = true)
        }
        c.drawRect(rect.centerX() - 1, top + sheetH * 0.15f, rect.centerX() + 1, top + sheetH * 0.85f,
            paint(0x66FFFFFF))
    }

    /** Lịch 7 ngày bên trái (bắt đầu từ hôm qua), thời tiết bên phải. */
    private fun drawWeather(c: Canvas, weather: LockForecast?, d: LocalDate, r: RectF, w: Float) {
        val cell = r.width() * 0.62f / 7f
        val left = r.left + w * 0.015f
        val size = w * 0.033f
        repeat(7) { i ->
            val day = d.plusDays(i - 1L)
            val x = left + cell * (i + 0.5f)
            if (day == d) c.drawRoundRect(RectF(x - cell / 2, r.top + r.height() * 0.08f, x + cell / 2,
                r.bottom - r.height() * 0.08f), w * 0.022f, w * 0.022f, paint(0x55FFFFFF))
            val name = if (day.dayOfWeek.value == 7) "CN" else "T${day.dayOfWeek.value + 1}"
            c.text(name, x, r.top + r.height() * 0.3f, size * 0.9f, Color.WHITE, cell, true, true)
            c.text("${day.dayOfMonth}", x, r.top + r.height() * 0.56f, size * 1.25f, Color.WHITE, cell, true, true)
            c.text("${LunarCalendar.toLunar(day).day}", x, r.top + r.height() * 0.82f, size, GOLD, cell, true, true)
        }
        val mid = left + cell * 7 + (r.right - left - cell * 7) / 2
        val room = r.right - left - cell * 7 - w * 0.02f
        if (weather == null) {
            c.text("Chưa có thời tiết", mid, r.centerY(), size, Color.WHITE, room, shadow = true)
            return
        }
        weatherIcon(c, mid - w * 0.065f, r.top + r.height() * 0.24f, w * 0.075f, weather.code)
        c.text("${weather.temp}°", mid + w * 0.045f, r.top + r.height() * 0.35f, w * 0.065f, Color.WHITE,
            room / 2, true, true)
        c.text(weather.desc, mid, r.top + r.height() * 0.62f, w * 0.038f, Color.WHITE, room, shadow = true)
        c.text("C:${weather.max}° T:${weather.min}°", mid, r.top + r.height() * 0.85f, w * 0.036f, Color.WHITE,
            room, shadow = true)
    }

    private fun weatherIcon(c: Canvas, x: Float, y: Float, s: Float, code: Int) {
        val white = paint(Color.WHITE)
        if (code <= 2) {
            val sx = if (code == 0) x else x - s * 0.18f
            c.drawCircle(sx, y - s * 0.08f, s * 0.26f, paint(0xFFFFC107.toInt()))
            if (code == 0) return
        }
        c.drawCircle(x - s * 0.18f, y + s * 0.04f, s * 0.2f, white)
        c.drawCircle(x + s * 0.08f, y - s * 0.06f, s * 0.27f, white)
        c.drawRoundRect(RectF(x - s * 0.42f, y + s * 0.02f, x + s * 0.45f, y + s * 0.28f), s * 0.13f, s * 0.13f, white)
        if (code in 51..99) {
            val rain = paint(0xFF81D4FA.toInt()).apply { strokeWidth = s * 0.07f }
            for (i in -1..1) c.drawLine(x + i * s * 0.22f, y + s * 0.34f, x + i * s * 0.22f - s * 0.06f,
                y + s * 0.5f, rain)
        }
    }

    /** Sự kiện của người dùng sắp tới; chưa có thì hiện ngày lễ (tối đa 3 mục). */
    private fun upcoming(store: Store, d: LocalDate): List<Pair<Event, LocalDate>> {
        fun next(list: List<Event>) = list.mapNotNull { e ->
            (0L..400L).asSequence().map { d.plusDays(it) }.firstOrNull { e.on(it) }?.let { e to it }
        }.sortedBy { it.second }
        return next(store.events).ifEmpty { next(HOLIDAYS) }.take(3)
    }

    private fun formatEventDate(e: Event, date: LocalDate): String {
        val solar = "%02d/%02d".format(date.dayOfMonth, date.monthValue)
        return if (e.lunar) {
            val l = LunarCalendar.toLunar(date)
            "${l.day}/${l.month} ÂL ($solar)"
        } else {
            solar
        }
    }

    private fun drawEvents(
        c: Canvas,
        events: List<Pair<Event, LocalDate>>,
        weather: LockForecast?,
        d: LocalDate,
        r: RectF,
        w: Float
    ) {
        val l = LunarCalendar.toLunar(d)
        val colSplit = r.left + r.width() * 0.22f
        val leftCenter = (r.left + colSplit) / 2f

        // Cột trái: Ngày Âm lịch
        val dayStr = "${l.day}"
        val dayPaint = paint(Color.WHITE).apply {
            textSize = w * 0.088f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setShadowLayer(w * 0.01f, 0f, w * 0.003f, 0x99000000.toInt())
        }
        val dayX = leftCenter - w * 0.018f
        val dayY = r.top + r.height() * 0.31f
        c.drawText(dayStr, dayX, dayY, dayPaint)

        val alX = dayX + dayPaint.measureText(dayStr) / 2f + w * 0.016f
        c.text("ÂL", alX, dayY - w * 0.042f, w * 0.025f, Color.WHITE, bold = true, shadow = true)
        c.text(
            "Thg ${l.month}",
            leftCenter,
            r.top + r.height() * 0.44f,
            w * 0.030f,
            Color.WHITE,
            bold = false,
            shadow = true
        )

        // Cột trái: Thời tiết
        if (weather != null) {
            weatherIcon(c, leftCenter - w * 0.040f, r.top + r.height() * 0.65f, w * 0.052f, weather.code)
            c.text(
                "${weather.temp}°",
                leftCenter + w * 0.032f,
                r.top + r.height() * 0.72f,
                w * 0.058f,
                Color.WHITE,
                bold = true,
                shadow = true
            )
            c.text(
                weather.desc,
                leftCenter,
                r.top + r.height() * 0.87f,
                w * 0.028f,
                Color.WHITE,
                bold = false,
                shadow = true
            )
        } else {
            c.text("—°", leftCenter, r.top + r.height() * 0.74f, w * 0.045f, Color.WHITE, shadow = true)
        }

        // Cột phải: Tối đa 3 sự kiện gần nhất
        val listLeft = colSplit + w * 0.015f
        val listRight = r.right - w * 0.035f
        val rightColW = w * 0.16f
        val nameMaxW = (listRight - listLeft - rightColW - w * 0.02f).coerceAtLeast(w * 0.18f)

        val shown = events.take(3)
        if (shown.isEmpty()) {
            c.text("Chưa có sự kiện", (listLeft + listRight) / 2f, r.centerY(), w * 0.038f, Color.WHITE, shadow = true)
            return
        }

        val rowStep = r.height() / (shown.size + 0.55f)
        val startY = r.top + rowStep * 0.80f
        val textPaint = paint(Color.WHITE).apply {
            textSize = w * 0.039f
            textAlign = Paint.Align.LEFT
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setShadowLayer(w * 0.008f, 0f, w * 0.002f, 0x99000000.toInt())
        }
        val datePaint = paint(0xFFE5E7EB.toInt()).apply {
            textSize = w * 0.027f
            textAlign = Paint.Align.LEFT
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setShadowLayer(w * 0.007f, 0f, w * 0.002f, 0x99000000.toInt())
        }
        val rightPaint = paint(GOLD).apply {
            textSize = w * 0.034f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setShadowLayer(w * 0.008f, 0f, w * 0.002f, 0x99000000.toInt())
        }

        shown.forEachIndexed { i, (e, date) ->
            val y = startY + rowStep * i
            val days = date.toEpochDay() - d.toEpochDay()
            val rightLabel = if (days == 0L) "Hôm nay" else "${days}d"
            val dateText = formatEventDate(e, date)

            c.drawCircle(listLeft + w * 0.008f, y - w * 0.012f, w * 0.006f, paint(Color.WHITE))

            var title = e.name
            while (title.length > 1 && textPaint.measureText(title) > nameMaxW) {
                title = title.dropLast(2) + "…"
            }
            c.drawText(title, listLeft + w * 0.025f, y, textPaint)
            c.drawText(dateText, listLeft + w * 0.025f, y + w * 0.031f, datePaint)
            c.drawText(rightLabel, listRight, y + w * 0.008f, rightPaint)
        }
    }

    /** Kính lỏng: làm mờ mịn và phóng nhẹ phần nền phía sau, phủ ánh sáng và viền bắt sáng. */
    private fun glass(c: Canvas, source: Bitmap, r: RectF, radius: Float) {
        val left = r.left.toInt().coerceIn(0, source.width - 1)
        val top = r.top.toInt().coerceIn(0, source.height - 1)
        val cw = r.width().toInt().coerceIn(1, source.width - left)
        val ch = r.height().toInt().coerceIn(1, source.height - top)
        val crop = Bitmap.createBitmap(source, left, top, cw, ch)
        val unit = max(1, source.width / 100)
        val tiny = Bitmap.createScaledBitmap(crop, max(4, cw / unit), max(4, ch / unit), true)
        val soft = Bitmap.createScaledBitmap(tiny, max(8, cw / 10), max(8, ch / 10), true)
        val shape = Path().apply { addRoundRect(r, radius, radius, Path.Direction.CW) }
        c.save()
        c.clipPath(shape)
        val grow = r.width() * 0.03f
        c.drawBitmap(soft, null, RectF(r.left - grow, r.top - grow, r.right + grow, r.bottom + grow),
            Paint(Paint.FILTER_BITMAP_FLAG))
        c.drawRect(r, paint(0x30000000))
        c.drawRect(r, paint(Color.WHITE).apply {
            shader = LinearGradient(r.left, r.top, r.left, r.bottom, intArrayOf(0x4DFFFFFF, 0x0DFFFFFF, 0x26FFFFFF),
                null, Shader.TileMode.CLAMP)
        })
        c.drawRoundRect(r, radius, radius, paint(0x18FFFFFF).apply {
            style = Paint.Style.STROKE
            strokeWidth = source.width * 0.018f
        })
        c.restore()
        c.drawRoundRect(r, radius, radius, paint(Color.WHITE).apply {
            style = Paint.Style.STROKE
            strokeWidth = source.width * 0.005f
            shader = LinearGradient(r.left, r.top, r.right, r.bottom,
                intArrayOf(0xF2FFFFFF.toInt(), 0x26FFFFFF, 0x26FFFFFF, 0xB3FFFFFF.toInt()), null,
                Shader.TileMode.CLAMP)
        })
        crop.recycle()
        tiny.recycle()
        soft.recycle()
    }

    private fun decodePhoto(store: Store, target: Int): Bitmap? {
        if (!store.photo.exists()) return null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(store.photo.path, o)
        var sample = 1
        while (max(o.outWidth, o.outHeight) / (sample * 2) >= target) sample *= 2
        return BitmapFactory.decodeFile(store.photo.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }
}
```[cite: 10]

### Lưu ý khi push & build
* Trong `Widgets.kt` ở trên có dùng `LocalContext.current` bên trong `DayWidget.Content` — giữ nguyên các import Glance hiện có của file bạn (nếu compiler báo thiếu `LocalContext`, thêm `import androidx.glance.LocalContext`).
* Chạy `./gradlew testDebugUnitTest assembleDebug` sau khi commit để xác nhận không còn lỗi biên dịch.