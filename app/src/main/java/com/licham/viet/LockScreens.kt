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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.sin

private val SOLID = listOf(0xFF263238, 0xFF0F3D33, 0xFF3E2723, 0xFF1A237E, 0xFF7F0000, 0xFFEFE3C8, 0xFFFFFFFF)

@Composable
fun Choices(names: List<String>, selected: Int, onPick: (Int) -> Unit) =
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEachIndexed { i, name ->
            if (i == selected) Button({ onPick(i) }) { Text(name) }
            else OutlinedButton({ onPick(i) }) { Text(name) }
        }
    }

@Composable
private fun Dot(color: Color, selected: Boolean, onClick: () -> Unit) = Box(
    Modifier.size(42.dp).clip(CircleShape).background(color)
        .border(if (selected) 3.dp else 1.dp, if (selected) Color(0xFFB71C1C) else Color.Gray, CircleShape)
        .clickable(onClick = onClick))

@Composable
private fun ThemeRow(selected: Int, onPick: (Int) -> Unit) {
    Text("Màu: ${PALETTES[selected.coerceIn(PALETTES.indices)].name}")
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PALETTES.forEachIndexed { i, p -> Dot(Color(p.head), i == selected) { onPick(i) } }
    }
}

@Composable
private fun SheetBgRow(selected: Int, onPick: (Int) -> Unit) {
    Text("Hình nền tờ lịch")
    Choices(SHEET_BGS, selected) { onPick(it) }
}

@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) = Surface(Modifier.fillMaxSize()) {
    Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

/** Vẽ mặt Trống đồng Đông Sơn chìm nhẹ làm nền App. */
private fun DrawScope.drawBronzeDrum(center: Offset, maxR: Float) {
    val lineGold = Color(0x22B8860B)
    val fillGold = Color(0x16D4AF37)

    // 1. Mặt trời 12 cánh ở tâm trống đồng
    val sunR = maxR * 0.14f
    val rayR = maxR * 0.25f
    drawCircle(fillGold, sunR, center)
    drawCircle(lineGold, sunR, center, style = Stroke(width = 1.5.dp.toPx()))
    val starPath = Path()
    for (i in 0 until 24) {
        val angle = Math.toRadians(i * 15.0 - 90.0)
        val r = if (i % 2 == 0) rayR else sunR * 1.15f
        val px = center.x + (cos(angle) * r).toFloat()
        val py = center.y + (sin(angle) * r).toFloat()
        if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
    }
    starPath.close()
    drawPath(starPath, fillGold)
    drawPath(starPath, lineGold, style = Stroke(width = 1.dp.toPx()))

    // 2. Các vòng hoa văn đồng tâm đặc trưng
    val rings = listOf(0.28f, 0.36f, 0.48f, 0.56f, 0.72f, 0.80f, 0.94f, 1.0f)
    rings.forEachIndexed { idx, ratio ->
        drawCircle(
            color = lineGold,
            radius = maxR * ratio,
            center = center,
            style = Stroke(width = if (idx % 2 == 0) 1.5.dp.toPx() else 1.dp.toPx())
        )
    }

    // 3. Họa tiết răng cưa & vạch tia ở vành giữa
    for (i in 0 until 36) {
        val a = Math.toRadians(i * 10.0)
        drawLine(
            color = lineGold,
            start = Offset(center.x + (cos(a) * maxR * 0.36f).toFloat(), center.y + (sin(a) * maxR * 0.36f).toFloat()),
            end = Offset(center.x + (cos(a) * maxR * 0.48f).toFloat(), center.y + (sin(a) * maxR * 0.48f).toFloat()),
            strokeWidth = 1.dp.toPx()
        )
    }

    // 4. Vòng chim Lạc / họa tiết cách điệu chạy ngược chiều kim đồng hồ
    for (i in 0 until 12) {
        val a = Math.toRadians(i * 30.0)
        val bx = center.x + (cos(a) * maxR * 0.64f).toFloat()
        val by = center.y + (sin(a) * maxR * 0.64f).toFloat()
        val tangent = a + Math.PI / 2
        val len = maxR * 0.06f
        drawLine(
            color = lineGold,
            start = Offset(bx - (cos(tangent) * len).toFloat(), by - (sin(tangent) * len).toFloat()),
            end = Offset(bx + (cos(tangent) * len).toFloat(), by + (sin(tangent) * len).toFloat()),
            strokeWidth = 2.dp.toPx()
        )
        drawCircle(fillGold, maxR * 0.018f, Offset(bx, by))
    }

    // 5. Vành chấm tròn nổi ngoài cùng
    for (i in 0 until 48) {
        val a = Math.toRadians(i * 7.5)
        drawCircle(
            color = lineGold,
            radius = 2.dp.toPx(),
            center = Offset(center.x + (cos(a) * maxR * 0.87f).toFloat(), center.y + (sin(a) * maxR * 0.87f).toFloat())
        )
    }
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
    val sheet = remember(date, version) { Painter.sheet(context, date, 900, flatBottom = true).asImageBitmap() }

    val sheetPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)!!.use { input ->
                        Painter.sheetPhotoFile(context).outputStream().use { input.copyTo(it) }
                    }
                }.isSuccess
            }
            if (ok) {
                Painter.setSheetBg(context, 4)
                version++
            }
        }
    }

    LifecycleResumeEffect(Unit) {
        val now = LunarCalendar.today()
        if (date == today) date = now
        today = now
        version++
        onPauseOrDispose { }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFFF5E4), Color(0xFFFFF9EE), Color(0xFFFBE9D7))
                )
            )
    ) {
        // Nền Trống đồng Đông Sơn chìm sang trọng
        Canvas(Modifier.fillMaxSize()) {
            drawBronzeDrum(
                center = Offset(size.width * 0.5f, size.height * 0.56f),
                maxR = size.width * 0.58f
            )
        }

        Column(Modifier.statusBarsPadding().verticalScroll(rememberScrollState())) {
            CalendarHeader(date, today, Color(PALETTES[store.theme.also { version }.coerceIn(PALETTES.indices)].head),
                store.events) { date = it }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val paper = Color(PALETTES[store.theme.also { version }.coerceIn(PALETTES.indices)].paper)
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(paper),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(sheet, "Tờ lịch", Modifier.fillMaxWidth().aspectRatio(5f / 6f))
                    OutlinedButton({ detail = true }, Modifier.padding(top = 4.dp, bottom = 12.dp),
                        border = BorderStroke(1.dp, Color(0xFFD9785A))) {
                        Text("Xem chi tiết", color = Color.Black, fontFamily = FontFamily.Serif)
                    }
                }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xFFF3E5D8))
                    .clickable { quick = true }.padding(horizontal = 24.dp, vertical = 14.dp)) {
                    Text("Tạo nhanh ", color = Color(0xFF4E261E), fontSize = 17.sp,
                        fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                    Text("“ Chủ nhật, đi xem phim…”", color = Color(0xFF7A5248), fontSize = 16.sp,
                        modifier = Modifier.padding(start = 6.dp, top = 4.dp))
                }
                Text("Mẫu tờ lịch")
                Choices(TEMPLATES, store.template.also { version }) { store.template = it; version++ }
                ThemeRow(store.theme.also { version }) { store.theme = it; version++ }
                SheetBgRow(Painter.getSheetBg(context).also { version }) { mode ->
                    if (mode == 4) {
                        sheetPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    } else {
                        Painter.setSheetBg(context, mode)
                        version++
                    }
                }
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

    val sheetPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)!!.use { input ->
                        Painter.sheetPhotoFile(context).outputStream().use { input.copyTo(it) }
                    }
                }.isSuccess
            }
            if (ok) {
                Painter.setSheetBg(context, 4)
                version++
            } else message = "Không đọc được ảnh này."
        }
    }

    Page {
        Text("Tờ lịch màn hình khoá", style = MaterialTheme.typography.titleLarge)
        Image(preview, "Xem trước", Modifier.align(Alignment.CenterHorizontally).height(440.dp))
        key(version) {
            Text("Kiểu hiển thị")
            Choices(listOf("Tờ lịch đầy đủ", "Tối giản"), if (store.minimal) 1 else 0) { change { store.minimal = it == 1 } }
            Text("Nền tờ lịch")
            Choices(listOf("Đặc", "Trong suốt"), if (store.clear) 1 else 0) { change { store.clear = it == 1 } }
            ThemeRow(store.theme) { change { store.theme = it } }
            SheetBgRow(Painter.getSheetBg(context)) { mode ->
                if (mode == 4) {
                    sheetPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                } else {
                    Painter.setSheetBg(context, mode)
                    version++
                }
            }
            val yearChi = (LunarCalendar.toLunar(LunarCalendar.today()).year + 8) % 12
            Text("Nền con giáp")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (-1..11).forEach { z ->
                    val chi = if (z < 0) yearChi else z
                    val picked = store.background == 0 && store.zodiac == z
                    Column(Modifier.clickable { change { store.zodiac = z; store.background = 0 } },
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(painterResource(ZODIAC_ART[chi]), ZODIAC[chi], Modifier.size(72.dp)
                            .border(if (picked) 3.dp else 0.dp, if (picked) Color(0xFFB71C1C) else Color.Transparent,
                                RoundedCornerShape(14.dp)).padding(3.dp))
                        Text(if (z < 0) "Năm nay" else ZODIAC[chi])
                    }
                }
            }
            Text("Nền màu")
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
            Text("Vị trí")
            Choices(listOf("Phía dưới", "Giữa màn hình"), if (store.center) 1 else 0) { change { store.center = it == 1 } }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tự đổi mỗi ngày (sau 0h00)", Modifier.weight(1f))
                Switch(store.auto, { change { store.auto = it } })
            }
        }
        Button({
            busy = true
            scope.launch {
                val ok = withContext(Dispatchers.Default) { LockWallpaper.apply(context) }
                if (ok) Scheduler.schedule(context)
                busy = false
                message = if (ok) "Đã đặt màn hình khoá. Khoá máy để xem."
                else "Máy này không cho phép ứng dụng đặt hình nền khoá."
            }
        }, Modifier.fillMaxWidth(), enabled = !busy) { Text("Đặt màn hình khoá") }
        Text("Xiaomi, Oppo, Vivo… có thể đổi muộn khi bật tiết kiệm pin. Hãy cho phép ứng dụng chạy nền và tự khởi chạy.")
    }
    message?.let {
        AlertDialog(onDismissRequest = { message = null }, text = { Text(it) },
            confirmButton = { TextButton({ message = null }) { Text("OK") } })
    }
}
