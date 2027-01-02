package com.licham.viet

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.roundToInt

@Composable
private fun Owner(content: @Composable (Int, Boolean) -> Unit) {
    var birth by rememberSaveable { mutableIntStateOf(1992) }
    var male by rememberSaveable { mutableStateOf(true) }
    YearPick("Năm sinh gia chủ", birth) { birth = it }
    Gender(male) { male = it }
    content(birth, male)
}

@Composable
fun DirectionTool() {
    var item by rememberSaveable { mutableIntStateOf(0) }
    Text("Bạn muốn xem hướng gì?", fontWeight = FontWeight.SemiBold)
    Choices(PLACEMENTS.map { it.name }, item) { item = it }
    Owner { birth, male ->
        val dirs = directions(cungPhi(birth, male))
        val p = PLACEMENTS[item]
        Panel {
            Text(p.name, color = ToolRed, fontWeight = FontWeight.Bold)
            Text(p.tip, fontSize = 14.sp)
        }
        Rows(p.order.mapIndexed { rank, i -> "${rank + 1}. ${dirs[i]} (${HUONG[i].first})" to HUONG_DETAIL[i] })
        Panel {
            Text("Nên tránh", color = ToolRed, fontWeight = FontWeight.Bold)
            Text((4..7).joinToString { "${dirs[it]} (${HUONG[it].first})" })
        }
    }
}

@Composable
fun BatTrachTool() = Owner { birth, male ->
    val k = cungPhi(birth, male)
    val dirs = directions(k)
    Panel {
        Text("${canChiOf(birth)} · Mệnh ${napAm(birth)}", fontWeight = FontWeight.Bold)
        Text("Cung ${cungName(k)}, ${if (eastGroup(k)) "Đông" else "Tây"} tứ mệnh. Hợp nhà ${if (eastGroup(k)) "Đông" else "Tây"} tứ trạch.")
    }
    // Bàn Bát trạch, phía trên là hướng Bắc
    listOf(listOf("Tây Bắc", "Bắc", "Đông Bắc"), listOf("Tây", "", "Đông"), listOf("Tây Nam", "Nam", "Đông Nam"))
        .forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { dir ->
                    val i = dirs.indexOf(dir)
                    Column(Modifier.weight(1f).height(72.dp)
                        .background(if (i < 0) Color(0xFFFFF7EC) else if (i < 4) Color(0xFFE8F5E9) else Color(0xFFFDECEC),
                            RoundedCornerShape(14.dp))
                        .border(1.dp, CardBorder, RoundedCornerShape(14.dp)),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(if (i < 0) cungName(k) else dir, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        if (i >= 0) Text(HUONG[i].first, fontSize = 12.sp, color = if (i < 4) ToolGreen else ToolRed)
                    }
                }
            }
        }
    Rows((0..7).map { "${HUONG[it].first} · ${dirs[it]}" to HUONG_DETAIL[it] })
}

@Composable
fun LoBanTool() {
    var type by rememberSaveable { mutableIntStateOf(0) }
    var text by rememberSaveable { mutableStateOf("81") }
    val ruler = RULERS[type]
    val cm = (text.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, 2000.0)
    fun set(v: Double) { text = String.format(Locale.US, "%.1f", v.coerceIn(0.0, 2000.0)) }

    Choices(RULERS.map { it.name }, type) { type = it }
    Text(ruler.use, color = ToolSub, fontSize = 13.sp)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton({ set(cm - 0.1) }) { Text("−") }
        OutlinedTextField(text, { text = it.take(7) }, Modifier.weight(1f), label = { Text("Kích thước (cm)") },
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        OutlinedButton({ set(cm + 0.1) }) { Text("+") }
    }
    // Thước kéo được: vạch giữa là kích thước đang xem
    val current by rememberUpdatedState(cm)
    Canvas(Modifier.fillMaxWidth().height(56.dp).pointerInput(Unit) {
        var position = 0.0
        detectHorizontalDragGestures(onDragStart = { position = current }) { change, amount ->
            change.consume()
            position = (position - amount / 8.dp.toPx()).coerceIn(0.0, 2000.0)
            set(position)
        }
    }) {
        val unit = 8.dp.toPx()
        val part = ruler.cycle / ruler.parts.size
        val first = ((cm - size.width / 2 / unit) / part).toInt() - 1
        clipRect {
            for (i in first..first + (size.width / unit / part).toInt() + 3) {
                if (i < 0) continue
                val x = size.width / 2 + ((i * part - cm) * unit).toFloat()
                drawRect(if (ruler.parts[i % ruler.parts.size].second) Color(0xFFC62828) else Color(0xFF212121),
                    Offset(x, 0f), Size((part * unit).toFloat() - 2f, size.height))
            }
        }
        drawLine(Color(0xFFFFC107), Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), 6f)
    }
    Text("Kéo thước để đo. Ô đỏ là cung tốt, ô đen là cung xấu.", fontSize = 12.sp, color = ToolSub)
    val (name, good) = ruler.part(cm)
    Panel {
        Text("$text cm: $name (${if (good) "tốt" else "xấu"})", fontSize = 20.sp, fontWeight = FontWeight.Bold,
            color = if (good) ToolGreen else ToolRed)
    }
    val near = remember(cm, type) {
        (1..2000).asSequence().flatMap { sequenceOf(cm + it / 10.0, cm - it / 10.0) }
            .filter { it > 0 && ruler.part(it).second }.take(40).map { (it * 10).roundToInt() / 10.0 }
            .distinct().take(8).sorted().toList()
    }
    Panel {
        Text("Kích thước tốt gần đó", color = ToolRed, fontWeight = FontWeight.Bold)
        Text(near.joinToString("   ") { "$it (${ruler.part(it).first})" })
    }
}

@Composable
fun AgeTool() {
    var purpose by rememberSaveable { mutableIntStateOf(0) }
    var a by rememberSaveable { mutableIntStateOf(1992) }
    var b by rememberSaveable { mutableIntStateOf(1995) }
    var maleA by rememberSaveable { mutableStateOf(true) }
    var maleB by rememberSaveable { mutableStateOf(false) }
    val now = LunarCalendar.toLunar(LunarCalendar.today()).year
    var year by rememberSaveable { mutableIntStateOf(now + 1) }
    Choices(AGE_PURPOSES, purpose) { purpose = it }
    YearPick(if (purpose == 5) "Năm sinh cô dâu" else "Năm sinh của bạn", a) { a = it }
    if (purpose != 5) Gender(maleA) { maleA = it }
    if (purpose <= 2) {
        YearPick(if (purpose == 0) "Năm sinh đối tác" else "Năm sinh người kia", b) { b = it }
        Gender(maleB) { maleB = it }
    }
    if (purpose >= 2) {
        Text("Năm thực hiện", fontWeight = FontWeight.SemiBold)
        Choices((0..4).map { "${now + it}" }, year - now) { year = now + it }
    }
    fun ranked(title: String, list: List<Pair<Int, Int>>) = list.map { "${it.first} ${canChiOf(it.first)}" to "${it.second}/10" }
    @Composable
    fun table(title: String, list: List<Pair<Int, Int>>) = Panel {
        Text(title, color = ToolRed, fontWeight = FontWeight.Bold)
        ranked(title, list).forEach { (n, s) -> Row { Text(n, Modifier.weight(1f)); Text(s) } }
    }
    when (purpose) {
        0, 1 -> {
            val (score, rows) = compare(a, maleA, b, maleB)
            Panel {
                Text("${AGE_PURPOSES[purpose]}: $score/10", fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    color = if (score >= 5) ToolGreen else ToolRed, textAlign = TextAlign.Center)
            }
            Rows(rows)
            if (purpose == 0) table("Tuổi hợp làm ăn với bạn", bestYears(1960..now - 18, listOf(a to maleA)))
        }
        2 -> {
            val parents = listOf(a to maleA, b to maleB)
            Panel {
                val score = bestYears(year..year, parents).first().second
                Text("Sinh con năm $year ${canChiOf(year)}: $score/10", fontWeight = FontWeight.Bold,
                    color = if (score >= 5) ToolGreen else ToolRed)
            }
            table("Năm sinh con hợp bố mẹ", bestYears(now..now + 12, parents))
        }
        3 -> table("Tuổi xông đất Tết $year", bestYears(1950..year - 18, listOf(a to maleA)).filter {
            !isXung(chiOf(it.first), chiOf(year))
        })
        4 -> {
            val limits = houseLimits(a, year)
            Panel {
                Text(if (limits.isEmpty()) "Năm $year làm nhà được, không phạm hạn."
                else "Năm $year phạm ${limits.joinToString()}.", color = if (limits.isEmpty()) ToolGreen else ToolRed)
                Text("Các năm không phạm: " + (now..now + 12).filter { houseLimits(a, it).isEmpty() }.joinToString())
            }
        }
        else -> {
            val lau = kimLau(ageMu(a, year))
            Panel {
                Text(if (lau == null) "Năm $year cô dâu không phạm Kim Lâu." else "Năm $year phạm $lau.",
                    color = if (lau == null) ToolGreen else ToolRed)
                Text("Các năm đẹp: " + (now..now + 12).filter { kimLau(ageMu(a, it)) == null }.joinToString())
            }
        }
    }
}
