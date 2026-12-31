package com.licham.viet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import java.time.LocalDate

private val EventGlassRed = Color(0xFFB91C1C)
private val EventGlassInk = Color(0xFF111827)
private val EventGlassSub = Color(0xFF6B7280)

private val EventGlassFillIdle = Brush.linearGradient(
    listOf(Color(0x18FFFFFF), Color(0x05FFFFFF))
)
private val EventGlassFillActive = Brush.linearGradient(
    listOf(Color(0x30FFFFFF), Color(0x0DFFFFFF))
)
private val EventGlassRimIdle = Brush.verticalGradient(
    listOf(Color(0xB3FFFFFF), Color(0x26000000))
)
private val EventGlassRimActive = Brush.verticalGradient(
    listOf(Color(0xE6FFFFFF), EventGlassRed.copy(alpha = 0.65f), Color(0x33FFFFFF))
)

private fun resolveDisplayDate(ev: Event, today: LocalDate): LocalDate {
    fun solarForYear(year: Int): LocalDate? =
        if (ev.lunar) {
            LunarCalendar.toSolar(ev.day, ev.month, year, false)
                ?: LunarCalendar.toSolar(29, ev.month, year, false)
        } else {
            runCatching {
                val base = LocalDate.of(year, ev.month.coerceIn(1, 12), 1)
                base.withDayOfMonth(ev.day.coerceIn(1, base.lengthOfMonth()))
            }.getOrNull()
        }

    val baseDate = solarForYear(ev.year) ?: today
    if (!ev.repeat) return baseDate

    return when (ev.every) {
        1 -> today
        2 -> {
            val diff = today.toEpochDay() - baseDate.toEpochDay()
            if (diff <= 0) baseDate
            else {
                val rem = diff % 7
                if (rem == 0L) today else today.plusDays(7 - rem)
            }
        }
        3 -> {
            var candidate = LocalDate.of(today.year, today.month, 1)
                .let { it.withDayOfMonth(ev.day.coerceIn(1, it.lengthOfMonth())) }
            if (candidate.isBefore(today)) {
                val nextMonth = today.plusMonths(1)
                candidate = LocalDate.of(nextMonth.year, nextMonth.month, 1)
                    .let { it.withDayOfMonth(ev.day.coerceIn(1, it.lengthOfMonth())) }
            }
            candidate
        }
        else -> {
            val thisYear = solarForYear(today.year) ?: baseDate
            if (thisYear.isBefore(today)) solarForYear(today.year + 1) ?: thisYear else thisYear
        }
    }
}

@Composable
private fun GlassFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) EventGlassFillActive else EventGlassFillIdle)
            .border(
                width = if (selected) 1.3.dp else 1.dp,
                brush = if (selected) EventGlassRimActive else EventGlassRimIdle,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) EventGlassRed else Color(0xFF374151),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EventsScreen() {
    val context = LocalContext.current
    val store = remember { Store(context) }
    val scope = rememberCoroutineScope()

    var version by remember { mutableIntStateOf(0) }
    var filter by remember { mutableIntStateOf(0) } // 0: Tất cả, 1: Sắp tới, 2: Đã qua
    var showQuickAdd by remember { mutableStateOf(false) }

    val today = remember { LunarCalendar.today() }
    val events = remember(version) { runCatching { store.events }.getOrDefault(emptyList()) }
    val filteredEvents = remember(events, filter, today) {
        events
            .mapIndexed { index, ev -> Triple(index, ev, resolveDisplayDate(ev, today)) }
            .filter { (_, ev, date) ->
                when (filter) {
                    1 -> !date.isBefore(today) || ev.repeat
                    2 -> date.isBefore(today) && !ev.repeat
                    else -> true
                }
            }
            .sortedBy { it.third }
    }

    BronzeDrumBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sự kiện",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = EventGlassInk
                    )
                    Text(
                        text = "${filteredEvents.size} mục · Kính lỏng trong suốt",
                        fontSize = 13.sp,
                        color = EventGlassSub
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(EventGlassFillActive)
                        .border(1.2.dp, EventGlassRimActive, RoundedCornerShape(14.dp))
                        .clickable { showQuickAdd = true }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = "+ Thêm",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = EventGlassRed
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Tất cả", "Sắp tới", "Đã qua").forEachIndexed { idx, label ->
                    GlassFilterChip(
                        label = label,
                        selected = filter == idx,
                        onClick = { filter = idx }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (filteredEvents.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Chưa có sự kiện nào",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EventGlassInk
                        )
                        Text(
                            text = "Bấm “+ Thêm” để tạo nhắc lịch âm dương nhanh.",
                            fontSize = 13.sp,
                            color = EventGlassSub
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    itemsIndexed(
                        items = filteredEvents,
                        key = { _, (idx, ev, date) ->
                            if (ev.id != 0L) "${ev.id}_${date.toEpochDay()}" else "${idx}_${ev.name}_${date.toEpochDay()}"
                        }
                    ) { _, (origIndex, ev, date) ->
                        val isToday = date == today || ev.on(today)
                        val cardShape = RoundedCornerShape(20.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(cardShape)
                                .background(if (isToday) EventGlassFillActive else EventGlassFillIdle)
                                .border(
                                    width = if (isToday) 1.3.dp else 1.dp,
                                    brush = if (isToday) EventGlassRimActive else EventGlassRimIdle,
                                    shape = cardShape
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(52.dp)
                                ) {
                                    Text(
                                        text = "${date.dayOfMonth}/${date.monthValue}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isToday) EventGlassRed else EventGlassInk
                                    )
                                    Text(
                                        text = if (isToday) "Hôm nay" else "${date.year}",
                                        fontSize = 11.sp,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isToday) EventGlassRed else EventGlassSub
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ev.name,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EventGlassInk,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val lunar = remember(date) { LunarCalendar.toLunar(date) }
                                    Text(
                                        text = if (ev.lunar) "${ev.day}/${ev.month} Âm lịch" else "${lunar.day}/${lunar.month} Âm lịch",
                                        fontSize = 12.sp,
                                        color = EventGlassSub
                                    )
                                }
                                Text(
                                    text = "Xoá",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EventGlassSub,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val current = store.events.toMutableList()
                                            if (origIndex in current.indices) {
                                                current.removeAt(origIndex)
                                                store.events = current
                                            } else {
                                                store.events = current.filterNot {
                                                    if (ev.id != 0L) it.id == ev.id else it == ev
                                                }
                                            }
                                            version++
                                            scope.launch(Dispatchers.Default) {
                                                Reminders.sync(context.applicationContext)
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuickAdd) {
        QuickAdd(
            onClose = { showQuickAdd = false },
            onSave = { event ->
                val newEvent = if (event.id == 0L) event.copy(id = System.currentTimeMillis()) else event
                store.events = store.events + newEvent
                showQuickAdd = false
                version++
                scope.launch(Dispatchers.Default) { Reminders.sync(context.applicationContext) }
            }
        )
    }
}
