package com.licham.viet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

private val Cream = Color(0xFFFFF7EC)
private val Line = Color(0xFFE3D5C3)
private val Accent = Color(0xFFB00000)
private val ITEM = 48.dp

/** Một cột cuộn: giá trị ở giữa được đóng khung. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WheelColumn(title: String, value: Int, range: IntRange, label: (Int) -> String,
                        modifier: Modifier, onChange: (Int) -> Unit) {
    val state = rememberLazyListState((value - range.first).coerceAtLeast(0))
    val half = with(LocalDensity.current) { ITEM.toPx() / 2 }
    val scope = rememberCoroutineScope()
    val change by rememberUpdatedState(onChange)
    val current by rememberUpdatedState(value)
    val centered by remember {
        derivedStateOf { state.firstVisibleItemIndex + if (state.firstVisibleItemScrollOffset > half) 1 else 0 }
    }
    LaunchedEffect(centered, range) {
        if (state.isScrollInProgress) change((range.first + centered).coerceIn(range))
    }
    // Giá trị đổi từ bên ngoài (nút Hôm nay, đổi lịch, tháng ngắn hơn)
    LaunchedEffect(value, range) {
        if (!state.isScrollInProgress && range.first + centered != current)
            state.scrollToItem(current - range.first)
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = Color.Gray, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        Box(Modifier.height(ITEM * 3).fillMaxWidth()) {
            Box(Modifier.align(Alignment.Center).fillMaxWidth().height(ITEM)
                .background(Color.White, RoundedCornerShape(14.dp))
                .border(1.dp, Line, RoundedCornerShape(14.dp)))
            LazyColumn(state = state, flingBehavior = rememberSnapFlingBehavior(state),
                contentPadding = PaddingValues(vertical = ITEM), modifier = Modifier.fillMaxSize()) {
                items(range.count()) { i ->
                    val chosen = range.first + i == value
                    Box(Modifier.fillMaxWidth().height(ITEM).clickable {
                        change(range.first + i)
                        scope.launch { state.animateScrollToItem(i) }
                    }, contentAlignment = Alignment.Center) {
                        Text(label(range.first + i), textAlign = TextAlign.Center,
                            fontSize = if (chosen) 18.sp else 15.sp,
                            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal,
                            color = if (chosen) Accent else Color(0x88000000))
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerFrame(title: String, onClose: () -> Unit, enabled: Boolean, onOk: () -> Unit,
                        content: @Composable ColumnScope.() -> Unit) = Dialog(onClose) {
    Surface(shape = RoundedCornerShape(24.dp), color = Cream, border = BorderStroke(1.dp, Line)) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            HorizontalDivider(color = Line)
            content()
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClose, Modifier.weight(1f).height(46.dp), border = BorderStroke(1.dp, Line)) {
                    Text("Huỷ", color = Color.Black)
                }
                Button(onOk, Modifier.weight(1f).height(46.dp), enabled = enabled,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Text("Chọn") }
            }
        }
    }
}

/** Hộp chọn ngày dùng chung toàn app. Luôn trả về ngày dương. */
@Composable
fun WheelDateDialog(current: LocalDate, onClose: () -> Unit, title: String = "Chọn ngày",
                    allowLunar: Boolean = false, onPick: (LocalDate) -> Unit) {
    var lunar by remember { mutableStateOf(false) }
    var day by remember { mutableIntStateOf(current.dayOfMonth) }
    var month by remember { mutableIntStateOf(current.monthValue) }
    var year by remember { mutableIntStateOf(current.year) }
    val max = if (lunar) 30 else YearMonth.of(year, month).lengthOfMonth()
    val d = minOf(day, max)
    val result = if (lunar) LunarCalendar.toSolar(d, month, year, false) else LocalDate.of(year, month, d)

    PickerFrame(title, onClose, result != null, { result?.let(onPick) }) {
        if (allowLunar) Choices(listOf("Dương Lịch", "Âm Lịch"), if (lunar) 1 else 0) {
            val toLunar = it == 1
            if (toLunar != lunar) {
                val date = result ?: current
                val l = LunarCalendar.toLunar(date)
                lunar = toLunar
                day = if (toLunar) l.day else date.dayOfMonth
                month = if (toLunar) l.month else date.monthValue
                year = if (toLunar) l.year else date.year
            }
        }
        key(lunar) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WheelColumn("Ngày", d, 1..max, { "$it" }, Modifier.weight(1f)) { day = it }
                WheelColumn("Tháng", month, 1..12, { "Tháng $it" }, Modifier.weight(1.3f)) { month = it }
                WheelColumn("Năm", year, 1900..2100, { "$it" }, Modifier.weight(1f)) { year = it }
            }
        }
        if (result == null) Text("Ngày âm này không có.", color = Accent)
    }
}

/** Ô chọn năm sinh. */
@Composable
fun YearPick(label: String, year: Int, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    OutlinedButton({ open = true }, Modifier.fillMaxWidth().height(48.dp), border = BorderStroke(1.dp, Line),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)) {
        Text("$label: $year (${canChiOf(year)})", color = Accent, fontWeight = FontWeight.Bold)
    }
    if (open) {
        var value by remember { mutableIntStateOf(year) }
        PickerFrame("Chọn năm sinh", { open = false }, true, { onPick(value); open = false }) {
            WheelColumn("Năm", value, 1900..2100, { "$it" }, Modifier.width(160.dp)) { value = it }
        }
    }
}

/** Nút hiện ngày, chạm vào mở hộp chọn. */
@Composable
fun DatePickButton(label: String, date: LocalDate, onPick: (LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    OutlinedButton({ open = true }, Modifier.fillMaxWidth().height(48.dp), border = BorderStroke(1.dp, Line),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)) {
        Text("$label: %02d-%02d-%d".format(date.dayOfMonth, date.monthValue, date.year),
            color = Accent, fontWeight = FontWeight.Bold)
    }
    if (open) WheelDateDialog(date, { open = false }, "Chọn ${label.lowercase()}", true) { onPick(it); open = false }
}
