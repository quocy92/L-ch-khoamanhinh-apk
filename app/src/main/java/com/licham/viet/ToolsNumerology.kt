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
import java.text.Normalizer
import java.time.LocalDate

private val NumBlue = Color(0xFF004AAD)
private val NumGold = Color(0xFFFBBF24)
private val NumBg = Color(0xFFF8FAFC)
private val NumBorder = Color(0xFFE2E8F0)

private data class NumerologyReport(
    val fullName: String,
    val birthDate: LocalDate,
    val targetYear: Int,
    val lifePath: Int,
    val birthDayNumber: Int,
    val expression: Int,
    val soulUrge: Int,
    val personality: Int,
    val maturity: Int,
    val attitude: Int,
    val personalYear: Int,
    val personalYearFormula: String,
    val birthChartCounts: Map<Int, Int>,
    val presentArrows: List<String>,
    val missingArrows: List<String>,
    val pinnacles: List<Pair<String, Int>>,
    val potentialNumbers: List<Int>,
    val karmicDebts: List<Int>,
    val aptitudes: Map<String, Int>,
    val nineYearCycle: List<Pair<Int, Int>>
)

private object NumerologyEngine {
    private val PYTHAGORAS = mapOf(
        'a' to 1, 'j' to 1, 's' to 1,
        'b' to 2, 'k' to 2, 't' to 2,
        'c' to 3, 'l' to 3, 'u' to 3,
        'd' to 4, 'm' to 4, 'v' to 4,
        'e' to 5, 'n' to 5, 'w' to 5,
        'f' to 6, 'o' to 6, 'x' to 6,
        'g' to 7, 'p' to 7, 'y' to 7,
        'h' to 8, 'q' to 8, 'z' to 8,
        'i' to 9, 'r' to 9
    )

    private val ARROWS = listOf(
        "Mũi tên Quyết tâm (1-5-9)" to listOf(1, 5, 9),
        "Mũi tên Tâm linh (3-5-7)" to listOf(3, 5, 7),
        "Mũi tên Cảm xúc (2-5-8)" to listOf(2, 5, 8),
        "Mũi tên Thực tế (1-4-7)" to listOf(1, 4, 7),
        "Mũi tên Ý chí (4-5-6)" to listOf(4, 5, 6),
        "Mũi tên Hoạt động (7-8-9)" to listOf(7, 8, 9),
        "Mũi tên Kế hoạch (1-2-3)" to listOf(1, 2, 3),
        "Mũi tên Sáng tạo (3-6-9)" to listOf(3, 6, 9)
    )

    private fun reduce(n: Int, keepMaster: Boolean = true): Int {
        var v = n
        while (v > 9 && !(keepMaster && v in setOf(11, 22, 33))) {
            v = v.toString().sumOf { it.digitToInt() }
        }
        return v
    }

    private fun normalizeLetters(name: String): List<Char> =
        Normalizer.normalize(name.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace('đ', 'd')
            .filter { it in 'a'..'z' }
            .toList()

    fun analyze(name: String, birth: LocalDate, targetYear: Int): NumerologyReport {
        val cleanName = name.trim()
        val words = cleanName.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }

        var vowelSum = 0
        var consonantSum = 0
        val aptitudeCounts = linkedMapOf(
            "Thể chất" to 0,
            "Cảm xúc" to 0,
            "Trí tuệ" to 0,
            "Tinh thần" to 0
        )

        words.forEach { word ->
            val chars = normalizeLetters(word)
            chars.forEachIndexed { idx, c ->
                val digit = PYTHAGORAS[c] ?: 0
                val prev = chars.getOrNull(idx - 1)
                val next = chars.getOrNull(idx + 1)
                val isVowel = c in setOf('a', 'e', 'i', 'o', 'u') ||
                    (c == 'y' && prev !in setOf('a', 'e', 'i', 'o', 'u') && next !in setOf('a', 'e', 'i', 'o', 'u'))
                if (isVowel) vowelSum += digit else consonantSum += digit

                val group = when (digit) {
                    4, 5 -> "Thể chất"
                    2, 3, 6 -> "Cảm xúc"
                    1, 7 -> "Trí tuệ"
                    else -> "Tinh thần"
                }
                aptitudeCounts[group] = (aptitudeCounts[group] ?: 0) + 1
            }
        }

        val dRed = reduce(birth.dayOfMonth, keepMaster = true)
        val mRed = reduce(birth.monthValue, keepMaster = true)
        val yRed = reduce(birth.year, keepMaster = true)
        val lifePath = reduce(dRed + mRed + yRed, keepMaster = true)
        val birthDayNumber = reduce(birth.dayOfMonth, keepMaster = false)

        val soulUrge = if (vowelSum == 0) 0 else reduce(vowelSum, keepMaster = true)
        val personality = if (consonantSum == 0) 0 else reduce(consonantSum, keepMaster = true)
        val expression = if (vowelSum + consonantSum == 0) 0 else reduce(vowelSum + consonantSum, keepMaster = true)

        val maturity = if (expression == 0) lifePath else reduce(lifePath + expression, keepMaster = true)
        val attitude = reduce(reduce(birth.dayOfMonth, false) + reduce(birth.monthValue, false), keepMaster = false)

        val dSum = birth.dayOfMonth.toString().sumOf { it.digitToInt() }
        val mSum = birth.monthValue.toString().sumOf { it.digitToInt() }
        val ySum = targetYear.toString().sumOf { it.digitToInt() }
        val personalYear = reduce(dSum + mSum + ySum, keepMaster = false)
        val formula = "Ngày: $dSum · Tháng: $mSum · Năm $targetYear: $ySum → $personalYear"

        val digitsFromBirth = buildList {
            birth.dayOfMonth.toString().forEach { if (it != '0') add(it.digitToInt()) }
            birth.monthValue.toString().forEach { if (it != '0') add(it.digitToInt()) }
            birth.year.toString().forEach { if (it != '0') add(it.digitToInt()) }
        }
        val chartCounts = (1..9).associateWith { d -> digitsFromBirth.count { it == d } }

        val presentArrows = ARROWS.filter { (_, seq) -> seq.all { (chartCounts[it] ?: 0) > 0 } }.map { it.first }
        val missingArrows = ARROWS.filter { (_, seq) -> seq.all { (chartCounts[it] ?: 0) == 0 } }.map { it.first }

        val p1 = reduce(mRed + dRed, false)
        val p2 = reduce(dRed + yRed, false)
        val p3 = reduce(p1 + p2, false)
        val p4 = reduce(mRed + yRed, false)
        val pinnacles = listOf(
            "Đỉnh cao 1" to p1,
            "Đỉnh cao 2" to p2,
            "Đỉnh cao 3" to p3,
            "Đỉnh cao 4" to p4
        )

        val freqEntries = chartCounts.entries.sortedByDescending { it.value }
        val maxFreq = freqEntries.firstOrNull()?.value ?: 0
        val potentialNumbers = if (maxFreq > 0) freqEntries.filter { it.value == maxFreq }.map { it.key } else emptyList()

        val karmicDebts = listOf(13, 14, 16, 19).filter { debt ->
            birth.dayOfMonth == debt || soulUrge == debt || expression == debt
        }

        val cycle = (1..9).map { step ->
            val offset = step - personalYear
            step to (targetYear + offset)
        }

        return NumerologyReport(
            fullName = cleanName,
            birthDate = birth,
            targetYear = targetYear,
            lifePath = lifePath,
            birthDayNumber = birthDayNumber,
            expression = expression,
            soulUrge = soulUrge,
            personality = personality,
            maturity = maturity,
            attitude = attitude,
            personalYear = personalYear,
            personalYearFormula = formula,
            birthChartCounts = chartCounts,
            presentArrows = presentArrows,
            missingArrows = missingArrows,
            pinnacles = pinnacles,
            potentialNumbers = potentialNumbers,
            karmicDebts = karmicDebts,
            aptitudes = aptitudeCounts,
            nineYearCycle = cycle
        )
    }
}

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
                val presentText = report.presentArrows.joinToString().ifEmpty { "Chưa hình thành mũi tên đầy đủ" }
                val missingText = report.missingArrows.joinToString().ifEmpty { "Không có" }
                Text("Đang có: $presentText", fontSize = 13.sp)
                Text("Thiếu hụt: $missingText", fontSize = 13.sp, color = ToolSub)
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
                report.nineYearCycle.forEach { cycleItem ->
                    val step = cycleItem.first
                    val yr = cycleItem.second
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
                report.pinnacles.forEach { pinnacle ->
                    Text("${pinnacle.first}: Số ${pinnacle.second}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            AccordionCard("Số tiềm năng & nghiệp quả", expandedDefault = true) {
                val potentialText = report.potentialNumbers.joinToString().ifEmpty { "Không rõ" }
                val karmicText = report.karmicDebts.joinToString().ifEmpty { "Không phát hiện" }
                Text("Số tiềm năng: $potentialText", fontSize = 14.sp)
                Text("Số nghiệp quả: $karmicText", fontSize = 14.sp)
            }
            AccordionCard("4 năng lực bẩm sinh (Pythagoras)", expandedDefault = false) {
                report.aptitudes.entries.forEach { entry ->
                    Text("${entry.key}: ${entry.value} chữ cái", fontSize = 14.sp)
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
