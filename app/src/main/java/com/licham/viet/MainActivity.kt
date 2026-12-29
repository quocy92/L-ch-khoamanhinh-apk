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
            listOf(Triple(R.drawable.tab_day, "Lịch", 0), Triple(R.drawable.tab_event, "Sự kiện", 1),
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
fun DayCard(d: LocalDate) {
    val context = LocalContext.current
    val good = LunarCalendar.isGoodDay(d)
    val color = if (good) Color(0xFF2E7D32) else Color(0xFFC62828)
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Ngày tốt xấu", style = MaterialTheme.typography.titleLarge)
            Text("${if (good) "Ngày tốt (Hoàng đạo)" else "Ngày xấu (Hắc đạo)"} • sao ${LunarCalendar.dayStar(d)}",
                color = color, fontSize = 17.sp)
            LunarCalendar.dayDetails(d).forEach { (title, body) ->
                HorizontalDivider()
                Text(title, color = Color.Gray, fontSize = 13.sp)
                Text(body, color = Color.Black)
            }
            Store(context).events.filter { it.on(d) }.forEach { Text("Sự kiện của bạn: ${it.name}", color = color) }
            LunarCalendar.holiday(d)?.let { Text("Ngày lễ: $it", color = color) }
            Text("Theo lịch dân gian, chỉ để tham khảo.", color = Color.Gray, fontSize = 12.sp)
        }
    }
}
