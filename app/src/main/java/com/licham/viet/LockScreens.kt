package com.licham.viet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LockScreen() {
    val today = remember { LunarCalendar.today() }
    val lunar = remember(today) { LunarCalendar.solarToLunar(today) }
    val canChi = remember(today) { LunarCalendar.canChiDay(today) }

    val modes = listOf("Tối giản", "Đầy đủ", "Cạnh đáy (QR)")
    var modeIndex by rememberSaveable { mutableIntStateOf(1) }
    var showCanChi by rememberSaveable { mutableStateOf(true) }
    var showGoodHours by rememberSaveable { mutableStateOf(true) }
    var showQrSlot by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlatPalette.Background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "MÀN HÌNH KHÓA",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = FlatPalette.TextPrimary
        )

        // Khung xem trước phẳng (không hiệu ứng kính mờ)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0F172A),
            border = BorderStroke(1.dp, Color(0xFF334155))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${today.dayOfMonth}/${today.monthValue}/${today.year}",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Âm lịch: ${lunar.day}/${lunar.month}${if (lunar.leap) " nhuận" else ""}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFBBF24)
                    )
                    if (modeIndex >= 1 && showCanChi) {
                        Text(
                            text = "Can Chi: $canChi",
                            fontSize = 12.sp,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }

                if (modeIndex == 2 || showQrSlot) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1E293B))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Vùng đặt mã QR / ghi chú sát mép dưới",
                            fontSize = 12.sp,
                            color = Color(0xFFFDE68A)
                        )
                    }
                } else if (modeIndex >= 1 && showGoodHours) {
                    Text(
                        text = "Giờ tốt: ${LunarCalendar.goodHoursText(today)}",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8)
                    )
                }
            }
        }

        // Chế độ hiển thị
        FlatCard {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Chế độ bố cục", fontWeight = FontWeight.Bold, color = FlatPalette.Primary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    modes.forEachIndexed { idx, label ->
                        val active = idx == modeIndex
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) FlatPalette.Primary else FlatPalette.SurfaceMuted)
                                .clickable { modeIndex = idx }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) Color.White else FlatPalette.TextSecondary
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = FlatPalette.Border)

                LockToggleRow("Hiển thị Can Chi ngày", showCanChi) { showCanChi = it }
                LockToggleRow("Hiển thị khung giờ hoàng đạo", showGoodHours) { showGoodHours = it }
                LockToggleRow("Chừa vùng QR ở cạnh đáy", showQrSlot) { showQrSlot = it }
            }
        }
    }
}

@Composable
private fun LockToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, fontSize = 14.sp, color = FlatPalette.TextPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = FlatPalette.Primary,
                uncheckedThumbColor = FlatPalette.TextSecondary,
                uncheckedTrackColor = FlatPalette.SurfaceMuted
            )
        )
    }
}
