package com.licham.viet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth

private val Orange = Color(0xFFD97706)
private val Red = Color(0xFFDC2626)
private val SheetSurface = Color(0xFFF8FAFC)
private val SheetBorder = Color(0xFFE2E8F0)
private val SheetInk = Color(0xFF0F172A)
private val SheetSub = Color(0xFF64748B)

/** Khung lịch phẳng bo tròn như tờ lịch, nổi trên nền xanh trống đồng. */
@Composable
fun CalendarHeader(
    selected: LocalDate,
    today: LocalDate,
    color: Color,
    events: List<Event>,
    onPick: (LocalDate) -> Unit
) {
    val accent = if (color == Color.Unspecified) Red else color
    var expanded by rememberSaveable { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    if (picking) DatePickDialog(selected, { picking = false }) { onPick(it); picking = false }

    val shape = RoundedCornerShape(24.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = shape,
        color = SheetSurface,
        border = BorderStroke(1.dp, SheetBorder),
        shadowElevation = 0.dp
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton({ onPick(if (expanded) selected.minusMonths(1) else selected.minusWeeks(1)) }) {
                    Text("←", color = SheetInk, fontSize = 22.sp)
                }
                Text(
                    text = "Tháng ${selected.monthValue}, ${selected.year} ▾",
                    modifier = Modifier
                        .weight(1f)
                        .clickable { picking = true }
                        .padding(8.dp),
                    color = SheetInk,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                TextButton({ onPick(if (expanded) selected.plusMonths(1) else selected.plusWeeks(1)) }) {
                    Text("→", color = SheetInk, fontSize = 22.sp)
                }
            }
            Row {
                listOf("Hai", "Ba", "Tư", "Năm", "Sáu", "Bảy", "CN").forEachIndexed { i, n ->
                    Text(
                        text = n,
                        modifier = Modifier.weight(1f),
                        color = if (i == 6) accent else SheetInk,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            val first = selected.withDayOfMonth(1)
            val start = if (expanded) first.minusDays(first.dayOfWeek.value - 1L)
            else selected.minusDays(selected.dayOfWeek.value - 1L)
            val weeks = if (expanded) (first.dayOfWeek.value - 1 + first.lengthOfMonth() + 6) / 7 else 1
            repeat(weeks) { w ->
                Row {
                    repeat(7) { c ->
                        val date = start.plusDays(w * 7L + c)
                        DayCell(
                            date = date,
                            selected = date == selected,
                            today = date == today,
                            inMonth = !expanded || date.month == selected.month,
                            color = accent,
                            hasEvent = events.any { it.on(date) } || LunarCalendar.holiday(date) != null,
                            modifier = Modifier.weight(1f)
                        ) { onPick(date) }
                    }
                }
            }
            if (expanded) {
                Text(
                    text = "● Hoàng đạo (cam)   ● Hắc đạo (xám)   ▬ Lễ, sự kiện",
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    color = SheetSub,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton({ onPick(today) }, Modifier.weight(1f)) {
                    Text("Hôm nay", color = accent, fontWeight = FontWeight.SemiBold)
                }
                TextButton({ expanded = !expanded }, Modifier.weight(1f)) {
                    Text(
                        text = if (expanded) "︿ Thu gọn" else "﹀ Mở rộng",
                        color = SheetInk
                    )
                }
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    selected: Boolean,
    today: Boolean,
    inMonth: Boolean,
    color: Color,
    hasEvent: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val accent = if (color == Color.Unspecified) Red else color
    val l = LunarCalendar.toLunar(date)
    val alpha = if (inMonth) 1f else 0.35f
    val base = if (date.dayOfWeek.value == 7) accent else SheetInk
    val text = if (selected) Color.White else base.copy(alpha = alpha)
    val lunarText = if (selected) Color.White.copy(alpha = 0.9f) else SheetSub.copy(alpha = alpha)
    val bg = when {
        selected -> accent
        today -> accent.copy(alpha = 0.14f)
        else -> Color.Transparent
    }
    val cellShape = RoundedCornerShape(12.dp)

    Column(
        modifier
            .padding(horizontal = 2.dp, vertical = 2.dp)
            .clip(cellShape)
            .background(bg)
            .then(
                if (selected) Modifier.border(1.dp, accent.copy(alpha = 0.45f), cellShape)
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(width = 18.dp, height = 3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    if (!hasEvent) Color.Transparent
                    else if (selected) Color.White
                    else accent
                )
        )
        Text(
            text = "${date.dayOfMonth}",
            color = text,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (l.day == 1) "1/${l.month}" else "${l.day}",
                color = lunarText,
                fontSize = 11.sp,
                fontWeight = if (l.day == 1 || l.day == 15) FontWeight.SemiBold else FontWeight.Normal
            )
            Text(
                text = " ●",
                color = if (selected) Color(0xFFFDE047) else if (LunarCalendar.isGoodDay(date)) Orange else Color(0xFF94A3B8),
                fontSize = 8.sp
            )
        }
    }
}

/** Cột cuộn chọn số: vuốt lên/xuống hoặc chạm vào số bên trên, bên dưới. */
@Composable
private fun Wheel(
    value: Int,
    range: IntRange,
    label: (Int) -> String,
    modifier: Modifier,
    onChange: (Int) -> Unit
) {
    val current by rememberUpdatedState(value)
    val bounds by rememberUpdatedState(range)
    val change by rememberUpdatedState(onChange)
    fun wrap(v: Int) = bounds.first + Math.floorMod(v - bounds.first, bounds.last - bounds.first + 1)
    Column(modifier.pointerInput(Unit) {
        var moved = 0f
        detectVerticalDragGestures { event, amount ->
            event.consume()
            moved += amount
            val step = 28.dp.toPx()
            if (moved > step) { change(wrap(current - 1)); moved = 0f }
            if (moved < -step) { change(wrap(current + 1)); moved = 0f }
        }
    }, horizontalAlignment = Alignment.CenterHorizontally) {
        listOf(-1, 0, 1).forEach { d ->
            Text(
                text = label(wrap(value + d)),
                modifier = Modifier.clickable { onChange(wrap(value + d)) }.padding(10.dp),
                color = if (d == 0) Color.Black else Color.LightGray,
                fontWeight = if (d == 0) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun DatePickDialog(current: LocalDate, onClose: () -> Unit, onPick: (LocalDate) -> Unit) {
    var lunar by remember { mutableStateOf(false) }
    var day by remember { mutableStateOf(current.dayOfMonth) }
    var month by remember { mutableStateOf(current.monthValue) }
    var year by remember { mutableStateOf(current.year) }
    val maxDay = if (lunar) 30 else YearMonth.of(year, month).lengthOfMonth()
    val d = minOf(day, maxDay)
    val result = if (lunar) LunarCalendar.toSolar(d, month, year, false) else LocalDate.of(year, month, d)

    fun show(date: LocalDate, asLunar: Boolean) {
        val l = LunarCalendar.toLunar(date)
        lunar = asLunar
        day = if (asLunar) l.day else date.dayOfMonth
        month = if (asLunar) l.month else date.monthValue
        year = if (asLunar) l.year else date.year
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Chọn ngày") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Choices(listOf("Dương Lịch", "Âm Lịch"), if (lunar) 1 else 0) {
                    val asLunar = it == 1
                    if (asLunar != lunar) show(result ?: current, asLunar)
                }
                TextButton({ show(LunarCalendar.today(), lunar) }) { Text("Hôm nay") }
                Row {
                    Wheel(d, 1..maxDay, { "$it" }, Modifier.weight(1f)) { day = it }
                    Wheel(month, 1..12, { "Tháng $it" }, Modifier.weight(1.4f)) { month = it }
                    Wheel(year, 1900..2100, { "$it" }, Modifier.weight(1f)) { year = it }
                }
                if (result == null) Text("Ngày âm này không có.")
            }
        },
        confirmButton = { Button({ result?.let(onPick) }, enabled = result != null) { Text("Chọn") } },
        dismissButton = { TextButton(onClose) { Text("Đóng") } }
    )
}
