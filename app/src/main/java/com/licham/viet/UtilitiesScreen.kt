package com.licham.viet

import android.app.DatePickerDialog
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

private val Red = Color(0xFFB91C1C)
private val Sub = Color(0xFF6B7280)
private val Green = Color(0xFF15803D)

private val TOOLS = listOf(
    "📅" to "Ngày tốt xấu", "🔮" to "Tử Vi", "🙏" to "Văn Khấn",
    "🧭" to "Phong thủy", "🔢" to "Thần số học", "♈" to "12 Cung Hoàng đạo",
)

@Composable
fun UtilitiesScreen() {
    var open by rememberSaveable { mutableIntStateOf(-1) }
    BackHandler(open >= 0) { open = -1 }
    PaperBackground {
        key(open) {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().imePadding()
                    .verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (open >= 0) TextButton({ open = -1 }) { Text("‹", fontSize = 28.sp) }
                    Text(if (open < 0) "TIỆN ÍCH" else TOOLS[open].second, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                when (open) {
                    0 -> GoodDayTool()
                    1 -> HoroscopeTool()
                    2 -> PrayerTool()
                    3 -> FengShuiTool()
                    4 -> NumerologyTool()
                    5 -> ZodiacTool()
                    else -> TOOLS.indices.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { i ->
                                Surface(
                                    onClick = { open = i }, modifier = Modifier.weight(1f).height(112.dp),
                                    shape = RoundedCornerShape(20.dp), color = Color.White,
                                    border = BorderStroke(1.dp, CardBorder)
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.Center) {
                                        Text(TOOLS[i].first, fontSize = 28.sp, color = Red)
                                        Text(TOOLS[i].second, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                if (open >= 0 && open != 2) Text(
                    "Theo quan niệm dân gian, chỉ nên xem để tham khảo.", color = Sub, fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) = Surface(
    Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = Color.White,
    border = BorderStroke(1.dp, CardBorder)
) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content) }

@Composable
private fun Rows(rows: List<Pair<String, String>>) = Panel {
    rows.forEach { (label, value) ->
        Column {
            Text(label, color = Red, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(value, fontSize = 15.sp)
        }
    }
}

@Composable
private fun YearField(label: String, value: String, modifier: Modifier = Modifier.fillMaxWidth(), onChange: (String) -> Unit) =
    OutlinedTextField(
        value, { onChange(it.filter(Char::isDigit).take(4)) }, modifier, label = { Text(label) },
        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )

private fun String.birthYear() = toIntOrNull()?.takeIf { it in 1900..2100 }

@Composable
private fun DateButton(label: String, date: LocalDate?, onPick: (LocalDate) -> Unit) {
    val context = LocalContext.current
    OutlinedButton({
        val d = date ?: LocalDate.of(1995, 1, 1)
        DatePickerDialog(context, { _, y, m, day -> onPick(LocalDate.of(y, m + 1, day)) },
            d.year, d.monthValue - 1, d.dayOfMonth).show()
    }, Modifier.fillMaxWidth()) { Text(date?.let { "$label: ${it.show()}" } ?: "Chọn ${label.lowercase()}") }
}

private fun LocalDate.show() = "%02d-%02d-%d".format(dayOfMonth, monthValue, year)

@Composable
private fun Gender(male: Boolean, onChange: (Boolean) -> Unit) =
    Choices(listOf("Nam", "Nữ"), if (male) 0 else 1) { onChange(it == 0) }

private const val LUNAR_NOTE = "Nhập năm sinh âm lịch (sinh trước Tết thì tính năm trước)."

@Composable
private fun GoodDayTool() {
    var year by rememberSaveable { mutableStateOf("1992") }
    var purpose by rememberSaveable { mutableIntStateOf(0) }
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var onlyGood by rememberSaveable { mutableStateOf(true) }
    val today = remember { LunarCalendar.today() }
    val month = YearMonth.from(today).plusMonths(offset.toLong())
    val p = PURPOSES[purpose]

    YearField("Năm sinh (tuổi)", year) { year = it }
    Text(LUNAR_NOTE, color = Sub, fontSize = 12.sp)
    Text("Mục đích", fontWeight = FontWeight.SemiBold)
    Choices(PURPOSES.map { it.name }, purpose) { purpose = it }
    val birth = year.birthYear() ?: return Text("Nhập năm sinh hợp lệ.", color = Red)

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
                color = if (limits.isEmpty()) Green else Red
            )
        }
    }
    Choices(listOf("Ngày tốt", "Tất cả"), if (onlyGood) 0 else 1) { onlyGood = it == 0 }
    val days = remember(month, birth, purpose) {
        (1..month.lengthOfMonth()).map { scoreDay(month.atDay(it), birth, p) }
    }
    val shown = days.filter { (offset != 0 || it.date >= today) && (!onlyGood || it.isGood) }
    if (shown.isEmpty()) Text("Không còn ngày phù hợp trong tháng này, hãy xem tháng sau.", color = Sub)
    shown.forEach { d ->
        Panel {
            Text(
                "${weekday(d.date)}, ${d.date.show()} (âm ${LunarCalendar.toLunar(d.date).text})",
                fontWeight = FontWeight.Bold
            )
            Text("${d.verdict} cho việc ${p.name.lowercase()}", color = if (d.isGood) Green else Red)
            Text(d.reasons.joinToString(" · "), color = Sub, fontSize = 13.sp)
            Text("Giờ tốt: ${LunarCalendar.goodHours(d.date)}", fontSize = 13.sp)
        }
    }
}

@Composable
private fun HoroscopeTool() {
    var year by rememberSaveable { mutableStateOf("1992") }
    var male by rememberSaveable { mutableStateOf(true) }
    var view by rememberSaveable { mutableIntStateOf(LunarCalendar.toLunar(LunarCalendar.today()).year) }
    YearField("Năm sinh (tuổi)", year) { year = it }
    Text(LUNAR_NOTE, color = Sub, fontSize = 12.sp)
    Gender(male) { male = it }
    val now = LunarCalendar.toLunar(LunarCalendar.today()).year
    Choices(listOf(now, now + 1).map { "$it ${canChiOf(it)}" }, view - now) { view = now + it }
    val birth = year.birthYear()?.takeIf { it <= view } ?: return Text("Nhập năm sinh hợp lệ.", color = Red)
    Rows(horoscope(birth, view, male))
}

@Composable
private fun PrayerTool() {
    val context = LocalContext.current
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var speaking by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS &&
                (engine?.setLanguage(Locale("vi", "VN")) ?: -1) >= TextToSpeech.LANG_AVAILABLE
        }
        engine!!
    }
    DisposableEffect(Unit) {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { if (id == "end") speaking = false }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) { speaking = false }
        })
        onDispose { tts.stop(); tts.shutdown() }
    }
    val prayer = PRAYERS[selected]
    Choices(PRAYERS.map { it.title }, selected) { selected = it; tts.stop(); speaking = false }
    Button({
        if (speaking) { tts.stop(); speaking = false }
        else if (!ready) Toast.makeText(context, "Máy chưa sẵn sàng giọng đọc tiếng Việt.", Toast.LENGTH_LONG).show()
        else {
            // Đọc từng đoạn để không vượt giới hạn độ dài; phần trong ngoặc là chỗ điền nên bỏ qua
            val parts = prayer.body.replace(Regex("\\([^)]*\\)"), "").split("\n\n")
            parts.forEachIndexed { i, text ->
                tts.speak(text, if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null,
                    if (i == parts.lastIndex) "end" else "p$i")
            }
            speaking = true
        }
    }, Modifier.fillMaxWidth()) { Text(if (speaking) "■ Dừng đọc" else "🔊 Đọc văn khấn") }
    Panel {
        Text(prayer.title, fontWeight = FontWeight.Bold, color = Red)
        Text(prayer.body, fontSize = 17.sp, lineHeight = 27.sp)
    }
}

@Composable
private fun FengShuiTool() {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var year by rememberSaveable { mutableStateOf("1992") }
    var male by rememberSaveable { mutableStateOf(true) }
    var year2 by rememberSaveable { mutableStateOf("") }
    var male2 by rememberSaveable { mutableStateOf(false) }
    Choices(listOf("Xem hướng", "Xem tuổi"), mode) { mode = it }
    YearField("Năm sinh của bạn", year) { year = it }
    Text(LUNAR_NOTE, color = Sub, fontSize = 12.sp)
    Gender(male) { male = it }
    val birth = year.birthYear() ?: return Text("Nhập năm sinh hợp lệ.", color = Red)
    if (mode == 0) {
        val k = cungPhi(birth, male)
        Panel {
            Text("${canChiOf(birth)} · Mệnh ${napAm(birth)}", fontWeight = FontWeight.Bold)
            Text("Cung ${cungName(k)}, ${if (eastGroup(k)) "Đông" else "Tây"} tứ trạch")
        }
        val dirs = directions(k)
        fun rows(range: IntRange) = range.map { "${dirs[it]} · ${HUONG[it].first}" to HUONG[it].second }
        Text("Hướng tốt", fontWeight = FontWeight.Bold, color = Green)
        Rows(rows(0..3))
        Text("Hướng xấu", fontWeight = FontWeight.Bold, color = Red)
        Rows(rows(4..7))
    } else {
        YearField("Năm sinh người thứ hai", year2) { year2 = it }
        Gender(male2) { male2 = it }
        val other = year2.birthYear() ?: return Text("Nhập năm sinh người thứ hai để xem hợp tuổi.", color = Sub)
        val (score, rows) = compare(birth, male, other, male2)
        Panel {
            Text("Điểm hợp tuổi: $score/10", fontSize = 20.sp, fontWeight = FontWeight.Bold,
                color = if (score >= 5) Green else Red)
        }
        Rows(rows)
    }
}

@Composable
private fun NumerologyTool() {
    var name by rememberSaveable { mutableStateOf("") }
    var epoch by rememberSaveable { mutableStateOf<Long?>(null) }
    val date = epoch?.let(LocalDate::ofEpochDay)
    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Họ và tên") }, singleLine = true)
    DateButton("Ngày sinh", date) { epoch = it.toEpochDay() }
    if (date != null) Rows(numerology(name, date, LunarCalendar.today().year))
}

@Composable
private fun ZodiacTool() {
    var epoch by rememberSaveable { mutableStateOf<Long?>(null) }
    val date = epoch?.let(LocalDate::ofEpochDay)
    DateButton("Ngày sinh", date) { epoch = it.toEpochDay() }
    if (date == null) return
    val z = zodiacOf(date)
    Panel { Text("${z.symbol} ${z.name}", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Red) }
    Rows(listOf("Nguyên tố" to z.element, "Sao chủ quản" to z.planet, "Tính cách" to z.traits,
        "Điểm mạnh" to z.strong, "Điểm yếu" to z.weak, "Cung hợp" to z.match))
    Text("Ngày ranh giới giữa hai cung có thể lệch 1 ngày tùy năm và giờ sinh.", color = Sub, fontSize = 12.sp)
}
