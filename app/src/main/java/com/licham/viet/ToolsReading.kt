package com.licham.viet

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.util.Locale

data class Prayer(
    val title: String,
    val offerings: String,
    val body: String
)

val PRAYERS: List<Prayer> = listOf(
    Prayer(
        title = "Gia tiên mùng 1, ngày rằm",
        offerings = "Hương, hoa tươi, ngũ quả, trầu cau, nước sạch, mâm cơm chay hoặc mặn.",
        body = "Nam mô A Di Đà Phật! (3 lần)\n\n" +
            "Con lạy chín phương Trời, mười phương Chư Phật, Chư Phật mười phương.\n" +
            "Con kính lạy Hoàng Thiên Hậu Thổ, chư vị Tôn thần.\n" +
            "Con kính lạy Cao Tằng Tổ khảo, Cao Tằng Tổ tỷ, Thúc Bá Đệ Huynh, Cô Di Tỷ Muội nội ngoại hai bên.\n\n" +
            "Tín chủ con là {ten}, ngụ tại {diachi}.\n\n" +
            "Hôm nay là {ngay}. Nhân ngày sóc vọng, con cháu thành tâm sắm sửa hương hoa, lễ vật dâng lên trước án.\n\n" +
            "Cúi xin gia tiên tiền tổ chứng giám lòng thành, phù hộ độ trì cho toàn gia mạnh khỏe, bình an, công việc hanh thông, trên dưới thuận hòa.\n\n" +
            "Nam mô A Di Đà Phật! (3 lần)"
    ),
    Prayer(
        title = "Thần Tài – Thổ Địa",
        offerings = "Hương, hoa cúc/hoa đồng tiền, trái cây, nước, rượu, vàng mã, lễ mặn hoặc chay tùy tâm.",
        body = "Nam mô A Di Đà Phật! (3 lần)\n\n" +
            "Con lạy chín phương Trời, mười phương Chư Phật, Chư Phật mười phương.\n" +
            "Con kính lạy ngài Hoàng Thiên Hậu Thổ, chư vị Tôn thần.\n" +
            "Con kính lạy ngài Thần Tài tiền vị, ngài Thổ Địa chính thần.\n\n" +
            "Tín chủ con là {ten}, ngụ tại {diachi}.\n\n" +
            "Hôm nay là {ngay}, tín chủ con thành tâm dâng lễ cầu tài lộc, buôn may bán đắt, khách hàng thuận hòa, gia đạo yên vui.\n\n" +
            "Nam mô A Di Đà Phật! (3 lần)"
    ),
    Prayer(
        title = "Nhập trạch về nhà mới",
        offerings = "Mâm ngũ quả, hoa tươi, hương đèn, trầu cau, gạo muối, nước sạch, mâm cơm cúng.",
        body = "Nam mô A Di Đà Phật! (3 lần)\n\n" +
            "Con lạy chín phương Trời, mười phương Chư Phật, Chư Phật mười phương.\n" +
            "Con kính lạy Hoàng Thiên Hậu Thổ, chư vị Tôn thần, Bản cảnh Thành Hoàng, Thổ Địa, Táo Phủ Thần Quân.\n\n" +
            "Tín chủ con là {ten}, ngụ tại {diachi}.\n\n" +
            "Hôm nay là {ngay}, gia đình con dọn về nhà mới. Cúi xin chư vị cho phép an cư lập bát hương, phù hộ nhà cửa bình yên, vượng khí.\n\n" +
            "Nam mô A Di Đà Phật! (3 lần)"
    ),
    Prayer(
        title = "Khai trương, mở hàng",
        offerings = "Hương, hoa, ngũ quả, bánh kẹo, nước, gà luộc hoặc xôi chè, bộ lễ khai trương.",
        body = "Nam mô A Di Đà Phật! (3 lần)\n\n" +
            "Con lạy chín phương Trời, mười phương Chư Phật, Chư Phật mười phương.\n" +
            "Con kính lạy Hoàng Thiên Hậu Thổ, chư vị Tôn thần cai quản xứ này.\n\n" +
            "Tín chủ con là {ten}, ngụ tại {diachi}.\n\n" +
            "Hôm nay là {ngay}, tín chủ con khởi sự khai trương. Kính xin chư vị chứng giám, cho đầu xuôi đuôi lọt, phát đạt bền vững.\n\n" +
            "Nam mô A Di Đà Phật! (3 lần)"
    ),
    Prayer(
        title = "Động thổ, sửa chữa",
        offerings = "Hương, hoa, ngũ quả, trầu cau, rượu, gạo muối, xôi gà/lễ chay tùy nghi.",
        body = "Nam mô A Di Đà Phật! (3 lần)\n\n" +
            "Con lạy chín phương Trời, mười phương Chư Phật, Chư Phật mười phương.\n" +
            "Con kính lạy Hoàng Thiên Hậu Thổ, Long Mạch Tôn Thần, Thổ Công Thổ Địa.\n\n" +
            "Tín chủ con là {ten}, ngụ tại {diachi}.\n\n" +
            "Hôm nay là {ngay}, tín chủ con khởi công động thổ. Xin chư vị che chở, thi công an toàn, vạn sự hanh thông.\n\n" +
            "Nam mô A Di Đà Phật! (3 lần)"
    ),
    Prayer(
        title = "Cúng xe, xuất hành",
        offerings = "Hương, hoa, trái cây, nước, trầu cau, bánh kẹo.",
        body = "Nam mô A Di Đà Phật! (3 lần)\n\n" +
            "Con lạy chín phương Trời, mười phương Chư Phật, Chư Phật mười phương.\n" +
            "Con kính lạy chư vị Tôn thần, Tiền đạo thần linh.\n\n" +
            "Tín chủ con là {ten}, ngụ tại {diachi}.\n\n" +
            "Hôm nay là {ngay}, tín chủ con cầu bình an trên mọi nẻo đường, đi đến nơi về đến chốn.\n\n" +
            "Nam mô A Di Đà Phật! (3 lần)"
    ),
    Prayer(
        title = "Cúng tất niên, giao thừa",
        offerings = "Hương, đèn, hoa tươi, ngũ quả, mâm cỗ mặn/chay, trà rượu, trầu cau.",
        body = "Nam mô A Di Đà Phật! (3 lần)\n\n" +
            "Con lạy chín phương Trời, mười phương Chư Phật, Chư Phật mười phương.\n" +
            "Con kính lạy Hoàng Thiên Hậu Thổ, chư vị Tôn thần và gia tiên nội ngoại.\n\n" +
            "Tín chủ con là {ten}, ngụ tại {diachi}.\n\n" +
            "Hôm nay là {ngay}, gia đình con dâng lễ tạ ơn năm cũ đã qua, cầu năm mới an khang thịnh vượng.\n\n" +
            "Nam mô A Di Đà Phật! (3 lần)"
    ),
    Prayer(
        title = "Giỗ chạp, thanh minh",
        offerings = "Hương, hoa, ngũ quả, trầu cau, trà rượu, mâm cơm gia tiên.",
        body = "Nam mô A Di Đà Phật! (3 lần)\n\n" +
            "Con lạy chín phương Trời, mười phương Chư Phật, Chư Phật mười phương.\n" +
            "Con kính lạy gia tiên tiền tổ, chư hương linh nội ngoại.\n\n" +
            "Tín chủ con là {ten}, ngụ tại {diachi}.\n\n" +
            "Hôm nay là {ngay}, con cháu sum họp tưởng nhớ công đức tổ tiên, nguyện cầu gia đạo bình an.\n\n" +
            "Nam mô A Di Đà Phật! (3 lần)"
    )
)

@Composable
private fun PrayerMenuRow(title: String, subtitle: String, onClick: () -> Unit) = Surface(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = Color.White,
    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("$title  ›", fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Color(0xFF0F172A))
        Text(subtitle, color = ToolSub, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
fun PrayerTool(selected: Int, onSelect: (Int) -> Unit) {
    val context = LocalContext.current
    val items = remember(context) { UtilityDataLoader.prayerItems(context) }

    if (selected !in items.indices) {
        var categoryIndex by rememberSaveable { mutableIntStateOf(0) }
        val categories = remember(items) { listOf("Tất cả") + items.map { it.category }.distinct() }
        Choices(categories, categoryIndex) { categoryIndex = it }
        val activeCategory = categories.getOrElse(categoryIndex) { "Tất cả" }
        val filtered = if (activeCategory == "Tất cả") items else items.filter { it.category == activeCategory }

        filtered.forEach { p ->
            val realIndex = items.indexOfFirst { it.id == p.id }.coerceAtLeast(0)
            PrayerMenuRow(
                title = p.title,
                subtitle = "${p.category} · Lễ vật: ${p.offerings}"
            ) { onSelect(realIndex) }
        }
        return
    }

    val prefs = remember { context.getSharedPreferences("vankhan", Context.MODE_PRIVATE) }
    var name by remember { mutableStateOf(prefs.getString("name", "").orEmpty()) }
    var address by remember { mutableStateOf(prefs.getString("address", "").orEmpty()) }
    var size by remember { mutableFloatStateOf(prefs.getFloat("size", 18f)) }
    var rate by remember { mutableFloatStateOf(prefs.getFloat("rate", 0.9f)) }
    var epoch by rememberSaveable { mutableStateOf(LunarCalendar.today().toEpochDay()) }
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
    fun stop() { tts.stop(); speaking = false }

    val prayer: PrayerItem = items[selected]
    val date = LocalDate.ofEpochDay(epoch)
    val l = LunarCalendar.toLunar(date)
    val body = prayer.fill(
        name = name,
        address = address,
        today = "ngày ${l.day} tháng ${l.month}${if (l.leap) " nhuận" else ""} năm ${LunarCalendar.canChiYear(l)}"
    )

    Text(prayer.title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = ToolRed)
    Text("Danh mục: ${prayer.category}", color = ToolSub, fontSize = 12.sp)
    Text("Lễ vật gợi ý: ${prayer.offerings}", fontSize = 14.sp)
    OutlinedTextField(
        value = name,
        onValueChange = { name = it; prefs.edit().putString("name", it).apply(); stop() },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Họ tên gia chủ") },
        singleLine = true
    )
    OutlinedTextField(
        value = address,
        onValueChange = { address = it; prefs.edit().putString("address", it).apply(); stop() },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Địa chỉ") }
    )
    DatePickButton("Ngày cúng", date) { epoch = it.toEpochDay(); stop() }
    Panel {
        Text("Cỡ chữ: ${size.toInt()}")
        Slider(size, { size = it }, valueRange = 14f..30f,
            onValueChangeFinished = { prefs.edit().putFloat("size", size).apply() })
        Text("Tốc độ đọc: ${String.format(Locale.US, "%.1f", rate)}x")
        Slider(rate, { rate = it; stop() }, valueRange = 0.5f..1.6f,
            onValueChangeFinished = { prefs.edit().putFloat("rate", rate).apply() })
    }
    Button(
        onClick = {
            if (speaking) stop()
            else if (!ready) Toast.makeText(context, "Máy chưa sẵn sàng giọng đọc tiếng Việt.", Toast.LENGTH_LONG).show()
            else {
                tts.setSpeechRate(rate)
                val parts = body.replace(Regex("\\([^)]*\\)"), "").split("\n\n")
                parts.forEachIndexed { i, text ->
                    tts.speak(
                        text,
                        if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                        null,
                        if (i == parts.lastIndex) "end" else "p$i"
                    )
                }
                speaking = true
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) { Text(if (speaking) "■ Dừng đọc" else "🔊 Đọc văn khấn") }
    Panel { Text(body, fontSize = size.sp, lineHeight = (size * 1.55f).sp) }
}

@Composable
fun ZodiacTool(selected: Int, onSelect: (Int) -> Unit) {
    if (selected !in ZODIACS.indices) {
        var mode by rememberSaveable { mutableIntStateOf(0) }
        var epoch by rememberSaveable { mutableStateOf(LocalDate.of(1992, 1, 1).toEpochDay()) }
        var viewEpoch by rememberSaveable { mutableStateOf(LunarCalendar.today().toEpochDay()) }

        Choices(listOf("Theo ngày sinh", "Xem theo ngày"), mode) { mode = it }
        if (mode == 0) {
            val date = LocalDate.ofEpochDay(epoch)
            DatePickButton("Ngày sinh", date) { epoch = it.toEpochDay() }
            val mine = zodiacOf(date)
            Button({ onSelect(ZODIACS.indexOf(mine)) }, Modifier.fillMaxWidth()) {
                Text("Xem cung của bạn: ${mine.symbol} ${mine.name}")
            }
        } else {
            val viewDate = LocalDate.ofEpochDay(viewEpoch)
            DatePickButton("Ngày xem vận cung", viewDate) { viewEpoch = it.toEpochDay() }
            val z = zodiacOf(viewDate)
            val idx = ZODIACS.indexOf(z)
            val dayElement = listOf("Mộc", "Hỏa", "Thổ", "Kim", "Thủy")[
                CAN_NAMES.indexOf(LunarCalendar.canChiDay(viewDate).substringBefore(' ')) / 2
            ]
            val zElement = when (z.element) {
                "Lửa" -> "Hỏa"
                "Đất" -> "Thổ"
                "Nước" -> "Thủy"
                else -> "Kim"
            }
            val vibe = when (elementScore(zElement, dayElement)) {
                2 -> "Thuận khí — dễ gặp cơ hội, hợp giao tiếp và triển khai kế hoạch."
                1 -> "Cân bằng — giữ nhịp ổn định, ưu tiên việc quen tay."
                else -> "Dễ hao sức — tránh quyết định vội, chú ý nghỉ ngơi."
            }
            Panel {
                Text(
                    "${z.symbol} ${z.name} · ${viewDate.dayOfMonth}/${viewDate.monthValue}/${viewDate.year}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = ToolRed
                )
                Text(
                    "Nguyên tố ${z.element} · Ngày ${LunarCalendar.canChiDay(viewDate)} (hành $dayElement)",
                    color = ToolSub,
                    fontSize = 13.sp
                )
                Text(vibe, fontSize = 14.sp)
                Button({ onSelect(idx) }, Modifier.fillMaxWidth()) {
                    Text("Xem chi tiết ${z.name}")
                }
            }
        }

        ZODIACS.forEachIndexed { i, z ->
            val next = ZODIACS[(i + 1) % 12]
            val end = LocalDate.of(2001, next.month, next.day).minusDays(1)
            PrayerMenuRow("${z.symbol} ${z.name}", "${z.day}/${z.month} – ${end.dayOfMonth}/${end.monthValue}") { onSelect(i) }
        }
        return
    }

    val z = ZODIACS[selected]
    Panel {
        Text("${z.symbol} ${z.name}", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = ToolRed)
        Text("Nguyên tố ${z.element} · ${z.planet}")
    }
    Rows(
        listOf("Tính cách" to z.traits, "Điểm mạnh" to z.strong, "Điểm yếu" to z.weak, "Cung hợp" to z.match) +
            ZODIAC_LABELS.zip(ZODIAC_DETAIL[selected])
    )
    Text("Ngày ranh giới giữa hai cung có thể lệch 1 ngày tùy năm và giờ sinh.", color = ToolSub, fontSize = 12.sp)
}
