package com.licham.viet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@Composable
fun TuViTool() {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var birth by rememberSaveable { mutableIntStateOf(1992) }
    var male by rememberSaveable { mutableStateOf(true) }
    Choices(listOf("Theo ngày", "Theo năm", "Lá số"), mode) { mode = it }
    if (mode == 2) { ChartView(male) { male = it }; return }
    YearPick("Năm sinh (âm lịch)", birth) { birth = it }
    val today = LunarCalendar.today()
    if (mode == 0) {
        var epoch by rememberSaveable { mutableStateOf(today.toEpochDay()) }
        val date = LocalDate.ofEpochDay(epoch)
        DatePickButton("Ngày xem", date) { epoch = it.toEpochDay() }
        val luck = remember(epoch, birth) { dayLuck(date, birth) }
        Panel {
            Text("Tuổi ${canChiOf(birth)} ngày ${date.show()}", fontWeight = FontWeight.Bold)
            luck.scores.forEach { (n, s) ->
                Row {
                    Text(n, Modifier.weight(1f))
                    Text("★".repeat(s) + "☆".repeat(5 - s), color = ToolRed)
                }
            }
        }
        Rows(luck.lines)
        Panel {
            Text("12 con giáp trong ngày", color = ToolRed, fontWeight = FontWeight.Bold)
            (0..11).map { c -> c to dayLuck(date, 1984 + c).average }.sortedByDescending { it.second }
                .forEach { (c, s) ->
                    Row {
                        Text("Tuổi ${CHI_NAMES[c]}", Modifier.weight(1f))
                        Text("★".repeat(s), color = ToolRed)
                    }
                }
        }
    } else {
        Gender(male) { male = it }
        val now = LunarCalendar.toLunar(today).year
        var offset by rememberSaveable { mutableIntStateOf(0) }
        Choices((0..2).map { "${now + it} ${canChiOf(now + it)}" }, offset) { offset = it }
        if (birth <= now + offset) Rows(horoscope(birth, now + offset, male))
        else Text("Năm sinh phải trước năm xem.", color = ToolRed)
    }
}

@Composable
private fun ChartView(male: Boolean, onGender: (Boolean) -> Unit) {
    var epoch by rememberSaveable { mutableStateOf(LocalDate.of(1992, 1, 1).toEpochDay()) }
    var hour by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    val date = LocalDate.ofEpochDay(epoch)
    DatePickButton("Ngày sinh", date) { epoch = it.toEpochDay(); selected = -1 }
    Gender(male, onGender)
    Text("Giờ sinh", fontWeight = FontWeight.SemiBold)
    Choices(CHI_NAMES.mapIndexed { i, n -> "$n (${(i * 2 + 23) % 24}-${(i * 2 + 1) % 24}h)" }, hour) { hour = it }
    val chart = remember(epoch, hour, male) { lapLaSo(date, hour, male) }
    val shown = if (selected < 0) chart.menh else selected

    @Composable
    fun cell(chi: Int, modifier: Modifier) {
        val p = chart.palaces[chi]
        Column(modifier.height(132.dp).background(if (chi == shown) Color(0xFFFFEFD5) else Color.White)
            .border(0.5.dp, Color(0xFFB08968)).clickable { selected = chi }.padding(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${CAN_NAMES[p.can].take(1)}.${CHI_NAMES[chi]} · ${p.age}", fontSize = 9.sp, color = ToolSub)
            Text(p.name.uppercase() + if (p.than) " (THÂN)" else "", fontSize = 9.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, lineHeight = 11.sp)
            p.major.forEach { Text(it, fontSize = 10.sp, lineHeight = 12.sp, color = ToolRed, fontWeight = FontWeight.Bold) }
            p.minor.take(5).forEach { Text(it, fontSize = 8.sp, lineHeight = 10.sp) }
            if (p.minor.size > 5) Text("+${p.minor.size - 5}", fontSize = 8.sp, color = ToolSub)
            val marks = listOfNotNull("Tuần".takeIf { p.tuan }, "Triệt".takeIf { p.triet })
            if (marks.isNotEmpty()) Text(marks.joinToString(" "), fontSize = 8.sp, color = Color.White,
                modifier = Modifier.background(Color.Black).padding(horizontal = 3.dp))
        }
    }

    Column {
        Row { listOf(5, 6, 7, 8).forEach { cell(it, Modifier.weight(1f)) } }
        Row {
            Column(Modifier.weight(1f)) { cell(4, Modifier.fillMaxWidth()); cell(3, Modifier.fillMaxWidth()) }
            Column(Modifier.weight(2f).height(264.dp).padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                Text("LÁ SỐ TỬ VI", color = ToolRed, fontWeight = FontWeight.Bold)
                val l = chart.lunar
                listOf("Âm lịch: ${l.text}/${l.year}", "Năm ${LunarCalendar.canChiYear(l)}",
                    "Ngày ${LunarCalendar.canChiDay(date)}, giờ ${CHI_NAMES[hour]}",
                    "Mệnh: ${napAm(l.year)}", chart.cucName,
                    (if (canOf(l.year) % 2 == 0) "Dương " else "Âm ") + if (male) "Nam" else "Nữ")
                    .forEach { Text(it, fontSize = 12.sp, textAlign = TextAlign.Center) }
            }
            Column(Modifier.weight(1f)) { cell(9, Modifier.fillMaxWidth()); cell(10, Modifier.fillMaxWidth()) }
        }
        Row { listOf(2, 1, 0, 11).forEach { cell(it, Modifier.weight(1f)) } }
    }
    Text("Chạm vào một cung để xem giải thích.", color = ToolSub, fontSize = 12.sp)
    val p = chart.palaces[shown]
    Rows(listOf("Cung ${p.name}" to PALACE_MEANING.getValue(p.name)) +
        (if (p.major.isEmpty()) listOf("Vô chính diệu" to "Không có chính tinh, thường xem thêm cung xung chiếu.")
        else p.major.map { it to "Chủ tính ${STAR_MEANING.getValue(it)}." }) +
        listOf("Phụ tinh" to p.minor.joinToString().ifEmpty { "Không có" }))
    Text("Lá số rút gọn: gồm 14 chính tinh và các phụ tinh chính, chưa xét miếu, vượng, hãm.",
        color = ToolSub, fontSize = 12.sp)
}
