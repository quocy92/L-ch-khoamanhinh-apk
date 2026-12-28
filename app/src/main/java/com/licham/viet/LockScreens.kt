package com.licham.viet

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
        .border(if (selected) 3.dp else 1.dp, if (selected) Color(0xFF00897B) else Color.Gray, CircleShape)
        .clickable(onClick = onClick))

@Composable
private fun ThemeRow(selected: Int, onPick: (Int) -> Unit) {
    Text("Màu: ${PALETTES[selected.coerceIn(PALETTES.indices)].name}")
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PALETTES.forEachIndexed { i, p -> Dot(Color(p.head), i == selected) { onPick(i) } }
    }
}

@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) = Surface(Modifier.fillMaxSize()) {
    Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
fun TodayScreen() {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var date by remember { mutableStateOf(LunarCalendar.today()) }
    var version by remember { mutableIntStateOf(0) }
    var adding by remember { mutableStateOf(false) }
    val sheet = remember(date, version) { Painter.sheet(context, date, 900).asImageBitmap() }

    Page {
        Image(sheet, "Tờ lịch", Modifier.fillMaxWidth().aspectRatio(5f / 6f))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            OutlinedButton({ date = date.minusDays(1) }) { Text("‹ Trước") }
            TextButton({ date = LunarCalendar.today() }) { Text("Hôm nay") }
            OutlinedButton({ date = date.plusDays(1) }) { Text("Sau ›") }
        }
        Text("Mẫu tờ lịch")
        Choices(TEMPLATES, store.template.also { version }) { store.template = it; version++ }
        ThemeRow(store.theme.also { version }) { store.theme = it; version++ }
        Button({ adding = true }, Modifier.fillMaxWidth()) { Text("Thêm sự kiện ngày ${date.dayOfMonth}/${date.monthValue}") }
        store.events.also { version }.forEachIndexed { i, e ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${e.name}: ${e.day}/${e.month}${if (e.lunar) " âm" else " dương"}", Modifier.weight(1f))
                TextButton({ store.events = store.events.filterIndexed { j, _ -> j != i }; version++ }) { Text("Xoá") }
            }
        }
    }

    if (adding) {
        var name by remember { mutableStateOf("") }
        var lunar by remember { mutableStateOf(0) }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text("Sự kiện hằng năm") },
            text = {
                Column {
                    OutlinedTextField(name, { name = it }, label = { Text("Tên") }, singleLine = true)
                    Choices(listOf("Dương lịch", "Âm lịch"), lunar) { lunar = it }
                }
            },
            confirmButton = {
                TextButton({
                    val l = LunarCalendar.toLunar(date)
                    store.events = store.events + Event(name.replace('\t', ' ').trim(),
                        if (lunar == 1) l.day else date.dayOfMonth,
                        if (lunar == 1) l.month else date.monthValue, lunar == 1)
                    adding = false
                    version++
                }, enabled = name.isNotBlank()) { Text("Lưu") }
            },
            dismissButton = { TextButton({ adding = false }) { Text("Huỷ") } })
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
        Text("Tờ lịch màn hình khoá", style = MaterialTheme.typography.titleLarge)
        Image(preview, "Xem trước", Modifier.align(Alignment.CenterHorizontally).height(440.dp))
        key(version) {
            Text("Kiểu hiển thị")
            Choices(listOf("Tờ lịch đầy đủ", "Tối giản"), if (store.minimal) 1 else 0) { change { store.minimal = it == 1 } }
            Text("Nền tờ lịch")
            Choices(listOf("Đặc", "Trong suốt"), if (store.clear) 1 else 0) { change { store.clear = it == 1 } }
            ThemeRow(store.theme) { change { store.theme = it } }
            Text("Nền con giáp")
            val zodiacNames = listOf("Năm nay") + ZODIAC.map { "${it.second} ${it.first}" }
            Choices(zodiacNames, if (store.background == 0) store.zodiac + 1 else -1) {
                change { store.zodiac = it - 1; store.background = 0 }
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
