package com.licham.viet

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private val SOLID = listOf(0xFF1F2937, 0xFF14532D, 0xFF451A03, 0xFF1E3A8A, 0xFF7F1D1D, 0xFFF4F3EF, 0xFFFFFFFF)
val CardBorder = Color(0xFFE2E8F0)
val AppBgColor = Color(0xFF061529)

private val FlatRed = Color(0xFFDC2626)
private val FlatSheet = Color(0xFFF8FAFC)
private val FlatInk = Color(0xFF0F172A)
private val FlatSub = Color(0xFF64748B)
private val FlatOnDark = Color(0xFFF0F9FF)
private val FlatOnDarkSub = Color(0xFFCBD5E1)

@Composable
fun Choices(names: List<String>, selected: Int, onPick: (Int) -> Unit) =
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEachIndexed { i, name ->
            val active = i == selected
            val shape = RoundedCornerShape(14.dp)
            Box(
                modifier = Modifier
                    .clip(shape)
                    .background(if (active) GlassFillActive else GlassFillIdle)
                    .border(
                        width = if (active) 1.2.dp else 1.dp,
                        brush = if (active) GlassRimActive else GlassRimIdle,
                        shape = shape
                    )
                    .clickable { onPick(i) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = name,
                    fontSize = 14.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) GlassRed else GlassInk
                )
            }
        }
    }

@Composable
private fun Dot(color: Color, selected: Boolean, onClick: () -> Unit) = Box(
    Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(color)
        .border(
            width = if (selected) 2.5.dp else 1.dp,
            color = if (selected) FlatRed else CardBorder,
            shape = CircleShape
        )
        .clickable(onClick = onClick)
)

@Composable
private fun ThemeRow(selected: Int, onPick: (Int) -> Unit) {
    Text(
        "Màu nhấn: ${PALETTES[selected.coerceIn(PALETTES.indices)].name}",
        fontWeight = FontWeight.Medium,
        color = FlatOnDark
    )
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PALETTES.forEachIndexed { i, p -> Dot(Color(p.head), i == selected) { onPick(i) } }
    }
}

/** Lớp họa tiết trống đồng trong suốt để lộ BlueBronzeBackdrop từ MainActivity. */
@Composable
fun BronzeDrumBackground(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.bg_trong_dong),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .alpha(0.08f)
        )
        content()
    }
}

@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) = BronzeDrumBackground {
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
fun TodayScreen() {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var today by remember { mutableStateOf(LunarCalendar.today()) }
    var date by remember { mutableStateOf(today) }
    var version by remember { mutableIntStateOf(0) }
    var detail by remember { mutableStateOf(false) }
    var quick by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val sheet = remember(date, version) {
        Painter.sheet(context, date, 900, includeButtonArea = true).asImageBitmap()
    }
    val currentDate by rememberUpdatedState(date)

    LifecycleResumeEffect(Unit) {
        val now = LunarCalendar.today()
        if (date == today) date = now
        today = now
        version++
        onPauseOrDispose { }
    }

    BronzeDrumBackground {
        Column(Modifier.statusBarsPadding().verticalScroll(rememberScrollState())) {
            CalendarHeader(
                date, today,
                Color(PALETTES[store.theme.also { version }.coerceIn(PALETTES.indices)].head),
                store.events
            ) { date = it }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            var dragOffset = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { dragOffset = 0f },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffset += dragAmount
                                },
                                onDragEnd = {
                                    val threshold = 48.dp.toPx()
                                    if (dragOffset < -threshold) {
                                        date = currentDate.plusDays(1)
                                    } else if (dragOffset > threshold) {
                                        date = currentDate.minusDays(1)
                                    }
                                }
                            )
                        },
                    shape = RoundedCornerShape(24.dp),
                    color = FlatSheet,
                    border = BorderStroke(1.dp, CardBorder),
                    shadowElevation = 0.dp
                ) {
                    Box(contentAlignment = Alignment.BottomCenter) {
                        Image(
                            bitmap = sheet,
                            contentDescription = "Tờ lịch",
                            modifier = Modifier.fillMaxWidth().aspectRatio(5f / (6f * 1.13f))
                        )
                        Button(
                            onClick = { detail = true },
                            modifier = Modifier.padding(bottom = 14.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FlatRed,
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp)
                        ) {
                            Text("Xem chi tiết", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { quick = true },
                    shape = RoundedCornerShape(24.dp),
                    color = FlatSheet,
                    border = BorderStroke(1.dp, CardBorder),
                    shadowElevation = 0.dp
                ) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Text(
                            "Tạo nhanh sự kiện",
                            color = FlatInk,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "“Chủ nhật tuần này đi thăm ông bà…”",
                            color = FlatSub,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                Text("Mẫu tờ lịch", fontWeight = FontWeight.Medium, color = FlatOnDark)
                Choices(TEMPLATES, store.template.also { version }) { store.template = it; version++ }
                ThemeRow(store.theme.also { version }) { store.theme = it; version++ }
            }
        }
    }

    if (detail) FullScreen("Chi tiết ngày ${date.dayOfMonth}/${date.monthValue}", { detail = false }) {
        DayCard(date)
    }
    if (quick) QuickAdd({ quick = false }) { event ->
        store.events = store.events + event
        quick = false
        date = LocalDate.of(event.year, event.month, event.day)
        version++
        scope.launch(Dispatchers.Default) { Reminders.sync(context.applicationContext) }
    }
}

@Composable
fun LockScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { Store(context) }
    var version by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val (w, h) = remember { LockWallpaper.screenSize(context) }
    val preview = remember(version) {
        Painter.wallpaper(context, LunarCalendar.today(), 540, 540 * h / w).asImageBitmap()
    }
    fun change(block: () -> Unit) { block(); version++ }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)!!.use { input ->
                        store.photo.outputStream().use { input.copyTo(it) }
                    }
                }.isSuccess
            }
            if (ok) change { store.background = 3 } else message = "Không đọc được ảnh này."
        }
    }

    val style = remember(version) { store.style }
    LaunchedEffect(style) {
        if (style in 2..3) {
            withContext(Dispatchers.IO) { LockWeather.fetch(context) }
            version++
        }
    }

    Page {
        Text("Tờ lịch màn hình khoá", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = FlatOnDark)
        Surface(
            modifier = Modifier.align(Alignment.CenterHorizontally).height(440.dp),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, CardBorder),
            shadowElevation = 0.dp
        ) {
            Image(preview, "Xem trước", Modifier.fillMaxHeight())
        }
        key(version) {
            Text("Kiểu hiển thị", fontWeight = FontWeight.Medium, color = FlatOnDark)
            Choices(listOf("Tờ lịch đầy đủ", "Tối giản", "Thời tiết", "Sự kiện"), store.style) { change { store.style = it } }
            Text("Nền tờ lịch", fontWeight = FontWeight.Medium, color = FlatOnDark)
            Choices(listOf("Đặc", "Trong suốt", "Kính lỏng"), store.paper) { change { store.paper = it } }
            ThemeRow(store.theme) { change { store.theme = it } }
            val yearChi = (LunarCalendar.toLunar(LunarCalendar.today()).year + 8) % 12
            Text("Nền con giáp", fontWeight = FontWeight.Medium, color = FlatOnDark)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (-1..11).forEach { z ->
                    val chi = if (z < 0) yearChi else z
                    val picked = store.background == 0 && store.zodiac == z
                    Surface(
                        modifier = Modifier.clickable { change { store.zodiac = z; store.background = 0 } },
                        shape = RoundedCornerShape(16.dp),
                        color = if (picked) FlatRed else FlatSheet,
                        border = BorderStroke(1.dp, if (picked) FlatRed else CardBorder),
                        shadowElevation = 0.dp
                    ) {
                        Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(painterResource(ZODIAC_ART[chi]), ZODIAC[chi], Modifier.size(66.dp))
                            Text(
                                text = if (z < 0) "Năm nay" else ZODIAC[chi],
                                fontSize = 12.sp,
                                fontWeight = if (picked) FontWeight.Bold else FontWeight.Normal,
                                color = if (picked) Color.White else FlatInk
                            )
                        }
                    }
                }
            }
            Text("Nền màu", fontWeight = FontWeight.Medium, color = FlatOnDark)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SOLID.forEach { c ->
                    Dot(Color(c), store.background == 2 && store.color == c.toInt()) {
                        change { store.color = c.toInt(); store.background = 2 }
                    }
                }
            }
            Choices(listOf("Màu mẫu", "Ảnh của bạn"), if (store.background == 1) 0 else if (store.background == 3) 1 else -1) {
                if (it == 0) change { store.background = 1 }
                else picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            Text("Vị trí", fontWeight = FontWeight.Medium, color = FlatOnDark)
            Choices(listOf("Phía dưới", "Giữa màn hình"), if (store.center) 1 else 0) { change { store.center = it == 1 } }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = FlatSheet,
                border = BorderStroke(1.dp, CardBorder),
                shadowElevation = 0.dp
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tự đổi mỗi ngày (sau 0h00)", Modifier.weight(1f), color = FlatInk)
                    Switch(
                        checked = store.auto,
                        onCheckedChange = { change { store.auto = it } },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = FlatRed,
                            checkedBorderColor = FlatRed
                        )
                    )
                }
            }
        }
        Button(
            onClick = {
                busy = true
                scope.launch {
                    val ok = withContext(Dispatchers.Default) { LockWallpaper.apply(context) }
                    if (ok) Scheduler.schedule(context)
                    busy = false
                    message = if (ok) "Đã đặt màn hình khoá. Khoá máy để xem."
                    else "Máy này không cho phép ứng dụng đặt hình nền khoá."
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = FlatRed, contentColor = Color.White),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp)
        ) {
            Text("Đặt màn hình khoá", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Text(
            "Xiaomi, Oppo, Vivo… có thể đổi muộn khi bật tiết kiệm pin. Hãy cho phép ứng dụng chạy nền và tự khởi chạy.",
            fontSize = 13.sp,
            color = FlatOnDarkSub
        )
    }
    message?.let {
        AlertDialog(
            onDismissRequest = { message = null },
            containerColor = FlatSheet,
            shape = RoundedCornerShape(24.dp),
            text = { Text(it, color = FlatInk) },
            confirmButton = {
                TextButton({ message = null }) {
                    Text("OK", color = FlatRed, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
