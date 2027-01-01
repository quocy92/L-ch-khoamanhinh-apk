package com.licham.viet

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Build
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate

private val FlatRed = Color(0xFFDC2626)
private val FlatBgDark = Color(0xFF061529)
private val FlatSheet = Color(0xFFF8FAFC)
private val FlatBorder = Color(0xFFE2E8F0)
private val FlatInk = Color(0xFF0F172A)
private val FlatSub = Color(0xFF64748B)
private val FlatOnDark = Color(0xFFF0F9FF)

@Composable
private fun FlatActionSurface(
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier.then(
            if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = shape,
        color = if (active) FlatRed else FlatSheet,
        border = BorderStroke(1.dp, if (active) FlatRed else FlatBorder),
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier.padding(contentPadding),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/** Khung toàn màn hình nền phẳng đục, dùng cho Xem chi tiết. */
@Composable
fun FullScreen(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) =
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = FlatBgDark,
            shadowElevation = 0.dp
        ) {
            BronzeDrumBackground {
                Column(
                    Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FlatActionSurface(
                            shape = CircleShape,
                            onClick = onClose,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("✕", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = FlatInk)
                        }
                        Text(
                            title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = FlatOnDark
                        )
                    }
                    Column(
                        Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = content
                    )
                }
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
        onSave(
            Event(
                title.trim(), date.dayOfMonth, date.monthValue, false, date.year, 7, false,
                if (reminder || time != null) setOf(0) else emptySet(), time ?: 8, if (time == null) 0 else minute,
                "", System.currentTimeMillis()
            )
        )
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { save() }

    val focus = remember { FocusRequester() }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = FlatBgDark,
            shadowElevation = 0.dp
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LaunchedEffect(Unit) { focus.requestFocus() }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FlatActionSurface(
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        onClick = onClose,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("‹", fontSize = 24.sp, color = FlatInk)
                    }
                    Text(
                        "Tạo nhanh sự kiện",
                        Modifier.padding(start = 14.dp),
                        color = FlatOnDark,
                        fontSize = 19.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it; parsed = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focus),
                    minLines = 4,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = FlatSheet,
                        unfocusedContainerColor = FlatSheet,
                        focusedBorderColor = FlatRed,
                        unfocusedBorderColor = FlatBorder,
                        focusedTextColor = FlatInk,
                        unfocusedTextColor = FlatInk,
                        cursorColor = FlatRed
                    ),
                    placeholder = { Text("“Chủ nhật, đi xem phim…”", color = FlatSub) }
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val canAnalyze = input.isNotBlank()
                    FlatActionSurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        active = canAnalyze,
                        enabled = canAnalyze,
                        shape = RoundedCornerShape(14.dp),
                        onClick = { analyze() }
                    ) {
                        Text(
                            "Chi tiết",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (canAnalyze) Color.White else FlatSub
                        )
                    }
                    FlatActionSurface(
                        modifier = Modifier.size(46.dp),
                        shape = CircleShape,
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                            runCatching { speech.launch(intent) }.onFailure {
                                Toast.makeText(context, "Máy chưa có nhận dạng giọng nói.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(painterResource(R.drawable.ic_mic), "Nói", Modifier.size(22.dp), tint = FlatInk)
                    }
                }

                if (parsed) {
                    Choices(listOf("Sự kiện", "Nhắc nhở"), if (reminder) 1 else 0) { reminder = it == 1 }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = FlatSheet,
                        border = BorderStroke(1.dp, FlatBorder),
                        shadowElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    focusedBorderColor = FlatRed,
                                    unfocusedBorderColor = FlatBorder,
                                    focusedTextColor = FlatInk,
                                    unfocusedTextColor = FlatInk,
                                    focusedLabelColor = FlatRed,
                                    unfocusedLabelColor = FlatSub
                                ),
                                label = { Text(if (reminder) "Nội dung nhắc" else "Tên sự kiện") }
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FlatActionSurface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    onClick = {
                                        DatePickerDialog(
                                            context,
                                            { _, y, m, d -> date = LocalDate.of(y, m + 1, d) },
                                            date.year,
                                            date.monthValue - 1,
                                            date.dayOfMonth
                                        ).show()
                                    }
                                ) {
                                    Text(
                                        "%02d/%02d/%d".format(date.dayOfMonth, date.monthValue, date.year),
                                        color = FlatInk,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                FlatActionSurface(
                                    modifier = Modifier.weight(1f),
                                    enabled = !allDay,
                                    shape = RoundedCornerShape(12.dp),
                                    onClick = {
                                        TimePickerDialog(
                                            context,
                                            { _, h, m -> hour = h; minute = m },
                                            hour ?: 8,
                                            minute,
                                            true
                                        ).show()
                                    }
                                ) {
                                    Text(
                                        hour?.let { "%02d:%02d".format(it, minute) } ?: "Chọn giờ",
                                        color = if (!allDay) FlatInk else FlatSub,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Cả ngày", Modifier.weight(1f), color = FlatInk)
                                Checkbox(
                                    checked = allDay,
                                    onCheckedChange = { allDay = it },
                                    colors = CheckboxDefaults.colors(checkedColor = FlatRed)
                                )
                            }
                            if (reminder && (allDay || hour == null)) {
                                Text("Sẽ nhắc lúc 08:00.", color = FlatSub, fontSize = 13.sp)
                            }
                        }
                    }

                    val canSave = title.isNotBlank()
                    FlatActionSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        active = canSave,
                        enabled = canSave,
                        shape = RoundedCornerShape(16.dp),
                        onClick = {
                            val needsNotice = reminder || (!allDay && hour != null)
                            if (needsNotice && Build.VERSION.SDK_INT >= 33)
                                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else save()
                        }
                    ) {
                        Text(
                            "✓ Xác nhận và lưu",
                            fontWeight = FontWeight.Bold,
                            color = if (canSave) Color.White else FlatSub
                        )
                    }
                }
            }
        }
    }
}
```[cite: 18]

---

### 2. `DayCard` trong `MainActivity_3.kt`
Đổi `Surface` của `DayCard` sang nền phẳng sáng `#F8FAFC` + chữ tối để khi mở trong `FullScreen` tương phản rõ:
```kotlin
    val labelColor = Color(0xFF475569)
    val valueColor = Color(0xFF0F172A)
    val greenAccent = Color(0xFF15803D)
    val highlightOrange = Color(0xFFB45309)
    val redAccent = Color(0xFFDC2626)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 0.dp
    ) {