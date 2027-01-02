package com.licham.viet

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val VN_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

fun LocalDate.show(): String = format(VN_DATE_FMT)

internal val ToolRed = Color(0xFFB91C1C)
internal val ToolSub = Color(0xFF6B7280)
internal val ToolGreen = Color(0xFF15803D)

private val TOOLS = listOf(
    "📅" to "Ngày tốt xấu", "🔮" to "Tử Vi", "🙏" to "Văn Khấn", "🧭" to "Phong thủy", "☯" to "Bát trạch",
    "📏" to "Thước Lỗ Ban", "🤝" to "Xem tuổi", "🔢" to "Thần số học", "♈" to "12 Cung Hoàng đạo",
)

@Composable
fun UtilitiesScreen() {
    var open by rememberSaveable { mutableIntStateOf(-1) }
    var sub by rememberSaveable { mutableIntStateOf(-1) } // mục con trong Văn khấn, Cung hoàng đạo
    fun back() {
        if (sub >= 0) sub = -1 else open = -1
    }
    BackHandler(open >= 0) { back() }
    PaperBackground {
        key(open, sub) {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().imePadding()
                    .verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (open >= 0) TextButton({ back() }) { Text("‹", fontSize = 28.sp) }
                    Text(if (open < 0) "TIỆN ÍCH" else TOOLS[open].second, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                when (open) {
                    0 -> GoodDayTool()
                    1 -> TuViTool()
                    2 -> PrayerTool(sub) { sub = it }
                    3 -> DirectionTool()
                    4 -> BatTrachTool()
                    5 -> LoBanTool()
                    6 -> AgeTool()
                    7 -> NumerologyTool()
                    8 -> ZodiacTool(sub) { sub = it }
                    else -> TOOLS.indices.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { i ->
                                Surface(
                                    onClick = { open = i }, modifier = Modifier.weight(1f).height(104.dp),
                                    shape = RoundedCornerShape(20.dp), color = Color.White,
                                    border = BorderStroke(1.dp, CardBorder)
                                ) {
                                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center) {
                                        Text(TOOLS[i].first, fontSize = 28.sp, color = ToolRed)
                                        Text(TOOLS[i].second, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                                            textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                    }
                }
                if (open >= 0 && open != 2) Text(
                    "Theo quan niệm dân gian, chỉ nên xem để tham khảo.", color = ToolSub, fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
internal fun Panel(content: @Composable ColumnScope.() -> Unit) = Surface(
    Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = Color.White,
    border = BorderStroke(1.dp, CardBorder)
) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content) }

@Composable
internal fun Rows(rows: List<Pair<String, String>>) = Panel {
    rows.forEach { (label, value) ->
        Column {
            Text(label, color = ToolRed, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(value, fontSize = 15.sp)
        }
    }
}

@Composable
internal fun Gender(male: Boolean, onChange: (Boolean) -> Unit) =
    Choices(listOf("Nam", "Nữ"), if (male) 0 else 1) { onChange(it == 0) }

internal const val LUNAR_NOTE = "Nhập năm sinh âm lịch (sinh trước Tết thì tính năm trước)."

@Composable
internal fun GoodDayTool() {
    var birth by rememberSaveable { mutableIntStateOf(1992) }
    var purpose by rememberSaveable { mutableIntStateOf(0) }
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var onlyGood by rememberSaveable { mutableStateOf(true) }
    val today = remember { LunarCalendar.today() }
    val month = YearMonth.from(today).plusMonths(offset.toLong())
    val p = PURPOSES[purpose]

    YearPick("Năm sinh", birth) { birth = it }
    Text(LUNAR_NOTE, color = ToolSub, fontSize = 12.sp)
    Text("Mục đích", fontWeight = FontWeight.SemiBold)
    Choices(PURPOSES.map { it.name }, purpose) { purpose = it }

    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton({ offset-- }) { Text("←", fontSize = 20.sp) }
        Text("Tháng ${month.monthValue}/${month.year}", Modifier.weight(1f), fontWeight = FontWeight.Bold)
        TextButton({ offset++ }) { Text("→", fontSize = 20.sp) }
    }
    if (p.house) {
        val limits = houseLimits(birth, LunarCalendar.toLunar(month.atDay(15)).year)
        Panel {
            Text(
                if (limits.isEmpty()) "Tuổi ${canChiOf(birth)} không phạm hạn làm nhà trong năm này."
                else "Tuổi ${canChiOf(birth)} phạm ${limits.joinToString()}: nên cân nhắc mượn tuổi.",
                color = if (limits.isEmpty()) ToolGreen else ToolRed
            )
        }
    }
    Choices(listOf("Ngày tốt", "Tất cả"), if (onlyGood) 0 else 1) { onlyGood = it == 0 }
    val days = remember(month, birth, purpose) {
        (1..month.lengthOfMonth()).map { scoreDay(month.atDay(it), birth, p) }
    }
    val shown = days.filter { (offset != 0 || it.date >= today) && (!onlyGood || it.isGood) }
    if (shown.isEmpty()) Text("Không còn ngày phù hợp trong tháng này, hãy xem tháng sau.", color = ToolSub)
    shown.forEach { d ->
        Panel {
            Text(
                "${weekday(d.date)}, ${d.date.show()} (âm ${LunarCalendar.toLunar(d.date).text})",
                fontWeight = FontWeight.Bold
            )
            Text("${d.verdict} cho việc ${p.name.lowercase()}", color = if (d.isGood) ToolGreen else ToolRed)
            Text(d.reasons.joinToString(" · "), color = ToolSub, fontSize = 13.sp)
            Text("Giờ tốt: ${LunarCalendar.goodHours(d.date)}", fontSize = 13.sp)
        }
    }
}

@Composable
internal fun NumerologyTool() {
    var name by rememberSaveable { mutableStateOf("") }
    var epoch by rememberSaveable { mutableStateOf(LocalDate.of(1992, 1, 1).toEpochDay()) }
    val date = LocalDate.ofEpochDay(epoch)
    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Họ và tên") }, singleLine = true)
    DatePickButton("Ngày sinh", date) { epoch = it.toEpochDay() }
    Rows(numerology(name, date, LunarCalendar.today().year))
    // Biểu đồ ngày sinh: số lần xuất hiện của 1..9
    val digits = "${date.dayOfMonth}${date.monthValue}${date.year}"
    Panel {
        Text("Biểu đồ ngày sinh", color = ToolRed, fontWeight = FontWeight.Bold)
        listOf(listOf(3, 6, 9), listOf(2, 5, 8), listOf(1, 4, 7)).forEach { row ->
            Row {
                row.forEach { n ->
                    Text("$n".repeat(digits.count { it == '0' + n }).ifEmpty { "–" }, Modifier.weight(1f),
                        fontSize = 18.sp, textAlign = TextAlign.Center)
                }
            }
        }
        val missing = (1..9).filter { '0' + it !in digits }
        if (missing.isNotEmpty()) Text("Số còn thiếu, nên rèn thêm: ${missing.joinToString()}", fontSize = 14.sp)
    }
}

