package com.licham.viet

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate
import java.time.YearMonth

@Composable
private fun Title(text: String) = Text(text, color = Color.Gray, fontWeight = FontWeight.Bold)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chips(names: List<String>, selected: (Int) -> Boolean, onPick: (Int) -> Unit) =
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEachIndexed { i, name ->
            if (selected(i)) Button({ onPick(i) }) { Text(name) }
            else OutlinedButton({ onPick(i) }) { Text(name) }
        }
    }

@Composable
private fun Stepper(label: String, value: Int, range: IntRange, modifier: Modifier, onChange: (Int) -> Unit) =
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color.Gray)
        Row(verticalAlignment = Alignment.CenterVertically) {
            fun step(by: Int) = onChange(if (value + by > range.last) range.first
                else if (value + by < range.first) range.last else value + by)
            TextButton({ step(-1) }, Modifier.width(36.dp), contentPadding = PaddingValues(0.dp)) {
                Text("−", fontSize = 24.sp)
            }
            Text("$value", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            TextButton({ step(1) }, Modifier.width(36.dp), contentPadding = PaddingValues(0.dp)) {
                Text("+", fontSize = 24.sp)
            }
        }
    }

@Composable
fun EventForm(initial: Event?, date: LocalDate, newType: Int, onClose: () -> Unit,
              onDelete: () -> Unit, onSave: (Event) -> Unit) {
    val context = LocalContext.current
    val start = LunarCalendar.toLunar(date)
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: newType) }
    var lunar by remember { mutableStateOf(initial?.lunar ?: true) }
    var day by remember { mutableStateOf(initial?.day ?: start.day) }
    var month by remember { mutableStateOf(initial?.month ?: start.month) }
    var year by remember { mutableStateOf(initial?.year ?: start.year) }
    var every by remember { mutableStateOf(initial?.let { if (it.repeat) it.every else 0 } ?: 4) }
    var remind by remember { mutableStateOf(initial?.remind ?: setOf(0)) }
    var hour by remember { mutableStateOf(initial?.hour ?: 8) }
    var minute by remember { mutableStateOf(initial?.minute ?: 0) }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }

    val solar = if (lunar) LunarCalendar.toSolar(day, month, year, false)
        ?: if (day == 30) LunarCalendar.toSolar(29, month, year, false) else null
    else LocalDate.of(year, month, minOf(day, YearMonth.of(year, month).lengthOfMonth()))

    fun setDate(d: LocalDate, asLunar: Boolean) {
        val l = LunarCalendar.toLunar(d)
        lunar = asLunar
        day = if (asLunar) l.day else d.dayOfMonth
        month = if (asLunar) l.month else d.monthValue
        year = if (asLunar) l.year else d.year
    }

    fun save() {
        onSave(Event(name.trim(), day, month, lunar, year, type, every > 0, remind, hour, minute, note.trim(),
            System.currentTimeMillis(), if (every > 0) every else 4))
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { save() }

    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)) {
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClose) { Text("✕", fontSize = 22.sp) }
                    Text(if (initial == null) "Thêm sự kiện" else "Sửa sự kiện", Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge)
                    TextButton({
                        if (Build.VERSION.SDK_INT >= 33 && remind.isNotEmpty())
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else save()
                    }, enabled = name.isNotBlank() && solar != null) { Text("Lưu", fontSize = 18.sp) }
                }
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Title("TÊN")
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(),
                        placeholder = { Text("VD: Giỗ ông nội") }, singleLine = true)
                    Title("LOẠI")
                    Chips(TYPE_ORDER.map { EVENT_TYPES[it] }, { TYPE_ORDER[it] == type }) { type = TYPE_ORDER[it] }
                    Title("NGÀY")
                    Chips(listOf("Âm lịch", "Dương lịch"), { (it == 0) == lunar }) {
                        val asLunar = it == 0
                        if (asLunar != lunar && solar != null) setDate(solar, asLunar)
                    }
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            val other = if (solar == null) "Ngày không hợp lệ"
                            else if (lunar) "Dương lịch: ${solar.dayOfMonth}/${solar.monthValue}/${solar.year}"
                            else LunarCalendar.toLunar(solar).let { "Âm lịch: ${it.text}/${it.year}" }
                            Text(other, Modifier.weight(1f))
                            TextButton({
                                val d = solar ?: date
                                DatePickerDialog(context, { _, y, m, dd -> setDate(LocalDate.of(y, m + 1, dd), lunar) },
                                    d.year, d.monthValue - 1, d.dayOfMonth).show()
                            }) { Text("Chọn trên lịch") }
                        }
                    }
                    Title("LẶP LẠI")
                    Chips(REPEATS, { it == every }) { every = it }
                    Text("Ngày 30 ở tháng thiếu sẽ tính vào ngày 29.", color = Color.Gray, fontSize = 13.sp)
                    Title("NHẮC TRƯỚC")
                    Chips(REMIND_OPTIONS.map(::remindLabel), { REMIND_OPTIONS[it] in remind }) {
                        val v = REMIND_OPTIONS[it]
                        remind = if (v in remind) remind - v else remind + v
                    }
                    OutlinedButton({
                        TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour, minute, true).show()
                    }, Modifier.fillMaxWidth()) { Text("Giờ nhắc: %02d:%02d".format(hour, minute)) }
                    Title("GHI CHÚ")
                    OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), minLines = 2)
                    if (initial != null) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, Color(0xFFC62828)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC62828))
                        ) {
                            Text("Xoá sự kiện", fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Xoá sự kiện") },
            text = { Text("Bạn có chắc muốn xoá sự kiện \"${initial?.name}\" không?") },
            confirmButton = {
                TextButton(
                    onClick = { confirmDelete = false; onDelete() },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFC62828))
                ) { Text("Xoá", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Huỷ") }
            }
        )
    }
}
