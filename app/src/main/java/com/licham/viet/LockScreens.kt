package com.licham.viet

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import kotlinx.coroutines.withContext
import java.time.LocalDate

private val SOLID = listOf(0xFF1F2937, 0xFF14532D, 0xFF451A03, 0xFF1E3A8A, 0xFF7F1D1D, 0xFFF4F3EF, 0xFFFFFFFF)
val CardBorder = Color(0x38FFFFFF)
val AppBgColor = Color(0xFF061529)

private val GlassAccent = Color(0xFF7DD3FC)
private val GlassInk = Color(0xFFF0F9FF)
private val GlassSub = Color(0xCCFFFFFF)
private val GlassRimActive = Brush.verticalGradient(
    listOf(Color(0xE6FFFFFF), GlassAccent.copy(alpha = 0.70f), Color(0x33FFFFFF))
)
private val GlassRimIdle = Brush.verticalGradient(
    listOf(Color(0x66FFFFFF), Color(0x1EFFFFFF))
)
private val GlassFillActive = Brush.linearGradient(
    listOf(Color(0x33FFFFFF), Color(0x14FFFFFF))
)
private val GlassFillIdle = Brush.linearGradient(
    listOf(Color(0x1CFFFFFF), Color(0x08FFFFFF))
)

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
                        width = if (active) 1.3.dp else 1.dp,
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
                    color = if (active) GlassAccent else GlassInk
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
            color = if (selected) GlassAccent else CardBorder,
            shape = CircleShape
        )
        .clickable(onClick = onClick)
)

@Composable
private fun ThemeRow(selected: Int, onPick: (Int) -> Unit) {
    Text(
        "Màu nhấn: ${PALETTES[selected.coerceIn(PALETTES.indices)].name}",
        fontWeight = FontWeight.Medium,
        color = GlassInk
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
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFF071A33).copy(alpha = 0.85f)
                        )
                    ) {
                        Text("Xem chi tiết", color = GlassInk, fontWeight = FontWeight.SemiBold)
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { quick = true },
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CardBorder),
                    shadowElevation = 0.dp
                ) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Text(
                            "Tạo nhanh sự kiện",
                            color = GlassInk,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "“Chủ nhật tuần này đi thăm ông bà…”",
                            color = GlassSub,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                Text("Mẫu tờ lịch", fontWeight = FontWeight.Medium, color = GlassInk)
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
fun DayCard(d: LocalDate) {
    val context = LocalContext.current
    val summary = remember(d) { LunarCalendar.daySummary(d) }
    val ratingColor = Color(summary.ratingColor)
    var showMeaning by remember(d) { mutableStateOf(false) }
    var showAllHours by remember(d) { mutableStateOf(false) }
    var showDirectionDetail by remember(d) { mutableStateOf(false) }
    var showRatingInfo by remember { mutableStateOf(false) }

    val labelColor = GlassSub
    val valueColor = GlassInk
    val greenAccent = Color(0xFF4ADE80)
    val highlightOrange = Color(0xFFFBBF24)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, CardBorder),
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
                    Text("ⓘ", color = GlassAccent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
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
                                color = if (i < activeCount) ratingColor else Color.White.copy(alpha = 0.20f),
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
                        letterSpacing = 0.8.sp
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

            HorizontalDivider(color = CardBorder)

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
                                color = GlassAccent,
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

            HorizontalDivider(color = CardBorder)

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
                HorizontalDivider(color = CardBorder)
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
        Text("Tờ lịch màn hình khoá", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = GlassInk)
        Image(
            preview, "Xem trước",
            Modifier
                .align(Alignment.CenterHorizontally)
                .height(440.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, CardBorder, RoundedCornerShape(24.dp))
        )
        key(version) {
            Text("Kiểu hiển thị", fontWeight = FontWeight.Medium, color = GlassInk)
            Choices(listOf("Tờ lịch đầy đủ", "Tối giản", "Thời tiết", "Sự kiện"), store.style) { change { store.style = it } }
            Text("Nền tờ lịch", fontWeight = FontWeight.Medium, color = GlassInk)
            Choices(listOf("Đặc", "Trong suốt", "Kính lỏng"), store.paper) { change { store.paper = it } }
            ThemeRow(store.theme) { change { store.theme = it } }
            val yearChi = (LunarCalendar.toLunar(LunarCalendar.today()).year + 8) % 12
            Text("Nền con giáp", fontWeight = FontWeight.Medium, color = GlassInk)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (-1..11).forEach { z ->
                    val chi = if (z < 0) yearChi else z
                    val picked = store.background == 0 && store.zodiac == z
                    val tileShape = RoundedCornerShape(16.dp)
                    Column(
                        Modifier
                            .clip(tileShape)
                            .background(brush = if (picked) GlassFillActive else GlassFillIdle)
                            .border(
                                width = if (picked) 1.3.dp else 1.dp,
                                brush = if (picked) GlassRimActive else GlassRimIdle,
                                shape = tileShape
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
                            fontWeight = if (picked) FontWeight.Bold else FontWeight.Normal,
                            color = if (picked) GlassAccent else GlassInk
                        )
                    }
                }
            }
            Text("Nền màu", fontWeight = FontWeight.Medium, color = GlassInk)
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
            Text("Vị trí", fontWeight = FontWeight.Medium, color = GlassInk)
            Choices(listOf("Phía dưới", "Giữa màn hình"), if (store.center) 1 else 0) { change { store.center = it == 1 } }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tự đổi mỗi ngày (sau 0h00)", Modifier.weight(1f), color = GlassInk)
                    Switch(
                        checked = store.auto,
                        onCheckedChange = { change { store.auto = it } },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF061529),
                            checkedTrackColor = GlassAccent,
                            checkedBorderColor = GlassAccent
                        )
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(GlassFillActive)
                .border(1.2.dp, GlassRimActive, RoundedCornerShape(16.dp))
                .clickable(enabled = !busy) {
                    busy = true
                    scope.launch {
                        val ok = withContext(Dispatchers.Default) { LockWallpaper.apply(context) }
                        if (ok) Scheduler.schedule(context)
                        busy = false
                        message = if (ok) "Đã đặt màn hình khoá. Khoá máy để xem."
                        else "Máy này không cho phép ứng dụng đặt hình nền khoá."
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Đặt màn hình khoá",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = if (busy) GlassSub else GlassAccent
            )
        }
        Text(
            "Xiaomi, Oppo, Vivo… có thể đổi muộn khi bật tiết kiệm pin. Hãy cho phép ứng dụng chạy nền và tự khởi chạy.",
            fontSize = 13.sp,
            color = GlassSub
        )
    }
    message?.let {
        AlertDialog(
            onDismissRequest = { message = null },
            containerColor = Color(0xFF0A2240),
            shape = RoundedCornerShape(24.dp),
            text = { Text(it, color = GlassInk) },
            confirmButton = {
                TextButton({ message = null }) {
                    Text("OK", color = GlassAccent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
