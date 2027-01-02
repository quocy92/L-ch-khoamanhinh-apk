package com.licham.viet

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.time.LocalDate

private val GlassRed = Color(0xFFB91C1C)
private val GlassInk = Color(0xFF111827)
private val GlassSub = Color(0xFF6B7280)
private val GlassGreen = Color(0xFF15803D)

private val GlassFillIdle = Brush.linearGradient(
    listOf(Color(0x18FFFFFF), Color(0x06FFFFFF))
)
private val GlassFillActive = Brush.linearGradient(
    listOf(Color(0x30FFFFFF), Color(0x0EFFFFFF))
)
private val GlassRimIdle = Brush.verticalGradient(
    listOf(Color(0xB3FFFFFF), Color(0x26000000))
)
private val GlassRimActive = Brush.verticalGradient(
    listOf(Color(0xE6FFFFFF), GlassRed.copy(alpha = 0.65f), Color(0x33FFFFFF))
)

/** Bỏ dấu để gõ "tet" vẫn tìm được "Tết". */
private fun plain(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
    .replace(Regex("\\p{Mn}+"), "").replace('đ', 'd')

private data class Upcoming(val event: Event, val date: LocalDate, val own: Boolean)

@Composable
private fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) GlassFillActive else GlassFillIdle)
            .border(
                width = if (selected) 1.3.dp else 1.dp,
                brush = if (selected) GlassRimActive else GlassRimIdle,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) GlassRed else Color(0xFF374151),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EventsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { Store(context) }

    var events by remember { mutableStateOf(runCatching { store.events }.getOrDefault(emptyList())) }
    var category by remember { mutableStateOf(-1) }
    var query by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    var quickAdding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Event?>(null) }
    val today = LunarCalendar.today()
    var byDate by rememberSaveable { mutableStateOf(false) }

    val all by produceState<List<Upcoming>?>(null, events, today) {
        value = withContext(Dispatchers.Default) {
            (events.map { it to true } + HOLIDAYS.map { it to false }).mapNotNull { (e, own) ->
                (0L..420L).asSequence().map { today.plusDays(it) }.firstOrNull { e.on(it) }
                    ?.let { Upcoming(e, it, own) }
            }.sortedBy { it.date }
        }
    }
    val shown = all?.filter {
        (category < 0 || it.event.type == category) && plain(it.event.name).contains(plain(query ?: ""))
    }

    fun save(list: List<Event>) {
        store.events = list
        events = list
        adding = false
        quickAdding = false
        editing = null
        scope.launch(Dispatchers.Default) { Reminders.sync(context.applicationContext) }
    }

    PaperBackground {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "SỰ KIỆN",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = GlassInk
                    )
                    Text(
                        text = "${shown?.size ?: events.size} mục · Kính lỏng",
                        fontSize = 12.sp,
                        color = GlassSub
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassFillIdle)
                        .border(1.dp, GlassRimIdle, RoundedCornerShape(12.dp))
                        .clickable { byDate = false; query = if (query == null) "" else null }
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text(
                        if (query == null) "Tìm" else "Huỷ",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF374151)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassFillActive)
                        .border(1.2.dp, GlassRimActive, RoundedCornerShape(12.dp))
                        .clickable { quickAdding = true }
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text("Nhanh", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GlassRed)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassFillActive)
                        .border(1.2.dp, GlassRimActive, RoundedCornerShape(12.dp))
                        .clickable { editing = null; adding = true }
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text("＋", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = GlassRed)
                }
            }

            Spacer(Modifier.height(8.dp))
            Choices(listOf("Sắp tới", "Theo ngày"), if (byDate) 1 else 0) { byDate = it == 1 }

            if (byDate) DayEvents(events, today, Modifier.weight(1f)) else {
            query?.let { q ->
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = q,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0x28FFFFFF),
                        unfocusedContainerColor = Color(0x18FFFFFF),
                        focusedBorderColor = GlassRed,
                        unfocusedBorderColor = Color(0x66FFFFFF)
                    ),
                    placeholder = { Text("Tìm sự kiện...", color = GlassSub) }
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf(-1) + TYPE_ORDER).forEach { t ->
                    GlassChip(
                        label = if (t < 0) "Tất cả" else EVENT_TYPES[t],
                        selected = category == t,
                        onClick = { category = t }
                    )
                }
            }

            if (Build.VERSION.SDK_INT >= 31 && !Scheduler.canExact(context)) {
                TextButton({
                    context.startActivity(
                        Intent(
                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:${context.packageName}")
                        )
                    )
                }) { Text("Cho phép nhắc đúng giờ", color = GlassRed) }
            }

            Spacer(Modifier.height(8.dp))

            if (shown == null) {
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                    CircularProgressIndicator(color = GlassRed)
                }
            } else if (shown.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                    Text("Không có sự kiện nào.", color = GlassSub)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = shown,
                        key = { "${it.own}_${it.event.id}_${it.event.name}_${it.date.toEpochDay()}" }
                    ) { item ->
                        val l = LunarCalendar.toLunar(item.date)
                        val left = item.date.toEpochDay() - today.toEpochDay()
                        val isToday = left == 0L
                        val shape = RoundedCornerShape(22.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(if (isToday) GlassFillActive else GlassFillIdle)
                                .border(
                                    width = if (isToday) 1.3.dp else 1.dp,
                                    brush = if (isToday) GlassRimActive else GlassRimIdle,
                                    shape = shape
                                )
                                .clickable(enabled = item.own) { editing = item.event; adding = true }
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        item.event.name,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = GlassInk
                                    )
                                    Text(
                                        text = if (isToday) "Hôm nay" else "$left ngày nữa",
                                        color = if (isToday) GlassRed else GlassSub,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "%02d-%02d-%d".format(item.date.dayOfMonth, item.date.monthValue, item.date.year),
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = GlassInk
                                    )
                                    Text(
                                        "${l.text.replace('/', '-')} âm lịch",
                                        color = GlassGreen,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }

    if (adding) {
        val old = editing
        EventForm(
            old, today, if (category < 0) 0 else category,
            { adding = false; editing = null },
            { save(events - listOfNotNull(old).toSet()) }
        ) { e ->
            save(if (old == null) events + e else events.map { if (it == old) e else it })
        }
    }

    if (quickAdding) {
        QuickAdd(
            onClose = { quickAdding = false },
            onSave = { e -> save(events + e) }
        )
    }
}

/** Sự kiện Việt Nam, quốc tế và của bạn trong một ngày bất kỳ. */
@Composable
private fun DayEvents(events: List<Event>, today: LocalDate, modifier: Modifier) {
    val context = LocalContext.current
    var epoch by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    val date = LocalDate.ofEpochDay(epoch)
    val l = LunarCalendar.toLunar(date)
    val list = remember(epoch) { observancesOn(date) }
    val own = events.filter { it.on(date) }.map { it.name }

    Column(modifier.verticalScroll(rememberScrollState()).padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton({ epoch-- }) { Text("←", fontSize = 22.sp) }
            TextButton({
                android.app.DatePickerDialog(context,
                    { _, y, m, d -> epoch = LocalDate.of(y, m + 1, d).toEpochDay() },
                    date.year, date.monthValue - 1, date.dayOfMonth).show()
            }, Modifier.weight(1f)) {
                Text("${if (date == today) "Hôm nay, " else ""}${date.dayOfMonth}/${date.monthValue}/${date.year} ▾",
                    fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            TextButton({ epoch++ }) { Text("→", fontSize = 22.sp) }
        }
        Text("Âm lịch: ${l.text}, ngày ${LunarCalendar.canChiDay(date)}", color = GlassGreen, fontSize = 13.sp)
        if (date != today) TextButton({ epoch = today.toEpochDay() }) { Text("Về hôm nay") }
        listOf("Của bạn" to own, "Việt Nam" to list.filter { it.vietnam }.map { it.name },
            "Quốc tế" to list.filter { !it.vietnam }.map { it.name }).forEach { (title, names) ->
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = Color.White) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, fontWeight = FontWeight.Bold, color = GlassRed)
                    if (names.isEmpty()) Text("Chưa có sự kiện trong dữ liệu.", color = GlassSub, fontSize = 14.sp)
                    names.forEach { Text("• $it", color = GlassInk, fontSize = 15.sp) }
                }
            }
        }
    }
}
