package com.licham.viet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

private val NumBlue = Color(0xFF004AAD)
private val NumGold = Color(0xFFFBBF24)
private val NumBg = Color(0xFFF8FAFC)
private val NumBorder = Color(0xFFE2E8F0)

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) = Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = Color.White,
    border = BorderStroke(1.dp, NumBorder)
) {
    Column(
        Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content
    )
}

@Composable
fun Rows(items: List<Pair<String, String>>) = Panel {
    items.forEachIndexed { idx, (k, v) ->
        if (idx > 0) HorizontalDivider(color = NumBorder)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(k, fontWeight = FontWeight.SemiBold, color = NumBlue, fontSize = 13.sp)
            Text(v, color = Color(0xFF0F172A), fontSize = 14.sp)
        }
    }
}

@Composable
fun Gender(male: Boolean, onChange: (Boolean) -> Unit) {
    Choices(listOf("Nam", "Nữ"), if (male) 0 else 1) { onChange(it == 0) }
}

@Composable
fun NumerologyTool() {
    var name by rememberSaveable { mutableStateOf("Trần Quốc Ý") }
    var epoch by rememberSaveable { mutableStateOf(LocalDate.of(1992, 8, 16).toEpochDay()) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var focusMetric by rememberSaveable { mutableStateOf("Số chủ đạo") }

    val birth = LocalDate.ofEpochDay(epoch)
    val year = LunarCalendar.today().year
    val report = remember(name, epoch, year) { NumerologyEngine.analyze(name, birth, year) }

    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Họ và tên khai sinh") },
        singleLine = true
    )
    DatePickButton("Ngày sinh dương lịch", birth) { epoch = it.toEpochDay() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = NumBlue
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                report.fullName.ifBlank { "Chưa nhập họ tên" },
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            Text(
                "${birth.dayOfMonth}/${birth.monthValue}/${birth.year} · Năm cá nhân ${report.targetYear}: ${report.personalYear}",
                color = NumGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    Choices(listOf("Cơ bản", "Mở rộng", "Chuyên sâu"), tab) { tab = it }

    when (tab) {
        0 -> {
            MetricBadgeRow(
                listOf(
                    "Số chủ đạo" to report.lifePath,
                    "Số ngày sinh" to report.birthDayNumber,
                    "Số tên" to report.expression,
                    "Số linh hồn" to report.soulUrge,
                    "Số nhân cách" to report.personality
                ),
                selected = focusMetric
            ) { focusMetric = it }

            AccordionCard("Chỉ số đang chọn: $focusMetric", expandedDefault = true) {
                val value = when (focusMetric) {
                    "Số ngày sinh" -> report.birthDayNumber
                    "Số tên" -> report.expression
                    "Số linh hồn" -> report.soulUrge
                    "Số nhân cách" -> report.personality
                    else -> report.lifePath
                }
                Text("Giá trị: $value", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = NumBlue)
                Text(
                    "Ngày sinh ${birth.dayOfMonth}/${birth.monthValue}/${birth.year} · Năm xem ${report.targetYear}",
                    fontSize = 13.sp,
                    color = ToolSub
                )
            }

            AccordionCard("Biểu đồ ngày sinh (tần suất 1–9)", expandedDefault = true) {
                listOf(listOf(3, 6, 9), listOf(2, 5, 8), listOf(1, 4, 7)).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { d ->
                            val count = report.birthChartCounts[d] ?: 0
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (count > 0) Color(0xFFEFF6FF) else NumBg)
                                    .border(1.dp, NumBorder, RoundedCornerShape(12.dp))
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (count > 0) d.toString().repeat(count) else "—",
                                    fontWeight = FontWeight.Bold,
                                    color = if (count > 0) NumBlue else ToolSub
                                )
                            }
                        }
                    }
                }
            }

            AccordionCard("Mũi tên cá tính & thiếu hụt", expandedDefault = false) {
                Text(
                    "Đang có: " + report.presentArrows.joinToString().ifEmpty { "Chưa hình thành mũi tên đầy đủ" },
                    fontSize = 13.sp
                )
                Text(
                    "Thiếu hụt: " + report.missingArrows.joinToString().ifEmpty { "Không có" },
                    fontSize = 13.sp,
                    color = ToolSub
                )
            }
        }

        1 -> {
            MetricBadgeRow(
                listOf(
                    "Trưởng thành" to report.maturity,
                    "Thái độ" to report.attitude,
                    "Năm ${report.targetYear}" to report.personalYear
                ),
                selected = focusMetric
            ) { focusMetric = it }

            AccordionCard("Công thức năm cá nhân ${report.targetYear}", expandedDefault = true) {
                Text(report.personalYearFormula, fontSize = 14.sp, color = NumBlue, fontWeight = FontWeight.SemiBold)
            }

            AccordionCard("Chu kỳ 9 năm", expandedDefault = true) {
                report.nineYearCycle.forEach { (step, yr) ->
                    val mark = if (yr == report.targetYear) " ← Hiện tại" else ""
                    Text(
                        "Năm $step ($yr)$mark",
                        fontSize = 14.sp,
                        fontWeight = if (yr == report.targetYear) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        else -> {
            AccordionCard("4 đỉnh cao cuộc đời", expandedDefault = true) {
                report.pinnacles.forEach { (label, valNum) ->
                    Text("$label: Số $valNum", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            AccordionCard("Số tiềm năng & nghiệp quả", expandedDefault = true) {
                Text("Số tiềm năng: " + report.potentialNumbers.joinToString().ifEmpty { "Không rõ" }, fontSize = 14.sp)
                Text("Số nghiệp quả: " + report.karmicDebts.joinToString().ifEmpty { "Không phát hiện" }, fontSize = 14.sp)
            }
            AccordionCard("4 năng lực bẩm sinh (Pythagoras)", expandedDefault = false) {
                report.aptitudes.forEach { (group, count) ->
                    Text("$group: $count chữ cái", fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun MetricBadgeRow(items: List<Pair<String, Int>>, selected: String, onPick: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.forEach { (label, value) ->
            val active = label == selected
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (active) Color(0xFFEFF6FF) else Color.White)
                    .border(1.dp, if (active) NumBlue else NumBorder, RoundedCornerShape(16.dp))
                    .clickable { onPick(label) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(if (active) NumBlue else NumBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(value.toString(), color = if (active) Color.White else NumBlue, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
                Text(label, fontSize = 12.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun AccordionCard(title: String, expandedDefault: Boolean, content: @Composable ColumnScope.() -> Unit) {
    var expanded by rememberSaveable(title) { mutableStateOf(expandedDefault) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, NumBorder)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, Modifier.weight(1f), fontWeight = FontWeight.Bold, color = NumBlue, fontSize = 15.sp)
                Text(if (expanded) "−" else "+", fontWeight = FontWeight.Bold, color = NumBlue, fontSize = 18.sp)
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
            }
        }
    }
}
