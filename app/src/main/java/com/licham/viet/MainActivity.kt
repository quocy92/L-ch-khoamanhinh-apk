package com.licham.viet

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(lightColorScheme(primary = Color(0xFF00796B),
                primaryContainer = Color(0xFFB2DFDB),
                surface = Color(0xFFFFF7EC), background = Color(0xFFFFF7EC))) { App() }
        }
    }
}

@Composable
fun App() {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(Unit) {
        Scheduler.schedule(context)
        scope.launch(Dispatchers.Default) {
            LockWallpaper.refresh(context.applicationContext)
            Reminders.sync(context.applicationContext)
        }
        onPauseOrDispose { }
    }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.navigationBars)) {
            when (tab) { 0 -> TodayScreen(); 1 -> CalendarScreen(); else -> LockScreen() }
        }
        NavigationBar(
            modifier = Modifier.navigationBarsPadding().height(60.dp),
            containerColor = Color.White,
            windowInsets = WindowInsets(0)
        ) {
            listOf(Triple(R.drawable.tab_day, "Ngày", 0), Triple(R.drawable.tab_month, "Tháng", 1),
                Triple(R.drawable.tab_lock, "Màn Khóa", 2)).forEach { (icon, name, i) ->
                NavigationBarItem(tab == i, { tab = i }, { Icon(painterResource(icon), null, Modifier.size(26.dp)) },
                    label = { Text(name, fontSize = 12.sp) },
                    colors = NavigationBarItemDefaults.colors(unselectedIconColor = Color.Black,
                        unselectedTextColor = Color.Black))
            }
        }
    }
}

@Composable
fun CalendarScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var today by remember { mutableStateOf(LunarCalendar.today()) }
    var selected by remember { mutableStateOf(today) }
    var picking by remember { mutableStateOf(false) }
    if (picking) MonthPicker(selected, { picking = false }) { selected = it; picking = false }

    LifecycleResumeEffect(Unit) {
        val now = LunarCalendar.today()
        if (selected == today) selected = now
        today = now
        Scheduler.schedule(context)
        scope.launch { refreshAllWidgets(context) }
        onPauseOrDispose { }
    }

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton({ selected = selected.minusMonths(1) }) { Text("‹", fontSize = 28.sp) }
                Text("Tháng ${selected.monthValue}/${selected.year} ▾",
                    Modifier.weight(1f).clickable { picking = true },
                    style = MaterialTheme.typography.titleLarge)NavigationBar
                TextButton({ selected = today }) { Text("Hôm nay") }
                TextButton({ selected = selected.plusMonths(1) }) { Text("›", fontSize = 28.sp) }
            }
            MonthView(selected, today) { selected = it }
            DayCard(selected)
            ConvertCard { selected = it }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Widget", style = MaterialTheme.typography.titleMedium)
                    Text("Nhấn giữ màn hình chính > Tiện ích > Lịch Âm để thêm: Lịch ngày, Đếm ngược Tết, " +
                        "Thầy dặn, Ngày và giờ, Lịch tháng.")
                    Button({ scope.launch { refreshAllWidgets(context) } }) { Text("Cập nhật widget ngay") }
                    if (Build.VERSION.SDK_INT >= 31 && !Scheduler.canExact(context)) {
                        OutlinedButton({
                            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:${context.packageName}")))
                        }) { Text("Cho phép cập nhật đúng 0h00") }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthView(selected: LocalDate, today: LocalDate, onPick: (LocalDate) -> Unit) {
    val first = selected.withDayOfMonth(1)
    val offset = first.dayOfWeek.value - 1
    Column {
        Row {
            listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEach {
                Box(Modifier.weight(1f), Alignment.Center) { Text(it, color = MaterialTheme.colorScheme.primary) }
            }
        }
        repeat((offset + first.lengthOfMonth() + 6) / 7) { w ->
            Row {
                repeat(7) { c ->
                    val n = w * 7 + c - offset + 1
                    if (n !in 1..first.lengthOfMonth()) Spacer(Modifier.weight(1f))
                    else {
                        val date = first.withDayOfMonth(n)
                        val lunar = LunarCalendar.toLunar(date)
                        val bg = when (date) {
                            selected -> MaterialTheme.colorScheme.primaryContainer
                            today -> MaterialTheme.colorScheme.surfaceVariant
                            else -> Color.Transparent
                        }
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(bg)
                            .clickable { onPick(date) }.padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$n", fontSize = 17.sp,
                                color = if (c == 6) Color(0xFFC62828) else Color.Unspecified)
                            Text(if (lunar.day == 1) "1/${lunar.month}" else "${lunar.day}", fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCard(d: LocalDate) {
    val l = LunarCalendar.toLunar(d)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Dương lịch ${d.dayOfMonth}/${d.monthValue}/${d.year}",
                style = MaterialTheme.typography.titleMedium)
            Text("Âm lịch ${l.text}/${l.year}")
            Text("Ngày ${LunarCalendar.canChiDay(d)}, tháng ${LunarCalendar.canChiMonth(l)}, " +
                "năm ${LunarCalendar.canChiYear(l)}")
            Text("Tiết khí: ${LunarCalendar.solarTerm(d)}")
            Text("Giờ hoàng đạo: ${LunarCalendar.goodHours(d)}")
            val context = LocalContext.current
            Store(context).events.filter { it.on(d) }.forEach { Text("Sự kiện của bạn: ${it.name}") }
            LunarCalendar.holiday(d)?.let { Text("Sự kiện: $it", color = MaterialTheme.colorScheme.primary) }
        }
    }
}
