package com.licham.viet

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.statusBarsPadding().padding(horizontal = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("SỰ KIỆN", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                TextButton({ adding = true }) { Text("＋", fontSize = 26.sp) }
                TextButton({ query = if (query == null) "" else null }) {
                    Text(if (query == null) "Tìm" else "Huỷ")
                }
            }
            query?.let { q ->
                OutlinedTextField(q, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("Tìm sự kiện") })
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf(-1) + TYPE_ORDER).forEach { t ->
                    FilterChip(category == t, { category = t },
                        { Text(if (t < 0) "Tất cả" else EVENT_TYPES[t]) })
                }
            }
            if (Build.VERSION.SDK_INT >= 31 && !Scheduler.canExact(context)) {
                TextButton({
                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:${context.packageName}")))
                }) { Text("Cho phép nhắc đúng giờ") }
            }
            val name = if (category < 0) "" else " \"${EVENT_TYPES[category]}\""
            if (shown == null) Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { CircularProgressIndicator() }
            else if (shown.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Text("Không có sự kiện nào.")
            }
            else LazyColumn(Modifier.weight(1f)) {
                items(shown) { item ->
                    val l = LunarCalendar.toLunar(item.date)
                    val left = item.date.toEpochDay() - today.toEpochDay()
                    Row(Modifier.fillMaxWidth().clickable(enabled = item.own) { editing = item.event; adding = true }
                        .padding(vertical = 10.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(item.event.name, fontWeight = FontWeight.Bold)
                            Text(if (left == 0L) "Hôm nay" else "$left ngày nữa",
                                color = MaterialTheme.colorScheme.primary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("%02d-%02d-%d".format(item.date.dayOfMonth, item.date.monthValue, item.date.year))
                            Text("${l.text.replace('/', '-')} âm lịch", color = Color(0xFFE65100), fontSize = 13.sp)
                        }
                    }
                    HorizontalDivider()
                }
            }
            Button({ adding = true }, Modifier.fillMaxWidth()) { Text("+ Thêm sự kiện$name") }
        }
    }

    if (adding) {
        val old = editing
        EventForm(old, today, if (category < 0) 0 else category, { adding = false; editing = null },
            { save(events - listOfNotNull(old).toSet()) }) { e ->
            save(if (old == null) events + e else events.map { if (it == old) e else it })
        }
    }
}
