package com.licham.viet

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.*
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
private val Red = Color(0xFFB3261A)
private val Ink = Color(0xFF0F121A)
private val Gray = Color(0xFF6B6F7B)
private val Faint = Color(0xFFB9BCC4)
private val Brown = Color(0xFF96600A)
private val Cream = Color(0xFFFFE2A0)
private val Orange = Color(0xFFFFAB24)
private val SunRed = Color(0xFFD32A1E)

@Composable
private fun T(text: String, size: Int, color: Color = Ink, bold: Boolean = false, lines: Int = 1,
              modifier: GlanceModifier = GlanceModifier) = Text(text, modifier, maxLines = lines,
    style = TextStyle(color = ColorProvider(color), fontSize = size.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal))

@Composable
private fun Thay(modifier: GlanceModifier, id: Int = R.drawable.thay) =
    Image(ImageProvider(id), null, modifier, ContentScale.Fit)

private fun card() = GlanceModifier.fillMaxSize().background(Color.White).cornerRadius(24.dp)
    .clickable(actionStartActivity<MainActivity>())

private fun dayMonth(d: LocalDate) = "%02d/%02d".format(d.dayOfMonth, d.monthValue)

private fun titleDay(d: LocalDate) = if (d.dayOfWeek.value == 7) "Chủ Nhật"
else "Thứ " + listOf("Hai", "Ba", "Tư", "Năm", "Sáu", "Bảy")[d.dayOfWeek.value - 1]

abstract class LichWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            // Đọc state để widget vẽ lại khi được làm mới
            currentState(TICK)
            val now = LocalDateTime.now(LunarCalendar.zone)
            Content(now.toLocalDate(), now.hour)
        }
    }

    @Composable
    protected abstract fun Content(d: LocalDate, hour: Int)

    suspend fun refresh(context: Context) {
        GlanceAppWidgetManager(context).getGlanceIds(javaClass).forEach { id ->
            updateAppWidgetState(context, id) { it[TICK] = System.currentTimeMillis() }
            update(context, id)
        }
    }
}

class DayWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int) {
        val l = LunarCalendar.toLunar(d)
        Column(card()) {
            Box(GlanceModifier.fillMaxWidth().height(40.dp).background(Red), Alignment.Center) {
                T("THÁNG ${d.monthValue}", 16, Color.White, true)
            }
            Row(GlanceModifier.fillMaxWidth().defaultWeight().padding(start = 16.dp, end = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(GlanceModifier.defaultWeight()) {
                    T("${d.dayOfMonth}", 48, bold = true)
                    T(titleDay(d), 14, Gray, true)
                    T("${l.day}/${l.month} ÂL", 14, Gray, true)
                }
                Thay(GlanceModifier.width(56.dp).height(96.dp))
            }
        }
    }
}

class TetWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int) {
        val tet = LunarCalendar.nextTet(d)
        val days = tet.toEpochDay() - d.toEpochDay()
        Box(card(), Alignment.BottomEnd) {
            Thay(GlanceModifier.width(96.dp).fillMaxHeight(), R.drawable.thay_mo)
            Column(GlanceModifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                T("TẾT ${LunarCalendar.canChiYear(LunarCalendar.toLunar(tet)).uppercase()}", 14, Brown, true)
                T("$days", 48, bold = true)
                T(if (days == 0L) "Hôm nay Tết" else "ngày nữa", 16, bold = true)
                T("${titleDay(tet)} ${dayMonth(tet)}", 13, Gray)
            }
        }
    }
}

class ThayWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int) {
        val l = LunarCalendar.toLunar(d)
        Row(card()) {
            Column(GlanceModifier.width(112.dp).fillMaxHeight().background(Red),
                Alignment.CenterVertically, Alignment.CenterHorizontally) {
                T(titleDay(d).uppercase(), 14, Cream, true)
                T("${d.dayOfMonth}", 48, Color.White, true)
                T("Tháng ${d.monthValue}", 14, Color.White, true)
                T("${l.day}/${l.month} ÂL", 13, Cream)
            }
            Column(GlanceModifier.defaultWeight().fillMaxHeight().padding(14.dp)) {
                T("THẦY DẶN", 13, Brown, true)
                Row(GlanceModifier.fillMaxWidth().defaultWeight()) {
                    Column(GlanceModifier.defaultWeight().fillMaxHeight()) {
                        T(LunarCalendar.advice(d), 15, bold = true, lines = 3,
                            modifier = GlanceModifier.defaultWeight())
                        T("${LunarCalendar.canChiDay(d)} · ${LunarCalendar.canChiMonth(l)}", 13, Gray)
                    }
                    Box(GlanceModifier.fillMaxHeight(), Alignment.BottomEnd) {
                        Thay(GlanceModifier.width(64.dp).height(108.dp))
                    }
                }
            }
        }
    }
}

class StripWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int) {
        val l = LunarCalendar.toLunar(d)
        Row(card().padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(GlanceModifier.width(54.dp).height(52.dp).background(Orange).cornerRadius(16.dp),
                Alignment.CenterVertically, Alignment.CenterHorizontally) {
                T("${l.day}", 22, bold = true)
                T("TH.${l.month}", 11, bold = true)
            }
            Column(GlanceModifier.defaultWeight().padding(start = 14.dp)) {
                T("Ngày ${LunarCalendar.canChiDay(d)}", 17, bold = true)
                T(LunarCalendar.hourText(d, hour), 13, Gray)
            }
            Thay(GlanceModifier.width(34.dp).height(56.dp))
        }
    }
}

class MonthWidget : LichWidget() {
    @Composable
    override fun Content(d: LocalDate, hour: Int) {
        val first = d.withDayOfMonth(1)
        val start = first.minusDays(first.dayOfWeek.value - 1L)
        val a = LunarCalendar.toLunar(first)
        val b = LunarCalendar.toLunar(first.plusMonths(1).minusDays(1))
        val l = LunarCalendar.toLunar(d)
        val days = LunarCalendar.nextTet(d).toEpochDay() - d.toEpochDay()
        Column(card().padding(14.dp)) {
            Row(GlanceModifier.fillMaxWidth()) {
                Column(GlanceModifier.defaultWeight()) {
                    T("Tháng ${d.monthValue}, ${d.year}", 22, bold = true)
                    T("Tháng ${a.month} – ${b.month} âm · ${LunarCalendar.canChiYear(l)}", 13, Gray)
                    Spacer(GlanceModifier.height(4.dp))
                    T("Tết còn $days ngày", 12, Brown, true, modifier = GlanceModifier
                        .background(Color(0xFFFFF4D6)).cornerRadius(12.dp).padding(horizontal = 8.dp, vertical = 3.dp))
                }
                Thay(GlanceModifier.width(46.dp).height(74.dp))
            }
            Column(GlanceModifier.fillMaxWidth().defaultWeight()) {
                Row(GlanceModifier.fillMaxWidth()) {
                    listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEachIndexed { i, n ->
                        Box(GlanceModifier.defaultWeight(), Alignment.Center) {
                            T(n, 12, if (i == 6) SunRed else Gray, true)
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
            Box(GlanceModifier.fillMaxWidth().height(1.dp).background(Color(0xFFE4E5E9))) {}
            T("Hôm nay · ${l.day}/${l.month} âm", 15, bold = true)
            T("Ngày ${LunarCalendar.canChiDay(d)} · Hoàng đạo: ${LunarCalendar.goodHourNames(d)}", 12, Gray, lines = 2)
        }
    }

    @Composable
    private fun Cell(date: LocalDate, today: LocalDate, sunday: Boolean, modifier: GlanceModifier) {
        val l = LunarCalendar.toLunar(date)
        val inMonth = date.monthValue == today.monthValue
        val isToday = date == today
        val solar = when { !inMonth -> Faint; sunday && !isToday -> SunRed; else -> Ink }
        val lunar = when { !inMonth -> Faint; isToday -> Ink; l.day == 1 || l.day == 15 -> Brown; else -> Gray }
        val bg = if (isToday) modifier.background(Orange).cornerRadius(12.dp) else modifier
        Column(bg, Alignment.CenterVertically, Alignment.CenterHorizontally) {
            T("${date.dayOfMonth}", 14, solar, true)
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
