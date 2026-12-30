package com.licham.viet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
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
            MaterialTheme(lightColorScheme(primary = Color(0xFFB71C1C),
                primaryContainer = Color(0xFFFFCDD2),
                surface = Color(0xFFFFF8EE), background = Color(0xFFFFF8EE))) { App() }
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
            modifier = Modifier.background(Color(0xFFFFFBF5)).navigationBarsPadding().height(60.dp),
            containerColor = Color(0xFFFFFBF5),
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
    val summary = remember(d) { LunarCalendar.daySummary(d) }
    val ratingColor = Color(summary.ratingColor)
    var showMeaning by remember(d) { mutableStateOf(false) }
    var showAllHours by remember(d) { mutableStateOf(false) }
    var showDirectionDetail by remember(d) { mutableStateOf(false) }
    var showRatingInfo by remember { mutableStateOf(false) }

    val labelColor = Color(0xFF6E756E)
    val valueColor = Color(0xFF1A1E1A)
    val greenAccent = Color(0xFF1B6B38)
    val highlightOrange = Color(0xFFB86B11)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F8F5))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Tóm tắt ngày",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = valueColor
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showRatingInfo = !showRatingInfo },
                    contentAlignment = Alignment.Center
                ) {
                    Text("ⓘ", color = greenAccent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (showRatingInfo) {
                Text(
                    text = "Đánh giá tổng hợp dựa trên Hoàng đạo/Hắc đạo, Nhị thập bát tú, Thập nhị kiến trừ và các ngày kỵ dân gian.",
                    color = labelColor,
                    fontSize = 12.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(modifier = Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 5.dp.toPx()
                        val segments = 8
                        val gap = 10f
                        val sweep = (360f - segments * gap) / segments
                        val activeCount = (summary.ratingPercent * segments).toInt().coerceIn(1, segments)
                        for (i in 0 until segments) {
                            drawArc(
                                color = if (i < activeCount) ratingColor else Color(0xFFE0E3DC),
                                startAngle = -90f + i * (sweep + gap),
                                sweepAngle = sweep,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                    }
                }
                Column {
                    Text(
                        text = "ĐÁNH GIÁ NGÀY",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = labelColor,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = summary.ratingTitle,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = valueColor
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(summary.subtitle, fontSize = 14.sp, color = valueColor)
                Text(summary.adviceNote, fontSize = 14.sp, color = labelColor)
            }

            HorizontalDivider(color = Color(0xFFE5E7E1))

            val labelWidth = 96.dp

            Row(Modifier.fillMaxWidth()) {
                Text("Nên làm", Modifier.width(labelWidth), color = labelColor, fontSize = 14.sp)
                Text(summary.shouldDo, Modifier.weight(1f), color = valueColor, fontSize = 14.sp)
            }

            Row(Modifier.fillMaxWidth()) {
                Text("Việc kỵ", Modifier.width(labelWidth), color = labelColor, fontSize = 14.sp)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = buildAnnotatedString {
                            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = valueColor))
                            append(summary.avoidMain)
                            pop()
                            append(" ")
                            pushStyle(SpanStyle(color = labelColor))
                            append(summary.avoidNote)
                            pop()
                        },
                        fontSize = 14.sp
                    )
                }
            }

            Row(Modifier.fillMaxWidth()) {
                Text("Ngày kỵ", Modifier.width(labelWidth), color = labelColor, fontSize = 14.sp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (summary.badDays.isEmpty()) {
                        Text("Không phạm ngày kỵ lớn", color = valueColor, fontSize = 14.sp)
                    } else {
                        Text(
                            text = summary.badDays.joinToString(", ") { it.first },
                            fontWeight = FontWeight.Bold,
                            color = valueColor,
                            fontSize = 14.sp
                        )
                        Row(
                            modifier = Modifier.clickable { showMeaning = !showMeaning },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showMeaning) "Ẩn ý nghĩa ⌃" else "Xem ý nghĩa ⌄",
                                color = greenAccent,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                        if (showMeaning) {
                            summary.badDays.forEach { (name, desc) ->
                                Text("• $name: $desc", color = labelColor, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFE5E7E1))

            Column(Modifier.fillMaxWidth().clickable { showAllHours = !showAllHours }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Giờ tốt", Modifier.width(labelWidth), color = labelColor, fontSize = 14.sp)
                    Text(
                        text = buildAnnotatedString {
                            val firstParts = summary.goodHoursHighlight.first.split(" ")
                            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = highlightOrange))
                            append(firstParts.first())
                            pop()
                            if (firstParts.size > 1) {
                                pushStyle(SpanStyle(color = labelColor))
                                append(" " + firstParts.drop(1).joinToString(" "))
                                pop()
                            }
                            append(" · ")
                            val secondParts = summary.goodHoursHighlight.second.split(" ")
                            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = valueColor))
                            append(secondParts.first())
                            pop()
                            if (secondParts.size > 1) {
                                pushStyle(SpanStyle(color = labelColor))
                                append(" " + secondParts.drop(1).joinToString(" "))
                                pop()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        fontSize = 14.sp
                    )
                    Text(if (showAllHours) "⌄" else "›", color = labelColor, fontSize = 18.sp)
                }
                if (showAllHours) {
                    Spacer(Modifier.height(6.dp))
                    Row {
                        Spacer(Modifier.width(labelWidth))
                        Text("Tất cả: ${summary.allGoodHours}", color = labelColor, fontSize = 13.sp)
                    }
                }
            }

            Column(Modifier.fillMaxWidth().clickable { showDirectionDetail = !showDirectionDetail }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Hướng tốt", Modifier.width(labelWidth), color = labelColor, fontSize = 14.sp)
                    Text(
                        text = buildAnnotatedString {
                            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = valueColor))
                            append(summary.goodDirections.first)
                            pop()
                            pushStyle(SpanStyle(color = labelColor))
                            append(" (Hỷ Thần) · ")
                            pop()
                            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = valueColor))
                            append(summary.goodDirections.second)
                            pop()
                            pushStyle(SpanStyle(color = labelColor))
                            append(" (Tài Thần)")
                            pop()
                        },
                        modifier = Modifier.weight(1f),
                        fontSize = 14.sp
                    )
                    Text(if (showDirectionDetail) "⌄" else "›", color = labelColor, fontSize = 18.sp)
                }
                if (showDirectionDetail) {
                    Spacer(Modifier.height(6.dp))
                    Row {
                        Spacer(Modifier.width(labelWidth))
                        Text("Xuất hành hướng Hỷ Thần đón may mắn, Tài Thần đón tài lộc.", color = labelColor, fontSize = 13.sp)
                    }
                }
            }

            Row(Modifier.fillMaxWidth()) {
                Text("Tuổi xung", Modifier.width(labelWidth), color = labelColor, fontSize = 14.sp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Ngày: ${summary.conflictDayAges}", color = valueColor, fontSize = 14.sp)
                    Text("Tháng: ${summary.conflictMonthAges}", color = valueColor, fontSize = 14.sp)
                }
            }

            val dayEvents = Store(context).events.filter { it.on(d) }
            val holidayName = LunarCalendar.holiday(d)
            if (dayEvents.isNotEmpty() || holidayName != null) {
                HorizontalDivider(color = Color(0xFFE5E7E1))
                holidayName?.let {
                    Text("Ngày lễ: $it", color = greenAccent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
                dayEvents.forEach {
                    Text("Sự kiện: ${it.name}", color = greenAccent, fontSize = 14.sp)
                }
            }
        }
    }
}
