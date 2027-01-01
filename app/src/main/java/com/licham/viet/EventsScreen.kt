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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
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

private val GlassAccent = Color(0xFF7DD3FC)
private val GlassInk = Color(0xFFF0F9FF)
private val GlassSub = Color(0xCCFFFFFF)
private val GlassGreen = Color(0xFF4ADE80)

private val GlassFillIdle = Brush.linearGradient(
    listOf(Color(0x1CFFFFFF), Color(0x0AFFFFFF))
)
private val GlassFillActive = Brush.linearGradient(
    listOf(Color(0x33FFFFFF), Color(0x14FFFFFF))
)
private val GlassRimIdle = Brush.verticalGradient(
    listOf(Color(0x66FFFFFF), Color(0x1EFFFFFF))
)
private val GlassRimActive = Brush.verticalGradient(
    listOf(Color(0xE6FFFFFF), GlassAccent.copy(alpha = 0.70f), Color(0x33FFFFFF))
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
            color = if (selected) GlassAccent else GlassInk,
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

    BronzeDrumBackground {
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
                        .clickable { query = if (query == null) "" else null }
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text(
                        if (query == null) "Tìm" else "Huỷ",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = GlassInk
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
                    Text("Nhanh", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GlassAccent)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassFillActive)
                        .border(1.2.dp, GlassRimActive, RoundedCornerShape(12.dp))
                        .clickable { editing = null; adding = true }
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text("＋", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = GlassAccent)
                }
            }

            query?.let { q ->
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = q,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.16f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.10f),
                        focusedBorderColor = GlassAccent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                        focusedTextColor = GlassInk,
                        unfocusedTextColor = GlassInk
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
                }) { Text("Cho phép nhắc đúng giờ", color = GlassAccent) }
            }

            Spacer(Modifier.height(8.dp))

            if (shown == null) {
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                    CircularProgressIndicator(color = GlassAccent)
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
                                        color = if (isToday) Color(0xFFFBBF24) else GlassSub,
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
