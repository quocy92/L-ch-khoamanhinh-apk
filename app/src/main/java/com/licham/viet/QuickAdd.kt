package com.licham.viet

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.saveable.rememberSaveable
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
    val today = LunarCalendar.today()
    var input by rememberSaveable { mutableStateOf("") }
    // Giá trị người dùng tự chọn được ưu tiên hơn giá trị hiểu từ câu gõ
    var pickedDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var pickedMinutes by rememberSaveable { mutableStateOf<Int?>(null) }
    val parsed = remember(input, today) { QuickParser.parse(input, today) }
    val date = pickedDay?.let(LocalDate::ofEpochDay) ?: parsed.date
    val minutes = pickedMinutes ?: parsed.hour?.let { it * 60 + parsed.minute }

    fun save() = onSave(Event(
        parsed.title.ifBlank { input.trim() }, date.dayOfMonth, date.monthValue, false, date.year, 7, false,
        if (parsed.reminder || minutes != null) setOf(0) else emptySet(),
        minutes?.div(60) ?: 8, minutes?.rem(60) ?: 0, "", System.currentTimeMillis()
    ))
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { save() }

    val red = Color(0xFFB00000)
    val border = BorderStroke(1.dp, Color(0xFFE3D5C3))
    val focus = remember { FocusRequester() }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFFFFF7EC)) {
            Column(Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState())
                .padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Mở màn hình là hiện bàn phím
                LaunchedEffect(Unit) { focus.requestFocus() }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClose, Modifier.size(44.dp), shape = CircleShape, border = border,
                        contentPadding = PaddingValues(0.dp)) { Text("‹", fontSize = 24.sp, color = Color.Black) }
                    Text("Tạo nhanh ghi chú", Modifier.padding(start = 14.dp), color = Color(0xFF5F5F5F),
                        fontSize = 19.sp, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(input, { input = it },
                    Modifier.fillMaxWidth().focusRequester(focus), minLines = 5, shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = Color(0xFFE3D5C3), focusedBorderColor = Color(0xFFE3D5C3)),
                    placeholder = { Text("“ Chủ nhật, đi xem phim...”", color = Color.Gray) })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({
                        DatePickerDialog(context, { _, y, m, d -> pickedDay = LocalDate.of(y, m + 1, d).toEpochDay() },
                            date.year, date.monthValue - 1, date.dayOfMonth).show()
                    }, Modifier.weight(1f), border = border) {
                        Text("%02d-%02d-%d".format(date.dayOfMonth, date.monthValue, date.year),
                            color = red, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton({
                        TimePickerDialog(context, { _, h, m -> pickedMinutes = h * 60 + m },
                            minutes?.div(60) ?: 8, minutes?.rem(60) ?: 0, true).show()
                    }, Modifier.weight(1f), border = border) {
                        Text(minutes?.let { "%02d:%02d".format(it / 60, it % 60) } ?: "Chọn giờ",
                            color = red, fontWeight = FontWeight.Bold)
                    }
                }
                Button({
                    if ((parsed.reminder || minutes != null) && Build.VERSION.SDK_INT >= 33)
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else save()
                }, Modifier.fillMaxWidth().height(48.dp), enabled = input.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = red)) {
                    Text("Xác nhận", fontSize = 16.sp)
                }
            }
        }
    }
}
