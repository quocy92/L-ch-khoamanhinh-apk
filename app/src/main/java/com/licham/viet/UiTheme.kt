package com.licham.viet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object FlatPalette {
    val Background = Color(0xFFF8FAFC)   // Nền chính xám xanh cực nhẹ
    val Surface = Color(0xFFFFFFFF)      // Thẻ nội dung trắng phẳng
    val SurfaceMuted = Color(0xFFF1F5F9) // Khối phụ / chip chưa chọn
    val Border = Color(0xFFE2E8F0)       // Viền mảnh 1dp sắc nét
    val Primary = Color(0xFF004AAD)      // Xanh chủ đạo
    val Accent = Color(0xFFB91C1C)       // Đỏ nhấn ngày lễ / tab đang chọn
    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF475569)
}

@Composable
fun FlatCard(
    modifier: Modifier = Modifier,
    color: Color = FlatPalette.Surface,
    borderColor: Color = FlatPalette.Border,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = color,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, borderColor),
        content = content
    )
}
