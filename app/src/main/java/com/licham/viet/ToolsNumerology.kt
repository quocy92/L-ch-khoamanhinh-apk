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

private data class PinnacleItem(
    val roman: String,
    val title: String,
    val value: Int,
    val ageSpan: String,
    val yearSpan: String,
    val formula: String
)

private data class NineYearSlot(
    val step: Int,
    val year: Int,
    val theme: String,
    val summary: String
)

private data class NumerologyFullReport(
    val cleanName: String,
    val birthDate: LocalDate,
    val targetYear: Int,
    val lifePath: Int,
    val lifePathFormula: String,
    val birthDayNumber: Int,
    val birthDayFormula: String,
    val expression: Int,
    val expressionLetters: String,
    val expressionFormula: String,
    val soulUrge: Int,
    val soulUrgeLetters: String,
    val soulUrgeFormula: String,
    val personality: Int,
    val personalityLetters: String,
    val personalityFormula: String,
    val maturity: Int,
    val maturityFormula: String,
    val attitude: Int,
    val attitudeFormula: String,
    val personalYear: Int,
    val personalYearFormula: String,
    val birthChartCounts: Map<Int, Int>,
    val presentArrows: List<Pair<String, String>>,
    val missingArrows: List<Pair<String, String>>,
    val pinnacles: List<PinnacleItem>,
    val potentialNumbers: List<Int>,
    val potentialFormula: String,
    val karmicChecks: List<Pair<String, String>>,
    val aptitudes: Map<String, Int>,
    val nineYearCycle: List<NineYearSlot>
)

private object LocalNumerologyEngine {
    private val PYTHAGORAS: Map<Char, Int> = mapOf(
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

    private val ARROW_DEFS = listOf(
        Triple("Mũi tên Quyết tâm (1-5-9)", listOf(1, 5, 9), "Kiên định mục tiêu, chịu áp lực tốt, làm tới cùng."),
        Triple("Mũi tên Tâm linh (3-5-7)", listOf(3, 5, 7), "Trực giác mạnh, thích chiều sâu triết lý và chiêm nghiệm."),
        Triple("Mũi tên Cảm xúc (2-5-8)", listOf(2, 5, 8), "Giàu đồng cảm, dễ kết nối và thấu hiểu người xung quanh."),
        Triple("Mũi tên Thực tế (1-4-7)", listOf(1, 4, 7), "Tổ chức tốt, thiên về thao tác, kỹ thuật và thực chứng."),
        Triple("Mũi tên Ý chí (4-5-6)", listOf(4, 5, 6), "Giữ kỷ luật cao, có trách nhiệm với gia đình và tập thể."),
        Triple("Mũi tên Hoạt động (7-8-9)", listOf(7, 8, 9), "Năng lượng dồi dào, thích trải nghiệm và dịch chuyển."),
        Triple("Mũi tên Kế hoạch (1-2-3)", listOf(1, 2, 3), "Lập kế hoạch mạch lạc, có thứ tự ưu tiên rõ ràng."),
        Triple("Mũi tên Sáng tạo (3-6-9)", listOf(3, 6, 9), "Tư duy thẩm mỹ, linh hoạt ý tưởng và truyền cảm hứng.")
    )

    private val YEAR_THEMES: Map<Int, Pair<String, String>> = mapOf(
        1 to ("Khởi đầu mới" to "Mở dự án, định hình hướng đi độc lập."),
        2 to ("Kết nối & hợp tác" to "Lắng nghe, xây dựng mối quan hệ và sự cân bằng."),
        3 to ("Sáng tạo & giao tiếp" to "Thể hiện bản thân, học kỹ năng và mở rộng mạng lưới."),
        4 to ("Nền tảng & kỷ luật" to "Tích lũy, tối ưu quy trình, xử lý việc thực tế."),
        5 to ("Chuyển dịch & cơ hội" to "Thích nghi nhanh, đổi mới, đi lại và thử nghiệm."),
        6 to ("Trách nhiệm & gia đình" to "Chăm sóc tổ ấm, cam kết dài hạn, hoàn thiện cam kết."),
        7 to ("Chiêm nghiệm & chiều sâu" to "Rà soát chiến lược, học hỏi chuyên sâu, giữ sức khỏe."),
        8 to ("Thành tựu & tài chính" to "Gặt hái, quản trị dòng tiền, mở rộng quy mô có kiểm soát."),
        9 to ("Hoàn tất & chuyển giao" to "Tổng kết chu kỳ, buông bỏ phần dư thừa để đón vòng mới.")
    )

    private fun reduceKeepMaster(n: Int): Pair<Int, String> {
        if (n <= 0) return 0 to "0"
        var v = n
        val steps = mutableListOf(v.toString())
        while (v > 9 && v !in setOf(11, 22, 33)) {
            val digits = v.toString().map { it.digitToInt() }
            v = digits.sum()
            steps += "${digits.joinToString("+")} = $v"
        }
        return v to steps.joinToString(" → ")
    }

    private fun reduceSingle(n: Int): Pair<Int, String> {
        if (n <= 0) return 0 to "0"
        var v = n
        val steps = mutableListOf(v.toString())
        while (v > 9) {
            val digits = v.toString().map { it.digitToInt() }
            v = digits.sum()
            steps += "${digits.joinToString("+")} = $v"
        }
        return v to steps.joinToString(" → ")
    }

    private fun normalizeWord(word: String): String =
        Normalizer.normalize(word.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace('đ', 'd')
            .filter { it in 'a'..'z' }

    fun analyze(name: String, birth: LocalDate, targetYear: Int): NumerologyFullReport {
        val cleanName = name.trim()
        val words = cleanName.split(Regex("\\s+")).filter { it.isNotBlank() }

        val allTokens = mutableListOf<String>()
        val vowelTokens = mutableListOf<String>()
        val consonantTokens = mutableListOf<String>()
        var vowelSum = 0
        var consonantSum = 0
        var rawNameSum = 0

        val aptitudes = linkedMapOf(
            "Thể chất" to 0,
            "Cảm xúc" to 0,
            "Trí tuệ" to 0,
            "Tinh thần" to 0
        )

        words.forEach { rawWord ->
            val norm = normalizeWord(rawWord)
            norm.forEachIndexed { idx, ch ->
                val digit = PYTHAGORAS[ch] ?: 0
                val prev = norm.getOrNull(idx - 1)
                val next = norm.getOrNull(idx + 1)
                val isVowel = ch in setOf('a', 'e', 'i', 'o', 'u') ||
                    (ch == 'y' && prev !in setOf('a', 'e', 'i', 'o', 'u') && next !in setOf('a', 'e', 'i', 'o', 'u'))

                rawNameSum += digit
                allTokens += "${ch.uppercaseChar()}=$digit"
                if (isVowel) {
                    vowelSum += digit
                    vowelTokens += "${ch.uppercaseChar()}=$digit"
                } else {
                    consonantSum += digit
                    consonantTokens += "${ch.uppercaseChar()}=$digit"
                }

                val group = when (digit) {
                    4, 5 -> "Thể chất"
                    2, 3, 6 -> "Cảm xúc"
                    1, 7 -> "Trí tuệ"
                    else -> "Tinh thần"
                }
                aptitudes[group] = (aptitudes[group] ?: 0) + 1
            }
        }

        val birthDigits = "${birth.dayOfMonth}${birth.monthValue}${birth.year}".map { it.digitToInt() }
        val birthDigitsSum = birthDigits.sum()
        val (lifePath, lpSteps) = reduceKeepMaster(birthDigitsSum)
        val lifePathFormula = "${birthDigits.joinToString("+")} = $birthDigitsSum → $lpSteps"

        val dayDigits = birth.dayOfMonth.toString().map { it.digitToInt() }
        val daySum = dayDigits.sum()
        val (birthDayNumber, bdSteps) = reduceSingle(daySum)
        val birthDayFormula = if (dayDigits.size > 1) "${dayDigits.joinToString("+")} = $daySum → $bdSteps" else "$birthDayNumber"

        val totalNameSum = vowelSum + consonantSum
        val (expression, expSteps) = if (totalNameSum == 0) 0 to "0" else reduceKeepMaster(totalNameSum)
        val (soulUrge, soulSteps) = if (vowelSum == 0) 0 to "0" else reduceKeepMaster(vowelSum)
        val (personality, persSteps) = if (consonantSum == 0) 0 to "0" else reduceKeepMaster(consonantSum)

        val (maturity, matSteps) = if (expression == 0) lifePath to "$lifePath" else reduceKeepMaster(lifePath + expression)
        val maturityFormula = if (expression == 0) "Chưa nhập tên (dùng số chủ đạo $lifePath)" else "$lifePath + $expression = ${lifePath + expression} → $matSteps"

        val monthSingle = reduceSingle(birth.monthValue).first
        val yearSingle = reduceSingle(birth.year).first
        val daySingle = reduceSingle(birth.dayOfMonth).first
        val (attitude, attSteps) = reduceSingle(daySingle + monthSingle)
        val attitudeFormula = "Ngày($daySingle) + Tháng($monthSingle) = ${daySingle + monthSingle} → $attSteps"

        val pyDigits = "${birth.dayOfMonth}${birth.monthValue}$targetYear".map { it.digitToInt() }
        val pySum = pyDigits.sum()
        val (personalYear, pySteps) = reduceSingle(pySum)
        val personalYearFormula = "${pyDigits.joinToString("+")} = $pySum → $pySteps"

        val chartDigits = buildList {
            birth.dayOfMonth.toString().forEach { if (it != '0') add(it.digitToInt()) }
            birth.monthValue.toString().forEach { if (it != '0') add(it.digitToInt()) }
            birth.year.toString().forEach { if (it != '0') add(it.digitToInt()) }
        }
        val chartCounts = (1..9).associateWith { d -> chartDigits.count { it == d } }

        val presentArrows: List<Pair<String, String>> = ARROW_DEFS
            .filter { (_, seq, _) -> seq.all { (chartCounts[it] ?: 0) > 0 } }
            .map { (nameArrow, _, desc) -> nameArrow to desc }
        val missingArrows: List<Pair<String, String>> = ARROW_DEFS
            .filter { (_, seq, _) -> seq.all { (chartCounts[it] ?: 0) == 0 } }
            .map { (nameArrow, _, desc) -> "Thiếu $nameArrow" to "Cần bù đắp: $desc" }

        val baseSpan = (36 - reduceSingle(lifePath).first).coerceIn(18, 35)
        val p1Val = reduceSingle(monthSingle + daySingle).first
        val p2Val = reduceSingle(daySingle + yearSingle).first
        val p3Val = reduceSingle(p1Val + p2Val).first
        val p4Val = reduceSingle(monthSingle + yearSingle).first
        val birthYr = birth.year
        val pinnacles = listOf(
            PinnacleItem("I", "Đỉnh cao 1", p1Val, "0–$baseSpan tuổi", "$birthYr–${birthYr + baseSpan}", "Tháng($monthSingle) + Ngày($daySingle) = $p1Val"),
            PinnacleItem("II", "Đỉnh cao 2", p2Val, "${baseSpan + 1}–${baseSpan + 9} tuổi", "${birthYr + baseSpan + 1}–${birthYr + baseSpan + 9}", "Ngày($daySingle) + Năm($yearSingle) = $p2Val"),
            PinnacleItem("III", "Đỉnh cao 3", p3Val, "${baseSpan + 10}–${baseSpan + 18} tuổi", "${birthYr + baseSpan + 10}–${birthYr + baseSpan + 18}", "Đỉnh I($p1Val) + Đỉnh II($p2Val) = $p3Val"),
            PinnacleItem("IV", "Đỉnh cao 4", p4Val, "Từ ${baseSpan + 19} tuổi", "Từ ${birthYr + baseSpan + 19}", "Tháng($monthSingle) + Năm($yearSingle) = $p4Val")
        )

        val maxFreq = chartCounts.values.maxOrNull() ?: 0
        val potentialNumbers = if (maxFreq > 0) chartCounts.filterValues { it == maxFreq }.keys.sorted() else emptyList()
        val potentialFormula = if (potentialNumbers.isEmpty()) "Chưa có" else "Xuất hiện $maxFreq lần: ${potentialNumbers.joinToString(", ")}"

        val karmicDebts = setOf(13, 14, 16, 19)
        val karmicChecks: List<Pair<String, String>> = listOf(
            "Ngày sinh" to if (birth.dayOfMonth in karmicDebts) "Có số nghiệp quả ${birth.dayOfMonth}" else "Không có",
            "Số chủ đạo" to if (birthDigitsSum in karmicDebts) "Có số nghiệp quả $birthDigitsSum" else "Không có",
            "Họ tên" to if (rawNameSum in karmicDebts || totalNameSum in karmicDebts) "Có số nghiệp quả" else "Không có"
        )

        val cycleStartYear = targetYear - (personalYear - 1)
        val nineYearCycle = (1..9).map { step ->
            val yr = cycleStartYear + (step - 1)
            val pair = YEAR_THEMES[step] ?: ("Chu kỳ $step" to "")
            NineYearSlot(step, yr, pair.first, pair.second)
        }

        return NumerologyFullReport(
            cleanName = cleanName,
            birthDate = birth,
            targetYear = targetYear,
            lifePath = lifePath,
            lifePathFormula = lifePathFormula,
            birthDayNumber = birthDayNumber,
            birthDayFormula = birthDayFormula,
            expression = expression,
            expressionLetters = allTokens.joinToString(" · "),
            expressionFormula = if (totalNameSum == 0) "Chưa nhập tên" else "$totalNameSum → $expSteps",
            soulUrge = soulUrge,
            soulUrgeLetters = vowelTokens.joinToString(" · "),
            soulUrgeFormula = if (vowelSum == 0) "Không có nguyên âm" else "$vowelSum → $soulSteps",
            personality = personality,
            personalityLetters = consonantTokens.joinToString(" · "),
            personalityFormula = if (consonantSum == 0) "Không có phụ âm" else "$consonantSum → $persSteps",
            maturity = maturity,
            maturityFormula = maturityFormula,
            attitude = attitude,
            attitudeFormula = attitudeFormula,
            personalYear = personalYear,
            personalYearFormula = personalYearFormula,
            birthChartCounts = chartCounts,
            presentArrows = presentArrows,
            missingArrows = missingArrows,
            pinnacles = pinnacles,
            potentialNumbers = potentialNumbers,
            potentialFormula = potentialFormula,
            karmicChecks = karmicChecks,
            aptitudes = aptitudes,
            nineYearCycle = nineYearCycle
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
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
}

@Composable
fun Rows(items: List<Pair<String, String>>) = Panel {
    items.forEachIndexed { idx, pair ->
        if (idx > 0) HorizontalDivider(color = NumBorder)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(pair.first, fontWeight = FontWeight.SemiBold, color = NumBlue, fontSize = 13.sp)
            Text(pair.second, color = Color(0xFF0F172A), fontSize = 14.sp)
        }
    }
}

@Composable
fun Gender(male: Boolean, onChange: (Boolean) -> Unit) {
    Choices(listOf("Nam", "Nữ"), if (male) 0 else 1) { onChange(it == 0) }
}

@Composable
fun NumerologyTool() {
    var name by rememberSaveable { mutableStateOf("") }
    var epoch by rememberSaveable { mutableStateOf(LocalDate.of(1992, 7, 18).toEpochDay()) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var arrowTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedMetric by rememberSaveable { mutableStateOf("Chủ đạo") }

    val birth = LocalDate.ofEpochDay(epoch)
    val year = LunarCalendar.today().year
    val report = remember(name, epoch, year) { LocalNumerologyEngine.analyze(name, birth, year) }

    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Họ và tên khai sinh") },
        placeholder = { Text("Nhập họ tên bất kỳ") },
        singleLine = true
    )
    DatePickButton("Ngày sinh dương lịch", birth) { epoch = it.toEpochDay() }

    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = NumBlue) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                report.cleanName.ifEmpty { "Chưa nhập họ tên" },
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            Text(
                "Sinh ${birth.dayOfMonth}/${birth.monthValue}/${birth.year} · Năm cá nhân ${report.targetYear}: ${report.personalYear}",
                color = NumGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    Choices(listOf("Cơ bản", "Mở rộng", "Chuyên sâu"), tab) { tab = it }

    when (tab) {
        0 -> {
            val basicItems = listOf(
                Triple("Chủ đạo", report.lifePath, report.lifePathFormula),
                Triple("Ngày sinh", report.birthDayNumber, report.birthDayFormula),
                Triple("Sứ mệnh", report.expression, report.expressionFormula),
                Triple("Linh hồn", report.soulUrge, report.soulUrgeFormula),
                Triple("Nhân cách", report.personality, report.personalityFormula)
            )
            QuickBadgeStrip(basicItems.map { it.first to it.second }, selectedMetric) { selectedMetric = it }
            val active = basicItems.firstOrNull { it.first == selectedMetric } ?: basicItems.first()

            NumAccordion("Chỉ số ${active.first}: ${active.second}", expanded = true) {
                Text("Công thức: ${active.third}", fontSize = 13.sp, color = NumBlue, fontWeight = FontWeight.SemiBold)
                if (active.first == "Sứ mệnh" && report.expressionLetters.isNotEmpty()) {
                    Text("Bảng chữ cái: ${report.expressionLetters}", fontSize = 12.sp, color = ToolSub)
                }
                if (active.first == "Linh hồn" && report.soulUrgeLetters.isNotEmpty()) {
                    Text("Nguyên âm: ${report.soulUrgeLetters}", fontSize = 12.sp, color = ToolSub)
                }
                if (active.first == "Nhân cách" && report.personalityLetters.isNotEmpty()) {
                    Text("Phụ âm: ${report.personalityLetters}", fontSize = 12.sp, color = ToolSub)
                }
            }

            NumAccordion("Biểu đồ ngày sinh (1–9)", expanded = true) {
                listOf(listOf(3, 6, 9), listOf(2, 5, 8), listOf(1, 4, 7)).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { d ->
                            val cnt = report.birthChartCounts[d] ?: 0
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (cnt > 0) Color(0xFFEFF6FF) else NumBg)
                                    .border(1.dp, NumBorder, RoundedCornerShape(12.dp))
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (cnt > 0) d.toString().repeat(cnt) else "—",
                                    fontWeight = FontWeight.Bold,
                                    color = if (cnt > 0) NumBlue else ToolSub
                                )
                            }
                        }
                    }
                }
                Choices(listOf("Mũi tên cá tính", "Mũi tên thiếu hụt"), arrowTab) { arrowTab = it }
                val listArrows: List<Pair<String, String>> =
                    if (arrowTab == 0) report.presentArrows else report.missingArrows
                if (listArrows.isEmpty()) {
                    Text(
                        if (arrowTab == 0) "Chưa hình thành mũi tên cá tính đầy đủ." else "Không có mũi tên thiếu hụt.",
                        fontSize = 13.sp,
                        color = ToolSub
                    )
                } else {
                    Rows(listArrows)
                }
            }
        }

        1 -> {
            val extItems = listOf(
                Triple("Trưởng thành", report.maturity, report.maturityFormula),
                Triple("Thái độ", report.attitude, report.attitudeFormula),
                Triple("Năm ${report.targetYear}", report.personalYear, report.personalYearFormula)
            )
            QuickBadgeStrip(extItems.map { it.first to it.second }, selectedMetric) { selectedMetric = it }

            NumAccordion("Công thức năm cá nhân ${report.targetYear}", expanded = true) {
                Text(report.personalYearFormula, fontSize = 14.sp, color = NumBlue, fontWeight = FontWeight.SemiBold)
            }
            NumAccordion("Chu kỳ 9 năm", expanded = true) {
                report.nineYearCycle.forEach { slot ->
                    val marker = if (slot.year == report.targetYear) " (Hiện tại)" else ""
                    Text("Năm ${slot.step} · ${slot.year}$marker — ${slot.theme}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(slot.summary, fontSize = 12.sp, color = ToolSub)
                }
            }
        }

        else -> {
            NumAccordion("Kim tự tháp 4 đỉnh cao", expanded = true) {
                val p = report.pinnacles
                if (p.size == 4) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        PinnacleChip(p[3], Modifier.width(150.dp))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PinnacleChip(p[2], Modifier.weight(1f))
                        PinnacleChip(p[1], Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        PinnacleChip(p[0], Modifier.width(170.dp))
                    }
                }
            }
            NumAccordion("Số tiềm năng & Nghiệp quả", expanded = true) {
                Text("Tiềm năng: ${report.potentialFormula}", fontSize = 13.sp)
                Rows(report.karmicChecks)
            }
            NumAccordion("4 năng lực bẩm sinh", expanded = false) {
                Rows(report.aptitudes.entries.map { it.key to "${it.value} chữ cái" })
            }
        }
    }
}

@Composable
private fun PinnacleChip(item: PinnacleItem, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = NumBlue,
        border = BorderStroke(1.5.dp, NumGold)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text("Đỉnh ${item.roman} · Số ${item.value}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(item.ageSpan, color = NumGold, fontSize = 11.sp)
            Text(item.yearSpan, color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp)
        }
    }
}

@Composable
private fun QuickBadgeStrip(items: List<Pair<String, Int>>, selected: String, onPick: (String) -> Unit) {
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
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(if (active) NumBlue else NumBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(value.toString(), color = if (active) Color.White else NumBlue, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(4.dp))
                Text(label, fontSize = 11.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun NumAccordion(title: String, expanded: Boolean, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable(title) { mutableStateOf(expanded) }
    Panel {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { open = !open },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, Modifier.weight(1f), fontWeight = FontWeight.Bold, color = NumBlue, fontSize = 14.sp)
            Text(if (open) "−" else "+", fontWeight = FontWeight.Bold, color = NumBlue, fontSize = 18.sp)
        }
        AnimatedVisibility(visible = open) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
        }
    }
}
