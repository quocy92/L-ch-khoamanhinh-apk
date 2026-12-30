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
val CardBorder = Color(0xFFE5E7EB)
val AppBgColor = Color(0xFFFAF9F6)
private val SoftTintBg = Color(0xFFFEF2F2)
private val SoftTintBorder = Color(0xFFFCA5A5)
private val SoftTintText = Color(0xFF991B1B)

@Composable
fun Choices(names: List<String>, selected: Int, onPick: (Int) -> Unit) =
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEachIndexed { i, name ->
            val active = i == selected
            OutlinedButton(
                onClick = { onPick(i) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (active) 1.2.dp else 1.dp,
                    color = if (active) SoftTintBorder else CardBorder
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (active) SoftTintBg else Color.White,
                    contentColor = if (active) SoftTintText else Color(0xFF374151)
                )
            ) {
                Text(
                    text = name,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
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
            color = if (selected) SoftTintText else CardBorder,
            shape = CircleShape
        )
        .clickable(onClick = onClick)
)

@Composable
private fun ThemeRow(selected: Int, onPick: (Int) -> Unit) {
    Text(
        "Màu nhấn: ${PALETTES[selected.coerceIn(PALETTES.indices)].name}",
        fontWeight = FontWeight.Medium,
        color = Color(0xFF374151)
    )
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PALETTES.forEachIndexed { i, p -> Dot(Color(p.head), i == selected) { onPick(i) } }
    }
}

/** Nền trắng sứ #FAF9F6 kết hợp họa tiết Trống đồng siêu nhẹ (alpha = 0.09f) dùng chung cả 3 tab. */
@Composable
fun BronzeDrumBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(AppBgColor)
    ) {
        Image(
            painter = painterResource(R.drawable.bg_trong_dong),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .alpha(0.09f)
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, CardBorder, RoundedCornerShape(24.dp))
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
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Image(
                        bitmap = sheet,
                        contentDescription = "Tờ lịch",
                        modifier = Modifier.fillMaxWidth().aspectRatio(5f / (6f * 1.13f))
                    )
                    OutlinedButton(
                        onClick = { detail = true },
                        modifier = Modifier.padding(bottom = 14.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                    ) {
                        Text("Xem chi tiết", color = Color(0xFF111827), fontWeight = FontWeight.Medium)
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { quick = true },
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, CardBorder),
                    shadowElevation = 0.dp
                ) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Text(
                            "Tạo nhanh sự kiện",
                            color = Color(0xFF111827),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "“Chủ nhật tuần này đi thăm ông bà…”",
                            color = Color(0xFF6B7280),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                Text("Mẫu tờ lịch", fontWeight = FontWeight.Medium, color = Color(0xFF374151))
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

    Page {
        Text("Tờ lịch màn hình khoá", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Image(
            preview, "Xem trước",
            Modifier
                .align(Alignment.CenterHorizontally)
                .height(440.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, CardBorder, RoundedCornerShape(24.dp))
        )
        key(version) {
            Text("Kiểu hiển thị", fontWeight = FontWeight.Medium, color = Color(0xFF374151))
            Choices(listOf("Tờ lịch đầy đủ", "Tối giản"), if (store.minimal) 1 else 0) { change { store.minimal = it == 1 } }
            Text("Nền tờ lịch", fontWeight = FontWeight.Medium, color = Color(0xFF374151))
            Choices(listOf("Đặc", "Trong suốt"), if (store.clear) 1 else 0) { change { store.clear = it == 1 } }
            ThemeRow(store.theme) { change { store.theme = it } }
            val yearChi = (LunarCalendar.toLunar(LunarCalendar.today()).year + 8) % 12
            Text("Nền con giáp", fontWeight = FontWeight.Medium, color = Color(0xFF374151))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (-1..11).forEach { z ->
                    val chi = if (z < 0) yearChi else z
                    val picked = store.background == 0 && store.zodiac == z
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (picked) SoftTintBg else Color.Transparent)
                            .border(
                                width = if (picked) 1.2.dp else 0.dp,
                                color = if (picked) SoftTintBorder else Color.Transparent,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { change { store.zodiac = z; store.background = 0 } }
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painterResource(ZODIAC_ART[chi]),
                            ZODIAC[chi],
                            Modifier.size(66.dp)
                        )
                        Text(
                            text = if (z < 0) "Năm nay" else ZODIAC[chi],
                            fontSize = 12.sp,
                            fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (picked) SoftTintText else Color(0xFF374151)
                        )
                    }
                }
            }
            Text("Nền màu", fontWeight = FontWeight.Medium, color = Color(0xFF374151))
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
            Text("Vị trí", fontWeight = FontWeight.Medium, color = Color(0xFF374151))
            Choices(listOf("Phía dưới", "Giữa màn hình"), if (store.center) 1 else 0) { change { store.center = it == 1 } }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tự đổi mỗi ngày (sau 0h00)", Modifier.weight(1f), color = Color(0xFF111827))
                    Switch(
                        checked = store.auto,
                        onCheckedChange = { change { store.auto = it } },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = SoftTintText,
                            checkedTrackColor = SoftTintBg,
                            checkedBorderColor = SoftTintBorder
                        )
                    )
                }
            }
        }
        OutlinedButton(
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
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.2.dp, SoftTintBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = SoftTintBg,
                contentColor = SoftTintText
            ),
            enabled = !busy
        ) { Text("Đặt màn hình khoá", fontWeight = FontWeight.SemiBold, fontSize = 15.sp) }
        Text(
            "Xiaomi, Oppo, Vivo… có thể đổi muộn khi bật tiết kiệm pin. Hãy cho phép ứng dụng chạy nền và tự khởi chạy.",
            fontSize = 13.sp,
            color = Color(0xFF6B7280)
        )
    }
    message?.let {
        AlertDialog(
            onDismissRequest = { message = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(24.dp),
            text = { Text(it) },
            confirmButton = {
                TextButton({ message = null }) {
                    Text("OK", color = SoftTintText, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}
Hãy thận trọng khi sử dụng mã.

2. File EventsScreen.kt (Đã bỏ nút + Thêm sự kiện ở đáy màn hình)

kotlin
package com.licham.viet

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.time.LocalDate

/** Bỏ dấu để gõ "tet" vẫn tìm được "Tết". */
private fun plain(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
    .replace(Regex("\\p{Mn}+"), "").replace('đ', 'd')

private data class Upcoming(val event: Event, val date: LocalDate, val own: Boolean)

@Composable
fun EventsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { Store(context) }
    var events by remember { mutableStateOf(store.events) }
    var category by remember { mutableStateOf(-1) }
    var query by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Event?>(null) }
    val today = LunarCalendar.today()

    val all by produceState<List<Upcoming>?>(null, events, today) {
        value = withContext(Dispatchers.Default) {
            (events.map { it to true } + HOLIDAYS.map { it to false }).mapNotNull { (e, own) ->
                (0L..420L).asSequence().map { today.plusDays(it) }.firstOrNull { e.on(it) }
                    ?.let { Upcoming(e, it, own) }
            }.sortedBy { it.date }
        }
    }
    val shown = all?.filter {
        (category < 0 || it.event.type == category) && plain(it.event.name).contains(plain(query ?: ""))
    }

    fun save(list: List<Event>) {
        store.events = list
        events = list
        adding = false
        editing = null
        scope.launch(Dispatchers.Default) { Reminders.sync(context.applicationContext) }
    }

    BronzeDrumBackground {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "SỰ KIỆN",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = Color(0xFF111827)
                )
                TextButton({ adding = true }) {
                    Text("＋", fontSize = 24.sp, color = Color(0xFF991B1B))
                }
                TextButton({ query = if (query == null) "" else null }) {
                    Text(
                        if (query == null) "Tìm" else "Huỷ",
                        color = Color(0xFF374151),
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            query?.let { q ->
                OutlinedTextField(
                    value = q,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        unfocusedBorderColor = CardBorder
                    ),
                    placeholder = { Text("Tìm sự kiện...", color = Color(0xFF9CA3AF)) }
                )
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf(-1) + TYPE_ORDER).forEach { t ->
                    val selected = category == t
                    FilterChip(
                        selected = selected,
                        onClick = { category = t },
                        shape = RoundedCornerShape(14.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White,
                            labelColor = Color(0xFF374151),
                            selectedContainerColor = Color(0xFFFEF2F2),
                            selectedLabelColor = Color(0xFF991B1B)
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = CardBorder,
                            selectedBorderColor = Color(0xFFFCA5A5)
                        ),
                        label = { Text(if (t < 0) "Tất cả" else EVENT_TYPES[t]) }
                    )
                }
            }

            if (Build.VERSION.SDK_INT >= 31 && !Scheduler.canExact(context)) {
                TextButton({
                    context.startActivity(
                        Intent(
                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:${context.packageName}")
                        )
                    )
                }) { Text("Cho phép nhắc đúng giờ", color = Color(0xFF991B1B)) }
            }

            if (shown == null) {
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFF991B1B))
                }
            } else if (shown.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                    Text("Không có sự kiện nào.", color = Color(0xFF6B7280))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(shown) { item ->
                        val l = LunarCalendar.toLunar(item.date)
                        val left = item.date.toEpochDay() - today.toEpochDay()
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(enabled = item.own) { editing = item.event; adding = true },
                            shape = RoundedCornerShape(24.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, CardBorder),
                            shadowElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        item.event.name,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = Color(0xFF111827)
                                    )
                                    Text(
                                        text = if (left == 0L) "Hôm nay" else "$left ngày nữa",
                                        color = if (left == 0L) Color(0xFF991B1B) else Color(0xFF6B7280),
                                        fontWeight = if (left == 0L) FontWeight.SemiBold else FontWeight.Normal,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "%02d-%02d-%d".format(item.date.dayOfMonth, item.date.monthValue, item.date.year),
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = Color(0xFF111827)
                                    )
                                    Text(
                                        "${l.text.replace('/', '-')} âm lịch",
                                        color = Color(0xFF15803D),
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (adding) {
        val old = editing
        EventForm(
            old, today, if (category < 0) 0 else category,
            { adding = false; editing = null },
            { save(events - listOfNotNull(old).toSet()) }
        ) { e ->
            save(if (old == null) events + e else events.map { if (it == old) e else it })
        }
    }
}
