package com.licham.viet

import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Build
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate

/** Khung toàn màn hình có nút đóng, dùng cho Tạo nhanh và Xem chi tiết. */
@Composable
fun FullScreen(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) =
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().imePadding().padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClose) { Text("✕", fontSize = 22.sp) }
                    Text(title, style = MaterialTheme.typography.titleLarge)
                }
                Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
            }
        }
    }

@Composable
fun QuickAdd(onClose: () -> Unit, onSave: (Event) -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var parsed by remember { mutableStateOf(false) }
    var reminder by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LunarCalendar.today()) }
    var hour by remember { mutableStateOf<Int?>(null) }
    var minute by remember { mutableStateOf(0) }
    var allDay by remember { mutableStateOf(false) }

    fun analyze() {
        val q = QuickParser.parse(input, LunarCalendar.today())
        title = q.title
        date = q.date
        hour = q.hour
        minute = q.minute
        reminder = q.reminder
        allDay = false
        parsed = true
    }

    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        it.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { said ->
            input = said
            analyze()
        }
    }

    fun save() {
        val time = if (allDay) null else hour
        onSave(Event(title.trim(), date.dayOfMonth, date.monthValue, false, date.year, 7, false,
            if (reminder || time != null) setOf(0) else emptySet(), time ?: 8, if (time == null) 0 else minute,
            "", System.currentTimeMillis()))
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { save() }

    val focus = remember { FocusRequester() }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
      Surface(Modifier.fillMaxSize(), color = Color(0xFFFFF7EC)) {
        Column(Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState())
            .padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Mở màn hình là hiện bàn phím
        LaunchedEffect(Unit) { focus.requestFocus() }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClose, Modifier.size(44.dp), shape = CircleShape,
                contentPadding = PaddingValues(0.dp)) { Text("‹", fontSize = 24.sp, color = Color.Black) }
            Text("Tạo nhanh ghi chú", Modifier.padding(start = 14.dp), color = Color(0xFF5F5F5F),
                fontSize = 19.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
        }
        OutlinedTextField(input, { input = it; parsed = false },
            Modifier.fillMaxWidth().focusRequester(focus), minLines = 4, shape = RoundedCornerShape(20.dp),
            placeholder = { Text("“ Chủ nhật, đi xem phim…”", color = Color.Gray) })
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton({ analyze() }, Modifier.weight(1f).height(46.dp), enabled = input.isNotBlank()) {
                Text("Chi tiết", fontSize = 17.sp)
            }
            OutlinedButton({
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                runCatching { speech.launch(intent) }.onFailure {
                    Toast.makeText(context, "Máy chưa có nhận dạng giọng nói.", Toast.LENGTH_SHORT).show()
                }
            }, Modifier.size(46.dp), shape = CircleShape, contentPadding = PaddingValues(0.dp)) {
                Icon(painterResource(R.drawable.ic_mic), "Nói", Modifier.size(22.dp), tint = Color.Black)
            }
        }
        if (parsed) {
            Choices(listOf("Sự kiện", "Nhắc nhở"), if (reminder) 1 else 0) { reminder = it == 1 }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text(if (reminder) "Nội dung nhắc" else "Tên sự kiện") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton({
                            DatePickerDialog(context, { _, y, m, d -> date = LocalDate.of(y, m + 1, d) },
                                date.year, date.monthValue - 1, date.dayOfMonth).show()
                        }, Modifier.weight(1f)) {
                            Text("%02d/%02d/%d".format(date.dayOfMonth, date.monthValue, date.year))
                        }
                        OutlinedButton({
                            TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour ?: 8, minute, true)
                                .show()
                        }, Modifier.weight(1f), enabled = !allDay) {
                            Text(hour?.let { "%02d:%02d".format(it, minute) } ?: "Chọn giờ")
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Cả ngày", Modifier.weight(1f))
                        Checkbox(allDay, { allDay = it })
                    }
                    if (reminder && (allDay || hour == null)) Text("Sẽ nhắc lúc 08:00.", color = Color.Gray)
                }
            }
            Button({
                val needsNotice = reminder || (!allDay && hour != null)
                if (needsNotice && Build.VERSION.SDK_INT >= 33)
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else save()
            }, Modifier.fillMaxWidth(), enabled = title.isNotBlank()) { Text("✓ Xác nhận và lưu") }
        }
        }
      }
    }
}
