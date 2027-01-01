package com.licham.viet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

private val FlatRed = Color(0xFFDC2626)
private val FlatBrandBlue = Color(0xFF004AAD)
private val FlatNavBg = Color(0xFF004AAD)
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
        enableEdgeToEdge()
        setContent {
            val brandScheme = lightColorScheme(
                primary = FlatNavGold,
                onPrimary = FlatBrandBlue,
                primaryContainer = Color(0xFF1D63C4),
                onPrimaryContainer = Color.White,
                secondary = Color(0xFF38BDF8),
                background = FlatBrandBlue,
                surface = FlatBrandBlue,
                surfaceContainer = FlatBrandBlue,
                surfaceContainerLow = FlatBrandBlue,
                surfaceContainerLowest = FlatBrandBlue,
                surfaceContainerHigh = FlatBrandBlue,
                surfaceContainerHighest = FlatBrandBlue
            )
            MaterialTheme(colorScheme = brandScheme) {
                App()
            }
        }
    }
}

@Composable
fun App() {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var tab by remember { mutableIntStateOf(0) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var tick by remember { mutableIntStateOf(0) }
    var showDetail by remember { mutableStateOf(false) }

    val tabs = listOf("Lịch", "Sự kiện", "Widget", "Màn khóa")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlatBrandBlue)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(FlatBrandBlue)
                .statusBarsPadding()
                .consumeWindowInsets(WindowInsets.navigationBars)
        ) {
            when (tab) {
                0 -> TodayScreen(
                    store = store,
                    date = selectedDate,
                    tick = tick,
                    onChangeDate = { selectedDate = it },
                    onOpenDetail = { showDetail = true },
                    onQuickAddEvent = { tab = 1 },
                    onChanged = { tick++ }
                )
                1 -> EventsScreen(
                    store = store,
                    tick = tick,
                    onChanged = { tick++ }
                )
                2 -> WidgetsScreen(
                    store = store,
                    date = selectedDate,
                    tick = tick,
                    onChanged = { tick++ }
                )
                else -> LockScreen(
                    store = store,
                    date = selectedDate,
                    tick = tick,
                    onChanged = { tick++ }
                )
            }
        }

        NavigationBar(
            modifier = Modifier
                .fillMaxWidth()
                .background(FlatNavBg)
                .navigationBarsPadding()
                .height(70.dp),
            containerColor = FlatNavBg,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0)
        ) {
            tabs.forEachIndexed { index, label ->
                val selected = tab == index
                val contentColor = if (selected) FlatNavGold else Color.White.copy(alpha = 0.85f)
                NavigationBarItem(
                    selected = selected,
                    onClick = { tab = index },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = FlatNavGold,
                        selectedTextColor = FlatNavGold,
                        unselectedIconColor = Color.White.copy(alpha = 0.85f),
                        unselectedTextColor = Color.White.copy(alpha = 0.85f),
                        indicatorColor = Color.Transparent
                    ),
                    icon = {
                        when (index) {
                            0 -> CalendarDayIcon(
                                day = LocalDate.now().dayOfMonth,
                                color = contentColor
                            )
                            1 -> Icon(
                                Icons.Outlined.DateRange,
                                contentDescription = label,
                                modifier = Modifier.size(26.dp)
                            )
                            2 -> Icon(
                                Icons.Outlined.Menu,
                                contentDescription = label,
                                modifier = Modifier.size(26.dp)
                            )
                            else -> Icon(
                                Icons.Outlined.PhoneAndroid,
                                contentDescription = label,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    },
                    label = {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
    }

    if (showDetail) {
        DayDetailSheet(
            store = store,
            date = selectedDate,
            onDismiss = { showDetail = false }
        )
    }
}

@Composable
private fun CalendarDayIcon(day: Int, color: Color) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .border(1.8.dp, color, RoundedCornerShape(6.dp))
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = day.toString(),
            color = color,
            fontSize = 11.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun DayCard(
    store: Store,
    date: LocalDate,
    modifier: Modifier = Modifier,
    includeButtonArea: Boolean = false,
    onOpenDetail: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val sheetBitmap = remember(date, store.theme, store.template, includeButtonArea) {
        Painter.sheet(context, date, width = 900, includeButtonArea = includeButtonArea)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = FlatSheet,
        border = BorderStroke(1.dp, FlatSheetBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                bitmap = sheetBitmap.asImageBitmap(),
                contentDescription = "Tờ lịch",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
            )
            if (onOpenDetail != null) {
                OutlinedButton(
                    onClick = onOpenDetail,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = FlatInk
                    ),
                    modifier = Modifier.height(42.dp)
                ) {
                    Text("Xem chi tiết", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun TodayScreen(
    store: Store,
    date: LocalDate,
    tick: Int,
    onChangeDate: (LocalDate) -> Unit,
    onOpenDetail: () -> Unit,
    onQuickAddEvent: () -> Unit,
    onChanged: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(FlatBrandBlue),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            key(tick) {
                DayCard(
                    store = store,
                    date = date,
                    onOpenDetail = onOpenDetail
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = FlatSheet,
                border = BorderStroke(1.dp, FlatSheetBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onQuickAddEvent)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Tạo nhanh sự kiện",
                        color = FlatInk,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "“Chủ nhật tuần này đi thăm ông bà...”",
                        color = FlatSub,
                        fontSize = 13.sp
                    )
                }
            }
        }

        item {
            Text(
                text = "Mẫu tờ lịch",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TEMPLATES.forEachIndexed { idx, label ->
                    val active = store.template == idx
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(
                            width = if (active) 2.dp else 1.dp,
                            color = if (active) FlatRed else Color(0xFFCBD5E1)
                        ),
                        modifier = Modifier.clickable {
                            store.template = idx
                            onChanged()
                        }
                    ) {
                        Text(
                            text = label,
                            color = if (active) FlatRed else FlatInk,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp)
                        )
                    }
                }
            }
        }

        item {
            val pal = PALETTES[store.theme.coerceIn(PALETTES.indices)]
            Text(
                text = "Màu nhấn: ${pal.name}",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PALETTES.forEachIndexed { idx, item ->
                    val active = store.theme == idx
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(item.head))
                            .border(
                                width = if (active) 3.dp else 1.dp,
                                color = if (active) FlatNavGold else Color.White.copy(alpha = 0.7f),
                                shape = CircleShape
                            )
                            .clickable {
                                store.theme = idx
                                onChanged()
                            }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = { onChangeDate(date.minusDays(1)) },
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) { Text("Hôm qua") }
                OutlinedButton(
                    onClick = { onChangeDate(LocalDate.now()) },
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FlatNavGold)
                ) { Text("Hôm nay") }
                OutlinedButton(
                    onClick = { onChangeDate(date.plusDays(1)) },
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) { Text("Ngày mai") }
            }
        }
    }
}

@Composable
private fun EventsScreen(store: Store, tick: Int, onChanged: () -> Unit) {
    val events = remember(tick) { store.events }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(FlatBrandBlue),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Sự kiện",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
        items(events, key = { it.id }) { ev ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = FlatSheet,
                border = BorderStroke(1.dp, FlatSheetBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(ev.name, color = FlatInk, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (ev.lunar) "Âm lịch: ${ev.day}/${ev.month}" else "Dương lịch: ${ev.day}/${ev.month}",
                            color = FlatSub,
                            fontSize = 13.sp
                        )
                    }
                    IconButton(onClick = {
                        // Đảm bảo khớp API của Store hiện tại (nếu Store có deleteEvent(id) thì dùng trực tiếp)
                        runCatching {
                            val method = store.javaClass.methods.firstOrNull {
                                it.name in setOf("deleteEvent", "removeEvent", "delete") && it.parameterCount == 1
                            }
                            if (method != null) {
                                method.invoke(store, ev.id)
                            } else {
                                store.saveEvents(store.events.filterNot { it.id == ev.id })
                            }
                        }
                        onChanged()
                    }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Xóa", tint = FlatRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetsScreen(store: Store, date: LocalDate, tick: Int, onChanged: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlatBrandBlue)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Widget", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = FlatSheet,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Ngày đang chọn: ${date.dayOfMonth}/${date.monthValue}/${date.year}",
                    color = FlatInk,
                    fontWeight = FontWeight.SemiBold
                )
                Text("Đã cập nhật: $tick lần", color = FlatSub, fontSize = 13.sp)
                Button(
                    onClick = { onChanged() },
                    colors = ButtonDefaults.buttonColors(containerColor = FlatBrandBlue, contentColor = Color.White)
                ) {
                    Text("Làm mới xem trước")
                }
            }
        }
    }
}

@Composable
private fun LockScreen(store: Store, date: LocalDate, tick: Int, onChanged: () -> Unit) {
    val context = LocalContext.current
    val preview = remember(date, store.style, store.paper, store.theme, tick) {
        Painter.wallpaper(context, date, w = 540, h = 960)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlatBrandBlue)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(
            bitmap = preview.asImageBitmap(),
            contentDescription = "Xem trước màn hình khóa",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .weight(1f)
                .aspectRatio(9f / 16f)
                .clip(RoundedCornerShape(24.dp))
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to "Đặc", 1 to "Trong suốt", 2 to "Kính lỏng").forEach { (mode, label) ->
                val active = store.paper == mode
                OutlinedButton(
                    onClick = {
                        store.paper = mode
                        onChanged()
                    },
                    border = BorderStroke(1.dp, if (active) FlatNavGold else Color.White.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (active) FlatNavGold else Color.Transparent,
                        contentColor = if (active) FlatBrandBlue else Color.White
                    )
                ) {
                    Text(label)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayDetailSheet(store: Store, date: LocalDate, onDismiss: () -> Unit) {
    val lunar = remember(date) { LunarCalendar.toLunar(date) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = FlatSheet
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Chi tiết ngày ${date.dayOfMonth}/${date.monthValue}/${date.year}",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = FlatInk
            )
            Text("Âm lịch: ${lunar.text}", color = FlatGreen, fontWeight = FontWeight.Medium)
            Text("Can Chi ngày: ${LunarCalendar.canChiDay(date)}", color = FlatSub)
            Text("Giờ hoàng đạo: ${LunarCalendar.goodHours(date)}", color = FlatAmber)
            Spacer(Modifier.height(16.dp))
        }
    }
}
