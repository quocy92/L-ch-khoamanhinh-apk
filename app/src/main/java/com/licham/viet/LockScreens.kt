package com.licham.viet

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

private val FlatScreenBg = Color(0xFF004AAD)
private val FlatSheetBg = Color(0xFFF8FAFC)
private val FlatSheetBorder = Color(0xFFE2E8F0)
private val FlatInk = Color(0xFF0F172A)
private val FlatSub = Color(0xFF475569)
private val FlatGold = Color(0xFFFBBF24)
private val FlatRed = Color(0xFFDC2626)

@Composable
fun TodayScreen(
    store: Store,
    date: LocalDate,
    tick: Int,
    onChangeDate: (LocalDate) -> Unit,
    onOpenDetail: () -> Unit,
    onQuickAddEvent: () -> Unit,
    onChanged: () -> Unit
) {
    var version by remember(tick) { mutableIntStateOf(tick) }
    var detail by remember { mutableStateOf(false) }
    var quick by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(FlatScreenBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            key(version, store.theme, store.template, date) {
                DayCard(
                    store = store,
                    date = date,
                    onOpenDetail = onOpenDetail
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = FlatSheetBg,
                border = BorderStroke(1.dp, FlatSheetBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        quick = true
                        onQuickAddEvent()
                    }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Tạo nhanh sự kiện",
                        color = FlatInk,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "“Chủ nhật tuần này đi thăm ông bà...”",
                        color = FlatSub,
                        fontSize = 13.sp
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Mẫu tờ lịch",
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    fontSize = 15.sp
                )
                Choices(
                    items = TEMPLATES,
                    selected = store.template.also { version }
                ) { idx ->
                    store.template = idx
                    version++
                    onChanged()
                }
                ThemeRow(
                    selected = store.theme.also { version }
                ) { idx ->
                    store.theme = idx
                    version++
                    onChanged()
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = { onChangeDate(date.minusDays(1)) },
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) { Text("Hôm qua") }
                OutlinedButton(
                    onClick = { onChangeDate(LocalDate.now()) },
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FlatGold)
                ) { Text("Hôm nay") }
                OutlinedButton(
                    onClick = { onChangeDate(date.plusDays(1)) },
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) { Text("Ngày mai") }
            }
        }
    }

    if (detail) {
        FullScreen(
            title = "Chi tiết ngày ${date.dayOfMonth}/${date.monthValue}",
            onDismiss = { detail = false }
        ) {
            DayCard(date)
        }
    }

    if (quick) {
        QuickAdd(onDismiss = { quick = false }) { event ->
            store.events = store.events + event
            quick = false
            onChangeDate(LocalDate.of(event.year, event.month, event.day))
            version++
            onChanged()
            scope.launch(Dispatchers.Default) {
                Reminders.sync(context.applicationContext)
            }
        }
    }
}

@Composable
fun LockScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { Store(context) }
    var version by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val (w, h) = remember { LockWallpaper.screenSize(context) }
    val preview: Bitmap = remember(version, store.style, store.paper, store.theme, store.background, store.color) {
        Painter.wallpaper(context, LocalDate.now(), w = (w / 2).coerceAtLeast(360), h = (h / 2).coerceAtLeast(640))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlatScreenBg)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Hình nền màn hình khóa",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
        )

        Image(
            bitmap = preview.asImageBitmap(),
            contentDescription = "Xem trước màn hình khóa",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .weight(1f)
                .aspectRatio(9f / 16f)
                .clip(RoundedCornerShape(24.dp))
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to "Đặc", 1 to "Trong suốt", 2 to "Kính lỏng").forEach { (mode, label) ->
                val active = store.paper == mode
                OutlinedButton(
                    onClick = {
                        store.paper = mode
                        version++
                    },
                    border = BorderStroke(1.dp, if (active) FlatGold else Color.White.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (active) FlatGold else Color.Transparent,
                        contentColor = if (active) FlatScreenBg else Color.White
                    )
                ) {
                    Text(label)
                }
            }
        }

        Button(
            enabled = !busy,
            onClick = {
                busy = true
                scope.launch(Dispatchers.IO) {
                    val ok = runCatching {
                        LockWallpaper.apply(context, LocalDate.now())
                    }.isSuccess
                    message = if (ok) "Đã cập nhật hình nền khóa" else "Không thể đặt hình nền"
                    busy = false
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = FlatGold, contentColor = FlatInk),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (busy) "Đang áp dụng..." : "Đặt làm màn hình khóa", fontWeight = FontWeight.SemiBold)
        }

        message?.let {
            Text(it, color = Color.White, fontSize = 13.sp)
        }
    }
}

@Composable
private fun Choices(items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEachIndexed { idx, label ->
            val active = selected == idx
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(
                    width = if (active) 2.dp else 1.dp,
                    color = if (active) FlatRed else Color(0xFFCBD5E1)
                ),
                modifier = Modifier.clickable { onSelect(idx) }
            ) {
                Text(
                    text = label,
                    color = if (active) FlatRed else FlatInk,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp)
                )
            }
        }
    }
}

@Composable
private fun ThemeRow(selected: Int, onSelect: (Int) -> Unit) {
    val pal = PALETTES[selected.coerceIn(PALETTES.indices)]
    Text(
        text = "Màu nhấn: ${pal.name}",
        color = Color.White,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        PALETTES.forEachIndexed { idx, item ->
            val active = selected == idx
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(item.head))
                    .border(
                        width = if (active) 3.dp else 1.dp,
                        color = if (active) FlatGold else Color.White.copy(alpha = 0.7f),
                        shape = CircleShape
                    )
                    .clickable { onSelect(idx) }
            )
        }
    }
}

@Composable
private fun FullScreen(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Surface(
        color = FlatScreenBg,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Đóng", tint = Color.White)
                }
            }
            content()
        }
    }
}

@Composable
private fun QuickAdd(onDismiss: () -> Unit, onCreate: (Event) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FlatSheetBg,
        title = { Text("Tạo nhanh sự kiện", color = FlatInk, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text("Ví dụ: Đi thăm ông bà") }
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val title = name.trim().ifEmpty { "Sự kiện mới" }
                    val now = LocalDate.now()
                    onCreate(
                        Event(
                            id = System.currentTimeMillis().toString(),
                            name = title,
                            day = now.dayOfMonth,
                            month = now.monthValue,
                            year = now.year,
                            lunar = false
                        )
                    )
                }
            ) {
                Text("Lưu", color = FlatScreenBg, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy", color = FlatSub)
            }
        }
    )
}
