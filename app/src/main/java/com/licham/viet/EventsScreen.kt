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

private val FlatRed = Color(0xFFDC2626)
private val FlatSheet = Color(0xFFF8FAFC)
private val FlatSheetToday = Color(0xFFFEF2F2)
private val FlatBorder = Color(0xFFE2E8F0)
private val FlatInk = Color(0xFF0F172A)
private val FlatSub = Color(0xFF64748B)
private val FlatGreen = Color(0xFF15803D)
private val FlatOnDark = Color(0xFFF0F9FF)
private val FlatOnDarkSub = Color(0xFFCBD5E1)

/** Bỏ dấu để gõ "tet" vẫn tìm được "Tết". */
private fun plain(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
    .replace(Regex("\\p{Mn}+"), "").replace('đ', 'd')

private data class Upcoming(val event: Event, val date: LocalDate, val own: Boolean)

@Composable
private fun FlatChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) FlatRed else FlatSheet,
        border = BorderStroke(1.dp, if (selected) FlatRed else FlatBorder),
        shadowElevation = 0.dp
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else FlatInk,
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
                        color = FlatOnDark
                    )
                    Text(
                        text = "${shown?.size ?: events.size} mục · Phẳng",
                        fontSize = 12.sp,
                        color = FlatOnDarkSub
                    )
                }
                Surface(
                    modifier = Modifier.clickable { query = if (query == null) "" else null },
                    shape = RoundedCornerShape(12.dp),
                    color = FlatSheet,
                    border = BorderStroke(1.dp, FlatBorder),
                    shadowElevation = 0.dp
                ) {
                    Text(
                        if (query == null) "Tìm" else "Huỷ",
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = FlatInk
                    )
                }
                Surface(
                    modifier = Modifier.clickable { quickAdding = true },
                    shape = RoundedCornerShape(12.dp),
                    color = FlatSheet,
                    border = BorderStroke(1.dp, FlatBorder),
                    shadowElevation = 0.dp
                ) {
                    Text(
                        "Nhanh",
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = FlatRed
                    )
                }
                Surface(
                    modifier = Modifier.clickable { editing = null; adding = true },
                    shape = RoundedCornerShape(12.dp),
                    color = FlatRed,
                    shadowElevation = 0.dp
                ) {
                    Text(
                        "＋",
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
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
                        focusedContainerColor = FlatSheet,
                        unfocusedContainerColor = FlatSheet,
                        focusedBorderColor = FlatRed,
                        unfocusedBorderColor = FlatBorder,
                        focusedTextColor = FlatInk,
                        unfocusedTextColor = FlatInk
                    ),
                    placeholder = { Text("Tìm sự kiện...", color = FlatSub) }
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf(-1) + TYPE_ORDER).forEach { t ->
                    FlatChip(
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
                }) { Text("Cho phép nhắc đúng giờ", color = FlatOnDark) }
            }

            Spacer(Modifier.height(8.dp))

            if (shown == null) {
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                    CircularProgressIndicator(color = FlatOnDark)
                }
            } else if (shown.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                    Text("Không có sự kiện nào.", color = FlatOnDarkSub)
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
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = item.own) { editing = item.event; adding = true },
                            shape = RoundedCornerShape(22.dp),
                            color = if (isToday) FlatSheetToday else FlatSheet,
                            border = BorderStroke(1.dp, if (isToday) FlatRed else FlatBorder),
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
                                        color = FlatInk
                                    )
                                    Text(
                                        text = if (isToday) "Hôm nay" else "$left ngày nữa",
                                        color = if (isToday) FlatRed else FlatSub,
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
                                        color = FlatInk
                                    )
                                    Text(
                                        "${l.text.replace('/', '-')} âm lịch",
                                        color = FlatGreen,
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