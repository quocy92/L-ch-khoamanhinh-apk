package com.licham.viet

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate

private val YEARS = 1900..2100

@Composable
fun MonthPicker(current: LocalDate, onClose: () -> Unit, onPick: (LocalDate) -> Unit) {
    var year by remember { mutableStateOf(current.year.toString()) }
    val y = year.toIntOrNull()?.takeIf { it in YEARS }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Chọn tháng năm") },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton({ y?.let { year = (it - 1).coerceIn(YEARS).toString() } }) { Text("‹") }
                    NumberField("Năm", year, Modifier.weight(1f)) { year = it }
                    TextButton({ y?.let { year = (it + 1).coerceIn(YEARS).toString() } }) { Text("›") }
                }
                (1..12).chunked(3).forEach { row ->
                    Row {
                        row.forEach { m ->
                            TextButton({ onPick(LocalDate.of(y!!, m, 1)) }, Modifier.weight(1f), enabled = y != null) {
                                Text("Th $m")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClose) { Text("Đóng") } })
}

@Composable
private fun NumberField(label: String, value: String, modifier: Modifier, onChange: (String) -> Unit) =
    OutlinedTextField(value, { onChange(it.filter(Char::isDigit).take(4)) }, modifier,
        label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))

@Composable
fun ConvertCard(onShow: (LocalDate) -> Unit) {
    val today = remember { LunarCalendar.today() }
    var mode by remember { mutableStateOf(0) }
    var day by remember { mutableStateOf(today.dayOfMonth.toString()) }
    var month by remember { mutableStateOf(today.monthValue.toString()) }
    var year by remember { mutableStateOf(today.year.toString()) }
    var leap by remember { mutableStateOf(false) }

    val d = day.toIntOrNull() ?: 0
    val m = month.toIntOrNull() ?: 0
    val y = year.toIntOrNull() ?: 0
    val solar = remember(mode, d, m, y, leap) {
        if (y !in YEARS) null
        else if (mode == 0) runCatching { LocalDate.of(y, m, d) }.getOrNull()
        else LunarCalendar.toSolar(d, m, y, leap)
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Đổi ngày âm dương", style = MaterialTheme.typography.titleMedium)
            Choices(listOf("Dương → Âm", "Âm → Dương"), mode) { mode = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField("Ngày", day, Modifier.weight(1f)) { day = it }
                NumberField("Tháng", month, Modifier.weight(1f)) { month = it }
                NumberField("Năm", year, Modifier.weight(1.3f)) { year = it }
            }
            if (mode == 1) Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(leap, { leap = it })
                Text("Tháng nhuận")
            }
            if (solar == null) Text("Ngày không hợp lệ (năm 1900-2100).")
            else {
                val l = LunarCalendar.toLunar(solar)
                Text(if (mode == 0) "Âm lịch: ${l.text}/${l.year}, ngày ${LunarCalendar.canChiDay(solar)}"
                    else "Dương lịch: ${solar.dayOfMonth}/${solar.monthValue}/${solar.year}, ${weekday(solar)}")
                OutlinedButton({ onShow(solar) }) { Text("Xem trên lịch") }
            }
        }
    }
}
