package com.licham.viet

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate
import java.time.YearMonth

private val FormBg = Color(0xFFFAF9F6)
private val FormBorder = Color(0xFFE5E7EB)
private val FormInk = Color(0xFF111827)
private val FormMuted = Color(0xFF6B7280)
private val FormAccent = Color(0xFFB91C1C)
private val FormAccentSoft = Color(0xFFFEF2F2)
private val FormChipIdle = Color(0xFFF4F3EF)

@Composable
private fun SectionLabel(text: String) = Text(
    text = text,
    color = FormMuted,
    fontSize = 11.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.9.sp
)

@Composable
private fun FormCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, FormBorder),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chips(names: List<String>, selected: (Int) -> Boolean, onPick: (Int) -> Unit) =
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        names.forEachIndexed { i, name ->
            val active = selected(i)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) FormAccentSoft else FormChipIdle)
                    .border(
                        width = 1.dp,
                        color = if (active) Color(0xFFFCA5A5) else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onPick(i) }
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Text(
                    text = name,
                    color = if (active) FormAccent else FormInk,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }

@Composable
private fun SegmentedToggle(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(FormChipIdle)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            val active = i == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) Color.White else Color.Transparent)
                    .border(
                        width = if (active) 1.dp else 0.dp,
                        color = if (active) FormBorder else Color.Transparent,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelect(i) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (active) FormAccent else FormMuted,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun EventForm(
    initial: Event?,
    date: LocalDate,
    newType: Int,
    onClose: () -> Unit,
    onDelete: () -> Unit,
    onSave: (Event) -> Unit
) {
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
        onSave(
            Event(
                name.trim(), day, month, lunar, year, type, every > 0, remind, hour, minute, note.trim(),
                System.currentTimeMillis(), if (every > 0) every else 4
            )
        )
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { save() }

    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)) {
        Surface(Modifier.fillMaxSize(), color = FormBg) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Top Bar phẳng tinh tế
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FormBg)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.dp, FormBorder, CircleShape)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✕", fontSize = 15.sp, color = FormInk)
                    }
                    Text(
                        text = if (initial == null) "Thêm sự kiện" else "Sửa sự kiện",
                        modifier = Modifier.weight(1f).padding(start = 14.dp),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = FormInk
                    )
                    val canSave = name.isNotBlank() && solar != null
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= 33 && remind.isNotEmpty())
                                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else save()
                        },
                        enabled = canSave,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FormAccent,
                            disabledContainerColor = FormBorder
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
                    ) {
                        Text(
                            "Lưu",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (canSave) Color.White else FormMuted
                        )
                    }
                }

                HorizontalDivider(color = FormBorder)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Thẻ 1: Tên & Loại sự kiện
                    FormCard {
                        SectionLabel("TÊN SỰ KIỆN")
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("VD: Giỗ ông nội, Sinh nhật mẹ...", color = Color(0xFF9CA3AF), fontSize = 14.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = FormBg,
                                unfocusedContainerColor = FormBg,
                                focusedBorderColor = FormAccent,
                                unfocusedBorderColor = FormBorder
                            )
                        )
                        SectionLabel("PHÂN LOẠI")
                        Chips(TYPE_ORDER.map { EVENT_TYPES[it] }, { TYPE_ORDER[it] == type }) { type = TYPE_ORDER[it] }
                    }

                    // Thẻ 2: Thời gian & Lặp lại
                    FormCard {
                        SectionLabel("LOẠI LỊCH & NGÀY DIỄN RA")
                        SegmentedToggle(
                            options = listOf("Âm lịch", "Dương lịch"),
                            selectedIndex = if (lunar) 0 else 1
                        ) { idx ->
                            val asLunar = idx == 0
                            if (asLunar != lunar && solar != null) setDate(solar, asLunar)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(FormBg)
                                .border(1.dp, FormBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val primaryDate = if (solar == null) "Ngày không hợp lệ"
                            else if (lunar) "Âm lịch: $day/$month/$year"
                            else "Dương lịch: ${solar.dayOfMonth}/${solar.monthValue}/${solar.year}"

                            val secondaryDate = if (solar == null) ""
                            else if (lunar) "Dương lịch: ${solar.dayOfMonth}/${solar.monthValue}/${solar.year}"
                            else LunarCalendar.toLunar(solar).let { "Âm lịch: ${it.text}/${it.year}" }

                            Column(Modifier.weight(1f)) {
                                Text(primaryDate, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = FormInk)
                                if (secondaryDate.isNotEmpty()) {
                                    Text(secondaryDate, fontSize = 12.sp, color = FormMuted, modifier = Modifier.padding(top = 2.dp))
                                }
                            }
                            TextButton(
                                onClick = {
                                    val d = solar ?: date
                                    DatePickerDialog(
                                        context,
                                        { _, y, m, dd -> setDate(LocalDate.of(y, m + 1, dd), lunar) },
                                        d.year, d.monthValue - 1, d.dayOfMonth
                                    ).show()
                                },
                                colors = ButtonDefaults.textButtonColors(contentColor = FormAccent)
                            ) {
                                Text("Chọn ngày", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }

                        SectionLabel("CHU KỲ LẶP LẠI")
                        Chips(REPEATS, { it == every }) { every = it }
                        Text(
                            "Ngày 30 ở tháng âm thiếu sẽ tự động tính vào ngày 29.",
                            color = FormMuted,
                            fontSize = 12.sp
                        )
                    }

                    // Thẻ 3: Nhắc nhở & Giờ nhắc
                    FormCard {
                        SectionLabel("NHẮC TRƯỚC")
                        Chips(REMIND_OPTIONS.map(::remindLabel), { REMIND_OPTIONS[it] in remind }) {
                            val v = REMIND_OPTIONS[it]
                            remind = if (v in remind) remind - v else remind + v
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(FormBg)
                                .border(1.dp, FormBorder, RoundedCornerShape(14.dp))
                                .clickable {
                                    TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour, minute, true).show()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Giờ thông báo", modifier = Modifier.weight(1f), fontSize = 14.sp, color = FormInk)
                            Text(
                                text = "%02d:%02d".format(hour, minute),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = FormAccent
                            )
                        }
                    }

                    // Thẻ 4: Ghi chú
                    FormCard {
                        SectionLabel("GHI CHÚ THÊM")
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Thêm lời nhắc, đồ lễ cần chuẩn bị...", color = Color(0xFF9CA3AF), fontSize = 14.sp) },
                            minLines = 2,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = FormBg,
                                unfocusedContainerColor = FormBg,
                                focusedBorderColor = FormAccent,
                                unfocusedBorderColor = FormBorder
                            )
                        )
                    }

                    // Nút Xoá sự kiện (khi đang sửa)
                    if (initial != null) {
                        OutlinedButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = FormAccentSoft,
                                contentColor = FormAccent
                            )
                        ) {
                            Text("Xoá sự kiện", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }

                    Spacer(Modifier.height(28.dp))
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Xoá sự kiện", fontWeight = FontWeight.Bold, color = FormInk) },
            text = { Text("Bạn có chắc muốn xoá sự kiện \"${initial?.name}\" không?", color = FormMuted) },
            confirmButton = {
                TextButton(
                    onClick = { confirmDelete = false; onDelete() },
                    colors = ButtonDefaults.textButtonColors(contentColor = FormAccent)
                ) { Text("Xoá", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmDelete = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = FormMuted)
                ) { Text("Huỷ") }
            }
        )
    }
}
