package com.licham.viet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import java.time.YearMonth

val ToolRed = Color(0xFF004AAD)
val ToolGreen = Color(0xFF15803D)
val ToolSub = Color(0xFF475569)
val CardBorder = Color(0xFFE2E8F0)

private val ToolBlue = Color(0xFF004AAD)
private val ToolGold = Color(0xFFFBBF24)
private val ToolSurface = Color(0xFFF8FAFC)

private data class UtilityMenuItem(
    val id: Int,
    val title: String,
    val tag: String,
    val badge: String
)

private val UTILITY_ITEMS = listOf(
    UtilityMenuItem(0, "Ngày tốt xấu", "17", "Lịch"),
    UtilityMenuItem(1, "Tử Vi", "🔮", "Luận giải"),
    UtilityMenuItem(2, "Văn Khấn", "🙏", "Nghi lễ"),
    UtilityMenuItem(3, "Phong thủy", "🧭", "Hướng"),
    UtilityMenuItem(4, "Bát trạch", "☯", "Trạch"),
    UtilityMenuItem(5, "Thước Lỗ Ban", "📏", "Đo đạc"),
    UtilityMenuItem(6, "Xem tuổi", "🤝", "Hợp xung"),
    UtilityMenuItem(7, "Thần số học", "1234", "Số học"),
    UtilityMenuItem(8, "12 Cung Hoàng đạo", "♈", "Cung")
)

@Composable
fun UtilitiesScreen() {
    var activeTool by rememberSaveable { mutableIntStateOf(-1) }
    var prayerSelected by rememberSaveable { mutableIntStateOf(-1) }
    var zodiacSelected by rememberSaveable { mutableIntStateOf(-1) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ToolSurface)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (activeTool >= 0) {
                TextButton(
                    onClick = {
                        when {
                            activeTool == 2 && prayerSelected >= 0 -> prayerSelected = -1
                            activeTool == 8 && zodiacSelected >= 0 -> zodiacSelected = -1
                            else -> activeTool = -1
                        }
                    }
                ) {
                    Text("‹ Quay lại", color = ToolBlue, fontWeight = FontWeight.SemiBold)
                }
            }
            Text(
                text = if (activeTool < 0) "TIỆN ÍCH" else UTILITY_ITEMS.firstOrNull { it.id == activeTool }?.title.orEmpty(),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
        }

        if (activeTool < 0) {
            UTILITY_ITEMS.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        Surface(
                            onClick = {
                                prayerSelected = -1
                                zodiacSelected = -1
                                activeTool = item.id
                            },
                            modifier = Modifier.weight(1f).height(116.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(item.tag, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ToolBlue)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    item.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF0F172A),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                    repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        } else {
            when (activeTool) {
                0 -> GoodDayTool()
                1 -> TuViTool(initialMode = 2)
                2 -> PrayerTool(prayerSelected) { prayerSelected = it }
                3 -> DirectionTool()
                4 -> BatTrachTool()
                5 -> LoBanTool()
                6 -> AgeTool()
                7 -> NumerologyTool()
                8 -> ZodiacTool(zodiacSelected) { zodiacSelected = it }
            }
        }
    }
}

@Composable
fun Choices(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEachIndexed { i, label ->
            val active = i == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) ToolBlue else Color.White)
                    .border(1.dp, if (active) ToolBlue else CardBorder, RoundedCornerShape(12.dp))
                    .clickable { onSelect(i) }
                    .padding(horizontal = 8.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (active) Color.White else Color(0xFF0F172A),
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) = Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = Color.White,
    border = BorderStroke(1.dp, CardBorder)
) {
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
}

@Composable
fun Rows(items: List<Pair<String, String>>) = Panel {
    items.forEachIndexed { idx, (k, v) ->
        if (idx > 0) HorizontalDivider(color = CardBorder)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(k, fontWeight = FontWeight.SemiBold, color = ToolBlue, fontSize = 13.sp)
            Text(v, color = Color(0xFF0F172A), fontSize = 14.sp)
        }
    }
}

@Composable
fun YearPick(label: String, year: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton({ onChange((year - 1).coerceAtLeast(1900)) }) { Text("−") }
        Text("$label: $year (${canChiOf(year)})", Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
        OutlinedButton({ onChange((year + 1).coerceAtMost(2100)) }) { Text("+") }
    }
}

@Composable
fun Gender(male: Boolean, onChange: (Boolean) -> Unit) {
    Choices(listOf("Nam", "Nữ"), if (male) 0 else 1) { onChange(it == 0) }
}

@Composable
fun DatePickButton(label: String, date: LocalDate, onPick: (LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    if (open) WheelDateDialog(date, { open = false }, allowLunar = true) { onPick(it); open = false }
    OutlinedButton({ open = true }, Modifier.fillMaxWidth()) {
        Text("$label: ${date.dayOfMonth}/${date.monthValue}/${date.year}")
    }
}

private data class CustomTaskMatch(
    val label: String,
    val goodTruc: Set<Int>,
    val badTruc: Set<Int>,
    val houseCheck: Boolean
)

private fun matchCustomTask(raw: String): CustomTaskMatch? {
    val q = raw.trim().lowercase()
    if (q.isEmpty()) return null
    val p = PURPOSES.firstOrNull { q in it.name.lowercase() || it.name.lowercase() in q }
    if (p != null) return CustomTaskMatch(raw.trim(), p.good, p.bad, p.house)
    return when {
        listOf("nhập trạch", "dọn nhà", "chuyển nhà", "về nhà mới").any { it in q } ->
            CustomTaskMatch(raw.trim(), setOf(2, 4, 8, 10), setOf(6, 7, 11), true)
        listOf("động thổ", "xây", "sửa nhà", "khởi công").any { it in q } ->
            CustomTaskMatch(raw.trim(), setOf(2, 4, 8, 10), setOf(0, 6, 11), true)
        listOf("khai trương", "mở hàng", "mở bán", "bán hàng").any { it in q } ->
            CustomTaskMatch(raw.trim(), setOf(2, 8, 10), setOf(6, 7, 11), false)
        listOf("hợp đồng", "ký", "đàm phán", "thương lượng").any { it in q } ->
            CustomTaskMatch(raw.trim(), setOf(4, 5, 8), setOf(6, 7), false)
        listOf("đi xa", "xuất hành", "du lịch", "bay").any { it in q } ->
            CustomTaskMatch(raw.trim(), setOf(0, 2, 8, 10), setOf(6, 11), false)
        else -> CustomTaskMatch(raw.trim(), setOf(2, 4, 8, 10), setOf(6, 7), false)
    }
}

private fun scoreForTask(date: LocalDate, birth: Int, task: CustomTaskMatch): DayScore {
    val base = scoreDay(date, birth, Purpose(task.label, task.goodTruc, task.badTruc, task.houseCheck))
    val truc = LunarCalendar.truc(date)
    val extra = mutableListOf<String>()
    var delta = 0
    if (truc in task.goodTruc) { delta += 1; extra += "Hợp việc \"${task.label}\"" }
    if (truc in task.badTruc) { delta -= 1; extra += "Kỵ việc \"${task.label}\"" }
    return base.copy(score = base.score + delta, reasons = base.reasons + extra)
}

@Composable
private fun GoodDayTool() {
    val today = LunarCalendar.today()
    var ymEpoch by rememberSaveable { mutableStateOf(YearMonth.from(today).atDay(1).toEpochDay()) }
    val month = YearMonth.from(LocalDate.ofEpochDay(ymEpoch))
    var birth by rememberSaveable { mutableIntStateOf(1992) }
    var purpose by rememberSaveable { mutableIntStateOf(0) }
    var customTask by rememberSaveable { mutableStateOf("") }

    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton({ ymEpoch = month.minusMonths(1).atDay(1).toEpochDay() }) { Text("‹") }
        Text("Tháng ${month.monthValue}/${month.year}", Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
        OutlinedButton({ ymEpoch = month.plusMonths(1).atDay(1).toEpochDay() }) { Text("›") }
    }
    YearPick("Năm sinh", birth) { birth = it }
    Choices(PURPOSES.map { it.name }.take(4), purpose) { purpose = it }
    OutlinedTextField(
        value = customTask,
        onValueChange = { customTask = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Việc cụ thể cần xem (tùy chọn)") },
        placeholder = { Text("VD: chuyển nhà, ký hợp đồng, mở bán...") },
        singleLine = true
    )

    val p = PURPOSES[purpose]
    val matchedTask = remember(customTask) { matchCustomTask(customTask) }
    val days = remember(month, birth, purpose, matchedTask) {
        (1..month.lengthOfMonth()).map { dayNum ->
            val d = month.atDay(dayNum)
            matchedTask?.let { scoreForTask(d, birth, it) } ?: scoreDay(d, birth, p)
        }
    }
    val taskLabel = matchedTask?.label ?: p.name.lowercase()
    val goodCount = days.count { it.isGood }

    Panel {
        Text("Tháng ${month.monthValue}/${month.year} có $goodCount ngày hợp việc \"$taskLabel\"", fontWeight = FontWeight.Bold, color = ToolBlue)
        Text("Điểm nhấn: ${if (goodCount >= 10) "Nhiều ngày thuận lợi" else "Cần chọn lọc kỹ theo tuổi"}", color = ToolGold, fontWeight = FontWeight.SemiBold)
    }

    days.filter { it.isGood }.take(10).forEach { d ->
        Panel {
            Text("${d.date.dayOfMonth}/${d.date.monthValue} · ${d.verdict} cho việc $taskLabel", fontWeight = FontWeight.SemiBold, color = ToolGreen)
            Text(d.reasons.joinToString(" · "), fontSize = 13.sp, color = ToolSub)
        }
    }
}

@Composable
private fun NumerologyTool() {
    var name by rememberSaveable { mutableStateOf("") }
    var epoch by rememberSaveable { mutableStateOf(LocalDate.of(1992, 7, 18).toEpochDay()) }
    val date = LocalDate.ofEpochDay(epoch)
    val year = LunarCalendar.today().year
    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Họ và tên") }, singleLine = true)
    DatePickButton("Ngày sinh", date) { epoch = it.toEpochDay() }
    val results = remember(name, epoch, year) { numerology(name, date, year) }
    Rows(results)
}
