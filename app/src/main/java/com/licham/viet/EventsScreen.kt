package com.licham.viet

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.time.LocalDate

/** Bỏ dấu để gõ "tet" vẫn tìm được "Tết". */
private fun plain(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
    .replace(Regex("\\p{Mn}+"), "").replace('đ', 'd')

private data class Upcoming(val event: Event, val date: LocalDate, val own: Boolean)

@Composable
fun EventsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { Store(context) }
    var events by remember { mutableStateOf(store.events) }
    var category by remember { mutableStateOf(-1) }
    var query by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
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
                modifier = Modifier.padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "SỰ KIỆN",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = Color(0xFF111827)
                )
                TextButton({ adding = true }) {
                    Text("＋", fontSize = 24.sp, color = Color(0xFFB91C1C))
                }
                TextButton({ query = if (query == null) "" else null }) {
                    Text(
                        if (query == null) "Tìm" else "Huỷ",
                        color = Color(0xFF374151),
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            query?.let { q ->
                OutlinedTextField(
                    value = q,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        unfocusedBorderColor = CardBorder
                    ),
                    placeholder = { Text("Tìm sự kiện...", color = Color(0xFF9CA3AF)) }
                )
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf(-1) + TYPE_ORDER).forEach { t ->
                    val selected = category == t
                    FilterChip(
                        selected = selected,
                        onClick = { category = t },
                        shape = RoundedCornerShape(14.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White,
                            labelColor = Color(0xFF374151),
                            selectedContainerColor = Color(0xFFFEF2F2),
                            selectedLabelColor = Color(0xFFB91C1C)
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = CardBorder,
                            selectedBorderColor = Color(0xFFFCA5A5)
                        ),
                        label = { Text(if (t < 0) "Tất cả" else EVENT_TYPES[t]) }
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
                }) { Text("Cho phép nhắc đúng giờ", color = Color(0xFFB91C1C)) }
            }

            val name = if (category < 0) "" else " \"${EVENT_TYPES[category]}\""
            if (shown == null) {
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFFB91C1C))
                }
            } else if (shown.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                    Text("Không có sự kiện nào.", color = Color(0xFF6B7280))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(shown) { item ->
                        val l = LunarCalendar.toLunar(item.date)
                        val left = item.date.toEpochDay() - today.toEpochDay()
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(enabled = item.own) { editing = item.event; adding = true },
                            shape = RoundedCornerShape(24.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, CardBorder),
                            shadowElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        item.event.name,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = Color(0xFF111827)
                                    )
                                    Text(
                                        text = if (left == 0L) "Hôm nay" else "$left ngày nữa",
                                        color = if (left == 0L) Color(0xFFB91C1C) else Color(0xFF6B7280),
                                        fontWeight = if (left == 0L) FontWeight.SemiBold else FontWeight.Normal,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "%02d-%02d-%d".format(item.date.dayOfMonth, item.date.monthValue, item.date.year),
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = Color(0xFF111827)
                                    )
                                    Text(
                                        "${l.text.replace('/', '-')} âm lịch",
                                        color = Color(0xFF15803D),
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { adding = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB91C1C))
            ) {
                Text("+ Thêm sự kiện$name", fontWeight = FontWeight.SemiBold)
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
}
