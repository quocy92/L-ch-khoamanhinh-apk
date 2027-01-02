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
    var viewYear by rememberSaveable { mutableIntStateOf(LunarCalendar.toLunar(LunarCalendar.today()).year) }
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var ownerName by rememberSaveable { mutableStateOf("") }

    val date = LocalDate.ofEpochDay(epoch)
    OutlinedTextField(
        value = ownerName,
        onValueChange = { ownerName = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Họ tên (tùy chọn)") },
        singleLine = true
    )
    DatePickButton("Ngày sinh", date) { epoch = it.toEpochDay(); selected = -1 }
    Gender(male, onGender)
    YearPick("Năm xem vận", viewYear) { viewYear = it }
    Text("Giờ sinh", fontWeight = FontWeight.SemiBold)
    Choices(CHI_NAMES.mapIndexed { i, n -> "$n (${(i * 2 + 23) % 24}-${(i * 2 + 1) % 24}h)" }, hour) { hour = it }

    val chart = remember(epoch, hour, male, viewYear) { lapLaSo(date, hour, male, viewYear) }
    val shown = if (selected < 0) chart.menh else selected

    @Composable
    fun cell(chi: Int, modifier: Modifier) {
        val p = chart.palaces[chi]
        val isSelected = chi == shown
        val bg = when {
            isSelected -> Color(0xFFFFFBEB)
            p.than -> Color(0xFFF0F9FF)
            else -> Color.White
        }
        Column(
            modifier = modifier
                .height(152.dp)
                .background(bg)
                .border(if (isSelected) 1.5.dp else 0.5.dp, if (isSelected) Color(0xFF004AAD) else Color(0xFFCBD5E1))
                .clickable { selected = chi }
                .padding(3.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${CAN_NAMES[p.can].take(1)}.${CHI_NAMES[chi]}", fontSize = 8.sp, color = ToolSub)
                Text("TH:${CHI_NAMES[p.tieuHanChi]}", fontSize = 8.sp, color = Color(0xFF004AAD))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    p.name.uppercase() + if (p.than) " (THÂN)" else "",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                p.majorEntries.forEach { entry ->
                    Text(
                        formatStarWithBrightness(entry.name, chi),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ToolRed,
                        textAlign = TextAlign.Center,
                        lineHeight = 11.sp
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Column(Modifier.weight(1f)) {
                    p.leftMinor.take(4).forEach { s ->
                        Text(
                            s.name,
                            fontSize = 7.5.sp,
                            lineHeight = 9.sp,
                            color = if (s.isTransform) ToolGreen else Color(0xFF334155),
                            maxLines = 1
                        )
                    }
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    p.rightMinor.take(4).forEach { s ->
                        Text(
                            s.name,
                            fontSize = 7.5.sp,
                            lineHeight = 9.sp,
                            color = if (s.isTransform) ToolRed else Color(0xFF64748B),
                            maxLines = 1
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(p.trangSinh, fontSize = 7.5.sp, color = ToolSub)
                val marks = listOfNotNull("TUẦN".takeIf { p.tuan }, "TRIỆT".takeIf { p.triet })
                Text(
                    marks.joinToString("/").ifEmpty { p.daiVanRange },
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (marks.isNotEmpty()) ToolRed else ToolSub
                )
            }
        }
    }

    Column {
        Row { listOf(5, 6, 7, 8).forEach { cell(it, Modifier.weight(1f)) } }
        Row {
            Column(Modifier.weight(1f)) {
                cell(4, Modifier.fillMaxWidth())
                cell(3, Modifier.fillMaxWidth())
            }
            Column(
                modifier = Modifier
                    .weight(2f)
                    .height(304.dp)
                    .background(Color(0xFFF8FAFC))
                    .border(0.5.dp, Color(0xFFCBD5E1))
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("LÁ SỐ TỬ VI", color = Color(0xFF004AAD), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(4.dp))
                val l = chart.lunar
                listOfNotNull(
                    ownerName.trim().takeIf { it.isNotEmpty() }?.let { "Đương số: $it" },
                    "Âm lịch: ${l.text}/${l.year} (${LunarCalendar.canChiYear(l)})",
                    "Ngày ${LunarCalendar.canChiDay(date)} · Giờ ${CHI_NAMES[hour]}",
                    "Năm xem: ${chart.viewYear} (${canChiOf(chart.viewYear)})",
                    "${chart.yinYangNote} · ${chart.cucName}",
                    "Mệnh: ${napAm(l.year)} · ${chart.cucRelation}",
                    "Chủ Mệnh: ${chart.chuMenh} · Chủ Thân: ${chart.chuThan}",
                    "Thân cư cung ${chart.palaces[chart.than].name}"
                ).forEach { line ->
                    Text(line, fontSize = 11.sp, lineHeight = 15.sp, textAlign = TextAlign.Center, color = Color(0xFF0F172A))
                }
            }
            Column(Modifier.weight(1f)) {
                cell(9, Modifier.fillMaxWidth())
                cell(10, Modifier.fillMaxWidth())
            }
        }
        Row { listOf(2, 1, 0, 11).forEach { cell(it, Modifier.weight(1f)) } }
    }

    Text("Chạm vào từng ô cung để xem chi tiết chính tinh, phụ tinh và đại vận.", color = ToolSub, fontSize = 12.sp)

    val p = chart.palaces[shown]
    Rows(
        listOf(
            "Cung ${p.name} (${CHI_NAMES[shown]} · Đại vận ${p.daiVanRange})" to PALACE_MEANING.getValue(p.name)
        ) + (
            if (p.major.isEmpty()) listOf("Vô chính diệu" to "Không có chính tinh, cần đối chiếu cung xung chiếu và Tam hợp.")
            else p.major.map { star ->
                val b = starBrightnessAt(star, shown)?.label ?: "Tham khảo"
                "$star ($b)" to STAR_MEANING.getValue(star)
            }
        ) + listOf(
            "Cát / Phụ tinh" to p.leftMinor.joinToString(", ") { it.name }.ifEmpty { "Không có" },
            "Sát / Lưu tinh" to p.rightMinor.joinToString(", ") { it.name }.ifEmpty { "Không có" },
            "Vòng Tràng Sinh & Hạn" to "${p.trangSinh} · Tiểu hạn năm ${chart.viewYear} tại ${CHI_NAMES[p.tieuHanChi]}"
        )
    )

    val menhP = chart.palaces[chart.menh]
    val quanP = chart.palaces.firstOrNull { it.name == "Quan Lộc" }
    val taiP = chart.palaces.firstOrNull { it.name == "Tài Bạch" }
    Panel {
        Text("TỔNG QUAN LÁ SỐ", color = Color(0xFF004AAD), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text("Mệnh (${CHI_NAMES[chart.menh]}): ${menhP.major.joinToString(", ").ifEmpty { "Vô chính diệu" }} — ${PALACE_MEANING["Mệnh"]}", fontSize = 13.sp)
        quanP?.let { Text("Quan Lộc: ${it.major.joinToString(", ").ifEmpty { "Vô chính diệu" }} — ${PALACE_MEANING["Quan Lộc"]}", fontSize = 13.sp) }
        taiP?.let { Text("Tài Bạch: ${it.major.joinToString(", ").ifEmpty { "Vô chính diệu" }} — ${PALACE_MEANING["Tài Bạch"]}", fontSize = 13.sp) }
        Text("Lưu ý: Bảng miếu/vượng/đắc/hãm và an sao ở mức tham khảo rút gọn; với lá số chuyên sâu nên đối chiếu thêm lưu niên, tứ hóa lưu và hạn từng năm.", color = ToolSub, fontSize = 12.sp)
    }
}
