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
            refreshAllWidgets(context.applicationContext)
            LockWallpaper.refresh(context.applicationContext)
            Reminders.sync(context.applicationContext)
        }
        onPauseOrDispose { }
    }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.navigationBars)) {
            when (tab) { 0 -> TodayScreen(); 1 -> EventsScreen(); else -> LockScreen() }
        }
        NavigationBar(
            modifier = Modifier.background(Color.White).navigationBarsPadding().height(60.dp),
            containerColor = Color.White,
            windowInsets = WindowInsets(0)
        ) {
            listOf(Triple(R.drawable.tab_day, "Ngày", 0), Triple(R.drawable.tab_event, "Sự kiện", 1),
                Triple(R.drawable.tab_lock, "Màn Khóa", 2)).forEach { (icon, name, i) ->
                NavigationBarItem(tab == i, { tab = i }, { Icon(painterResource(icon), null, Modifier.size(24.dp)) },
                    label = { Text(name, fontSize = 12.sp) },
                    colors = NavigationBarItemDefaults.colors(unselectedIconColor = Color.Black,
                        unselectedTextColor = Color.Black))
            }
        }
    }
}

@Composable
fun WidgetCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Widget", style = MaterialTheme.typography.titleMedium)
            Text("Nhấn giữ màn hình chính > Tiện ích > Lịch Như Ý để thêm widget.")
            Button({ scope.launch { refreshAllWidgets(context) } }) { Text("Cập nhật widget ngay") }
            if (Build.VERSION.SDK_INT >= 31 && !Scheduler.canExact(context)) {
                OutlinedButton({
                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:${context.packageName}")))
                }) { Text("Cho phép cập nhật và nhắc đúng giờ") }
            }
        }
    }
}

@Composable
fun DayCard(d: LocalDate) {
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
