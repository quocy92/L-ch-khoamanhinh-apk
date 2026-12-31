package com.licham.viet

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class WidgetCatalogItem(
    val title: String,
    val sizeLabel: String,
    val description: String,
    val badgeColor: Color,
    val receiverClass: Class<*>
)

private val WIDGET_CATALOG = listOf(
    WidgetCatalogItem(
        title = "Lịch ngày",
        sizeLabel = "2×2",
        description = "Số ngày dương lớn căn giữa, thứ, chấm Hoàng/Hắc đạo và ngày âm lịch.",
        badgeColor = Color(0xFFB91C1C),
        receiverClass = ReceiverDay::class.java
    ),
    WidgetCatalogItem(
        title = "Sự kiện sắp tới",
        sizeLabel = "4×2",
        description = "Hiển thị tối đa 3 sự kiện hoặc ngày lễ sắp tới kèm đếm ngược số ngày.",
        badgeColor = Color(0xFF1E2235),
        receiverClass = ReceiverTet::class.java
    ),
    WidgetCatalogItem(
        title = "Lịch 4x2",
        sizeLabel = "4×2",
        description = "Thẻ dọc ngày hôm nay bên trái kết hợp lưới lịch tháng gọn gàng bên phải.",
        badgeColor = Color(0xFF15803D),
        receiverClass = ReceiverThay::class.java
    ),
    WidgetCatalogItem(
        title = "Ngày 4x1",
        sizeLabel = "4×1",
        description = "Dải thông tin ngang gồm ô ngày dương, ngày âm, Can Chi và Hoàng/Hắc đạo.",
        badgeColor = Color(0xFFB45309),
        receiverClass = ReceiverStrip::class.java
    ),
    WidgetCatalogItem(
        title = "Lịch tháng",
        sizeLabel = "4×4",
        description = "Lịch tháng đầy đủ âm dương, đánh dấu hôm nay và hiển thị giờ tốt trong ngày.",
        badgeColor = Color(0xFF1E3A8A),
        receiverClass = ReceiverMonth::class.java
    ),
    WidgetCatalogItem(
        title = "Widget Đồng Hồ",
        sizeLabel = "2×2",
        description = "2 ô giờ phút viền mảnh nền trong suốt phía trên và thẻ ngày tháng phía dưới.",
        badgeColor = Color(0xFF374151),
        receiverClass = ReceiverClock::class.java
    ),
    WidgetCatalogItem(
        title = "Widget Đồng Hồ 2x1",
        sizeLabel = "2×1",
        description = "Thẻ trắng bo tròn gọn nhẹ với đồng hồ số lớn kèm thứ và ngày tháng.",
        badgeColor = Color(0xFF4B5563),
        receiverClass = ReceiverClockMini::class.java
    ),
    WidgetCatalogItem(
        title = "Đồng hồ Kính Mờ",
        sizeLabel = "2×2",
        description = "Phong cách kính mờ tối giản: đồng hồ dọc 2 tầng kết hợp âm dương & Hoàng/Hắc đạo.",
        badgeColor = Color(0xFF111827),
        receiverClass = ReceiverClockGlass::class.java
    ),
    WidgetCatalogItem(
        title = "Đồng hồ Viên Thuốc 4x1",
        sizeLabel = "4×1",
        description = "Thanh viên thuốc ngang chứa đồng hồ lớn, thứ ngày dương, âm lịch và Hoàng/Hắc đạo.",
        badgeColor = Color(0xFF991B1B),
        receiverClass = ReceiverClockPill::class.java
    )
)

private fun requestPinWidget(context: Context, receiverClass: Class<*>, title: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, receiverClass)
        if (manager.isRequestPinAppWidgetSupported) {
            val requested = manager.requestPinAppWidget(provider, null, null)
            if (!requested) {
                Toast.makeText(
                    context,
                    "Không thể ghim tự động. Hãy nhấn giữ màn hình chính → Widget → Lịch Việt.",
                    Toast.LENGTH_LONG
                ).show()
            }
        } else {
            Toast.makeText(
                context,
                "Trình khởi chạy không hỗ trợ thêm nhanh. Hãy nhấn giữ màn hình chính → Widget để thêm \"$title\".",
                Toast.LENGTH_LONG
            ).show()
        }
    } else {
        Toast.makeText(
            context,
            "Nhấn giữ màn hình chính → Widget để thêm \"$title\".",
            Toast.LENGTH_LONG
        ).show()
    }
}

@Composable
fun WidgetsScreen() {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBgColor)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Widget màn hình chính",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF111827)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Chọn mẫu widget bạn thích và nhấn \"Thêm vào màn hình\" để ghim nhanh.",
            fontSize = 13.sp,
            color = Color(0xFF6B7280)
        )
        Spacer(Modifier.height(14.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 20.dp)
        ) {
            items(WIDGET_CATALOG) { item ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, CardBorder),
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111827),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = item.badgeColor.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = item.sizeLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = item.badgeColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = item.description,
                            fontSize = 13.sp,
                            color = Color(0xFF4B5563),
                            lineHeight = 18.sp
                        )

                        Button(
                            onClick = { requestPinWidget(context, item.receiverClass, item.title) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFB91C1C),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Text(
                                text = "Thêm vào màn hình",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
