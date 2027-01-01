package com.licham.viet

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private val SOLID = listOf(0xFF1F2937, 0xFF14532D, 0xFF451A03, 0xFF1E3A8A, 0xFF7F1D1D, 0xFFF4F3EF, 0xFFFFFFFF)
val CardBorder = Color(0xFFE2E8F0)
val AppBgColor = Color(0xFF061529)

private val FlatRed = Color(0xFFDC2626)
private val FlatSheet = Color(0xFFF8FAFC)
private val FlatInk = Color(0xFF0F172A)
private val FlatSub = Color(0xFF64748B)
private val FlatOnDark = Color(0xFFF0F9FF)
private val FlatOnDarkSub = Color(0xFFCBD5E1)

@Composable
fun Choices(names: List<String>, selected: Int, onPick: (Int) -> Unit) =
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEachIndexed { i, name ->
            val active = i == selected
            Surface(
                modifier = Modifier.clickable { onPick(i) },
                shape = RoundedCornerShape(14.dp),
                color = if (active) FlatRed else FlatSheet,
                border = BorderStroke(1.dp, if (active) FlatRed else CardBorder),
                shadowElevation = 0.dp
            ) {
                Text(
                    text = name,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    fontSize = 14.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) Color.White else FlatInk
                )
            }
        }
    }

@Composable
private fun Dot(color: Color, selected: Boolean, onClick: () -> Unit) = Box(
    Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(color)
        .border(
            width = if (selected) 2.5.dp else 1.dp,
            color = if (selected) FlatRed else CardBorder,
            shape = CircleShape
        )
        .clickable(onClick = onClick)
)

@Composable
private fun ThemeRow(selected: Int, onPick: (Int) -> Unit) {
    Text(
        "Màu nhấn: ${PALETTES[selected.coerceIn(PALETTES.indices)].name}",
        fontWeight = FontWeight.Medium,
        color = FlatOnDark
    )
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PALETTES.forEachIndexed { i, p -> Dot(Color(p.head), i == selected) { onPick(i) } }
    }
}

/** Lớp họa tiết trống đồng trong suốt để lộ BlueBronzeBackdrop từ MainActivity. */
@Composable
fun BronzeDrumBackground(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.bg_trong_dong),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .alpha(0.08f)
        )
        content()
    }
}

@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) = BronzeDrumBackground {
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
fun TodayScreen() {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var today by remember { mutableStateOf(LunarCalendar.today()) }
    var date by remember { mutableStateOf(today) }
    var version by remember { mutableIntStateOf(0) }
    var detail by remember { mutableStateOf(false) }
    var quick by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val sheet = remember(date, version) {
        Painter.sheet(context, date, 900, includeButtonArea = true).asImageBitmap()
    }
    val currentDate by rememberUpdatedState(date)

    LifecycleResumeEffect(Unit) {
        val now = LunarCalendar.today()
        if (date == today)