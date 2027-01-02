package com.licham.viet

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

private val Orange = Color(0xFFFFA000)
private val Red = Color(0xFFD32F2F)

/** Dải lịch một tuần, mở rộng được thành cả tháng. */
@Composable
fun CalendarHeader(selected: LocalDate, today: LocalDate, color: Color, events: List<Event>,
                   onPick: (LocalDate) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    if (picking) WheelDateDialog(selected, { picking = false }, allowLunar = true) { onPick(it); picking = false }

    val box = RoundedCornerShape(24.dp)
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp).fillMaxWidth().clip(box)
        .background(Color.White).border(1.dp, CardBorder, box).padding(horizontal = 6.dp, vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton({ onPick(if (expanded) selected.minusMonths(1) else selected.minusWeeks(1)) }) {
                Text("←", color = Color.Black, fontSize = 22.sp)
            }
            Text("Tháng ${selected.monthValue}, ${selected.year} ▾",
                Modifier.weight(1f).clickable { picking = true }.padding(8.dp), color = Color.Black,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            TextButton({ onPick(if (expanded) selected.plusMonths(1) else selected.plusWeeks(1)) }) {
                Text("→", color = Color.Black, fontSize = 22.sp)
            }
        }
        Row {
            listOf("Hai", "Ba", "Tư", "Năm", "Sáu", "Bảy", "CN").forEachIndexed { i, n ->
                Text(n, Modifier.weight(1f), color = if (i == 6) Red else Color.Black,
                    textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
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
                    DayCell(date, date == selected, date == today, !expanded || date.month == selected.month,
                        color, events.any { it.on(date) } || LunarCalendar.holiday(date) != null, Modifier.weight(1f)) { onPick(date) }
                }
            }
        }
        if (expanded) Text("● Hoàng đạo (cam)   ● Hắc đạo (xám)   ▬ Lễ, sự kiện", Modifier.fillMaxWidth(),
            color = Color.Black, fontSize = 12.sp, textAlign = TextAlign.Center)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton({ onPick(today) }, Modifier.weight(1f)) { Text("Hôm nay", color = Color.Black) }
            TextButton({ expanded = !expanded }, Modifier.weight(1f)) {
                Text(if (expanded) "︿ Thu gọn" else "﹀ Mở rộng", color = Color.Black)
            }
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, selected: Boolean, today: Boolean, inMonth: Boolean, color: Color,
                    hasEvent: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val l = LunarCalendar.toLunar(date)
    val base = if (date.dayOfWeek.value == 7) Red else Color.Black
    val text = if (selected) Color.White else base.copy(alpha = if (inMonth) 1f else 0.35f)
    val lunarText = if (selected) Color.White.copy(alpha = 0.9f) else Color.Gray.copy(alpha = if (inMonth) 1f else 0.35f)
    val bg = if (selected) color else if (today) color.copy(alpha = 0.18f) else Color.Transparent
    Column(modifier.clip(RoundedCornerShape(8.dp)).background(bg).clickable(onClick = onClick)
        .padding(vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // Gạch đỏ trên ngày: có lễ hoặc sự kiện
        Box(Modifier.size(width = 18.dp, height = 3.dp).clip(RoundedCornerShape(2.dp))
            .background(if (!hasEvent) Color.Transparent else if (selected) Color.White else Red))
        Text(
            text = "${date.dayOfMonth}",
            color = text,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold // In đậm ngày dương lịch
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (l.day == 1) "1/${l.month}" else "${l.day}",
                color = lunarText,
                fontSize = 11.sp,
                fontWeight = if (l.day == 1 || l.day == 15) FontWeight.SemiBold else FontWeight.Normal
            )
            Text(" ●", color = if (LunarCalendar.isGoodDay(date)) Orange else Color.Gray, fontSize = 8.sp)
        }
    }
}

