package com.licham.viet

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.launch
import java.time.LocalDate

private val FlatRed = Color(0xFFDC2626)
private val FlatNavBg = Color(0xFF071A33)
private val FlatNavGold = Color(0xFFFBBF24)
private val FlatSheet = Color(0xFFF8FAFC)
private val FlatSheetBorder = Color(0xFFE2E8F0)
private val FlatInk = Color(0xFF0F172A)
private val FlatSub = Color(0xFF475569)
private val FlatGreen = Color(0xFF15803D)
private val FlatAmber = Color(0xFFB45309)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val blueBronzeScheme = lightColorScheme(
                primary = FlatRed,
                onPrimary = Color.White,
                primaryContainer = Color(0xFFFEE2E2),
                onPrimaryContainer = FlatRed,
                secondary = Color(0xFF0284C7),
                surface = Color.Transparent,
                background = Color.Transparent
            )
            MaterialTheme(colorScheme = blueBronzeScheme) {
                BlueBronzeBackdrop {
                    App()
                }
            }
        }
    }
}

data class LaunchableApp(val label: String, val packageName: String)

fun loadLaunchableApps(context: Context): List<LaunchableApp> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val pm = context.packageManager
    return pm.queryIntentActivities(intent, 0)
        .mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == context.packageName) return@mapNotNull null
            LaunchableApp(
                label = info.loadLabel(pm).toString(),
                packageName = pkg
            )
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}

fun showWeatherTargetAppDialog(context: Context, appWidgetId: Int, onChanged: (String?) -> Unit = {}) {
    val apps = loadLaunchableApps(context)
    val items = arrayOf("Mặc định (Lịch Việt)") + apps.map { "${it.label} (${it.packageName})" }.toTypedArray()
    val currentPkg = ReceiverWeather.getTargetAppPackage(context, appWidgetId)
    val checkedIndex = if (currentPkg == null) 0 else (apps.indexOfFirst { it.packageName == currentPkg } + 1).coerceAtLeast(0)

    android.app.AlertDialog.Builder(context)
        .setTitle("Chọn app khi chạm widget thời tiết")
        .setSingleChoiceItems(items, checkedIndex) { dialog, which ->
            val chosenPkg = if (which == 0) null else apps[which - 1].packageName
            ReceiverWeather.setTargetAppPackage(context, appWidgetId, chosenPkg)
            ReceiverWeather.updateAppWidget(context, AppWidgetManager.getInstance(context), appWidgetId)
            onChanged(chosenPkg)
            dialog.dismiss()
        }
        .setNegativeButton("Đóng", null)
        .show()
}

@Composable
private fun CalendarDayIcon(
    dayOfMonth: Int,
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.085f
            val topPad = size.height * 0.20f
            val bodySize = Size(size.width * 0.86f, size.height * 0.70f)
            val bodyOffset = Offset((size.width - bodySize.width) / 2f, topPad)

            drawRoundRect(
                color = tint,
                topLeft = bodyOffset,
                size = bodySize,
                cornerRadius = CornerRadius(size.width * 0.12f, size.width * 0.12f),
                style = Stroke(width = stroke)
            )
            val headerY = topPad + bodySize.height * 0.30f
            drawLine(
                color = tint,
                start = Offset(bodyOffset.x, headerY),
                end = Offset(bodyOffset.x + bodySize.width, headerY),
                strokeWidth = stroke
            )
            val hookW = size.width * 0.11f
            val hookH = size.height * 0.16f
            listOf(size.width * 0.30f, size.width * 0.70f).forEach { hx ->
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(hx - hookW / 2f, size.height * 0.05f),
                    size = Size(hookW, hookH),
                    cornerRadius = CornerRadius(hookW / 2f, hookW / 2f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = dayOfMonth.toString(),
            color = tint,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.offset(y = 3.dp)
        )
    }
}

@Composable
fun App() {
    val context = LocalContext.current
    val initialTab = (context as? ComponentActivity)?.intent?.getIntExtra("open_tab", 0) ?: 0
    var tab by rememberSaveable { mutableIntStateOf(initialTab) }
    val todayDay = remember { LunarCalendar.today().dayOfMonth }
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(Unit) {
        AppSync.onResume(scope, context)
        onPauseOrDispose { }
    }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.navigationBars)) {
            when (tab) {
                0 -> TodayScreen()
                1 -> EventsScreen()
                2 -> WidgetsScreen()
                else -> LockScreen()
            }
        }
        HorizontalDivider(color = Color(0xFF1E3A5F), thickness = 1.dp)
        NavigationBar(
            modifier = Modifier
                .background(FlatNavBg)
                .navigationBarsPadding()
                .height(64.dp),
            containerColor = FlatNavBg,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0)
        ) {
            listOf(
                Triple(R.drawable.tab_day, "Lịch", 0),
                Triple(R.drawable.tab_event, "Sự kiện", 1),
                Triple(R.drawable.tab_widget, "Widget", 2),
                Triple(R.drawable.tab_lock, "Màn khóa", 3)
            ).forEach { (icon, name, i) ->
                val selected = tab == i
                val tint = if (selected) FlatNavGold else Color(0xFFF8FAFC)
                NavigationBarItem(
                    selected = selected,
                    onClick = { tab = i },
                    icon = {
                        if (i == 0) {
                            CalendarDayIcon(dayOfMonth = todayDay, tint = tint)
                        } else {
                            Icon(painterResource(icon), null, Modifier.size(21.dp))
                        }
                    },
                    label = {
                        Text(
                            text = name,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = FlatNavGold,
                        selectedTextColor = FlatNavGold,
                        indicatorColor = Color.Transparent,
                        unselectedIconColor = Color(0xFFF8FAFC),
                        unselectedTextColor = Color(0xFFF8FAFC)
                    )
                )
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

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = FlatSheet,
        border = BorderStroke(1.dp, FlatSheetBorder),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Tóm tắt ngày",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = FlatInk
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showRatingInfo = !showRatingInfo },
                    contentAlignment = Alignment.Center
                ) {
                    Text("ⓘ", color = FlatRed, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (showRatingInfo) {
                Text(
                    text = "Đánh giá tổng hợp dựa trên Hoàng đạo/Hắc đạo, Nhị thập bát tú, Thập nhị kiến trừ và các ngày kỵ dân gian.",
                    color = FlatSub,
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
                                color = if (i < activeCount) ratingColor else Color(0xFFCBD5E1),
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
                        color = FlatSub,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = summary.ratingTitle,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = FlatInk
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(summary.subtitle, fontSize = 14.sp, color = FlatInk)
                Text(summary.adviceNote, fontSize = 14.sp, color = FlatSub)
            }

            HorizontalDivider(color = FlatSheetBorder)

            val labelWidth = 96.dp

            Row(Modifier.fillMaxWidth()) {
                Text("Nên làm", Modifier.width(labelWidth), color = FlatSub, fontSize = 14.sp)
                Text(summary.shouldDo, Modifier.weight(1f), color = FlatInk, fontSize = 14.sp)
            }

            Row(Modifier.fillMaxWidth()) {
                Text("Việc kỵ", Modifier.width(labelWidth), color = FlatSub, fontSize = 14.sp)
                Column(Modifier.weight(1f)) {
                    Text(
                        text = buildAnnotatedString {
                            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = FlatInk))
                            append(summary.avoidMain)
                            pop()
                            append(" ")
                            pushStyle(SpanStyle(color = FlatSub))
                            append(summary.avoidNote)
                            pop()
                        },
                        fontSize = 14.sp
                    )
                }
            }

            Row(Modifier.fillMaxWidth()) {
                Text("Ngày kỵ", Modifier.width(labelWidth), color = FlatSub, fontSize = 14.sp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (summary.badDays.isEmpty()) {
                        Text("Không phạm ngày kỵ lớn", color = FlatInk, fontSize = 14.sp)
                    } else {
                        Text(
                            text = summary.badDays.joinToString(", ") { it.first },
                            fontWeight = FontWeight.Bold,
                            color = FlatInk,
                            fontSize = 14.sp
                        )
                        Row(
                            modifier = Modifier.clickable { showMeaning = !showMeaning },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (showMeaning) "Ẩn ý nghĩa ⌃" else "Xem ý nghĩa ⌄",
                                color = FlatRed,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                        if (showMeaning) {
                            summary.badDays.forEach { (name, desc) ->
                                Text("• $name:$desc", color = FlatSub, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = FlatSheetBorder)

            Column(Modifier.fillMaxWidth().clickable { showAllHours = !showAllHours }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Giờ tốt", Modifier.width(labelWidth), color = FlatSub, fontSize = 14.sp)
                    Text(
                        text = buildAnnotatedString {
                            val firstParts = summary.goodHoursHighlight.first.split(" ")
                            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = FlatAmber))
                            append(firstParts.first())
                            pop()
                            if (firstParts.size > 1) {
                                pushStyle(SpanStyle(color = FlatSub))
                                append(" " + firstParts.drop(1).joinToString(" "))
                                pop()
                            }
                            append(" · ")
                            val secondParts = summary.goodHoursHighlight.second.split(" ")
                            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = FlatInk))
                            append(secondParts.first())
                            pop()
                            if (secondParts.size > 1) {
                                pushStyle(SpanStyle(color = FlatSub))
                                append(" " + secondParts.drop(1).joinToString(" "))
                                pop()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        fontSize = 14.sp
                    )
                    Text(if (showAllHours) "⌄" else "›", color = FlatSub, fontSize = 18.sp)
                }
                if (showAllHours) {
                    Spacer(Modifier.height(6.dp))
                    Row {
                        Spacer(Modifier.width(labelWidth))
                        Text("Tất cả: ${summary.allGoodHours}", color = FlatSub, fontSize = 13.sp)
                    }
                }
            }

            Column(Modifier.fillMaxWidth().clickable { showDirectionDetail = !showDirectionDetail }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Hướng tốt", Modifier.width(labelWidth), color = FlatSub, fontSize = 14.sp)
                    Text(
                        text = buildAnnotatedString {
                            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = FlatInk))
                            append(summary.goodDirections.first)
                            pop()
                            pushStyle(SpanStyle(color = FlatSub))
                            append(" (Hỷ Thần) · ")
                            pop()
                            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = FlatInk))
                            append(summary.goodDirections.second)
                            pop()
                            pushStyle(SpanStyle(color = FlatSub))
                            append(" (Tài Thần)")
                            pop()
                        },
                        modifier = Modifier.weight(1f),
                        fontSize = 14.sp
                    )
                    Text(if (showDirectionDetail) "⌄" else "›", color = FlatSub, fontSize = 18.sp)
                }
                if (showDirectionDetail) {
                    Spacer(Modifier.height(6.dp))
                    Row {
                        Spacer(Modifier.width(labelWidth))
                        Text("Xuất hành hướng Hỷ Thần đón may mắn, Tài Thần đón tài lộc.", color = FlatSub, fontSize = 13.sp)
                    }
                }
            }

            Row(Modifier.fillMaxWidth()) {
                Text("Tuổi xung", Modifier.width(labelWidth), color = FlatSub, fontSize = 14.sp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Ngày: ${summary.conflictDayAges}", color = FlatInk, fontSize = 14.sp)
                    Text("Tháng: ${summary.conflictMonthAges}", color = FlatInk, fontSize = 14.sp)
                }
            }

            val dayEvents = Store(context).events.filter { it.on(d) }
            val holidayName = LunarCalendar.holiday(d)
            if (dayEvents.isNotEmpty() || holidayName != null) {
                HorizontalDivider(color = FlatSheetBorder)
                holidayName?.let {
                    Text("Ngày lễ: $it", color = FlatGreen, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
                dayEvents.forEach {
                    Text("Sự kiện: ${it.name}", color = FlatGreen, fontSize = 14.sp)
                }
            }
        }
    }
}
