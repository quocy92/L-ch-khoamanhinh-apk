package com.licham.viet

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

data class WidgetCatalogItem(
    val title: String,
    val sizeLabel: String,
    val description: String,
    val badgeColor: Color,
    val receiverClass: Class<*>,
    val previewResId: Int? = null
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
        description = "Thanh viên thuốc phẳng chứa đồng hồ lớn, thứ ngày dương, âm lịch và Hoàng/Hắc đạo.",
        badgeColor = Color(0xFF991B1B),
        receiverClass = ReceiverClockPill::class.java
    ),
    WidgetCatalogItem(
        title = "Thời tiết 2×2 → 4×2",
        sizeLabel = "2×2–4×2",
        description = "Thiết kế phẳng đồng bộ: kéo ngang thành 4×2 để xem dự báo theo giờ chi tiết.",
        badgeColor = Color(0xFF1E3A8A),
        receiverClass = ReceiverWeather::class.java
    ),
    WidgetCatalogItem(
        title = "QR Ngân hàng 2×2 → 4×2",
        sizeLabel = "2×2–4×2",
        description = "Hiển thị mã QR chuyển khoản nhanh; kéo ngang thành 4×2 để hiện thông tin STK.",
        badgeColor = Color(0xFFB91C1C),
        receiverClass = ReceiverBankQr::class.java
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
    var showQrEditor by remember { mutableStateOf(false) }

    val initialQr = remember { ReceiverBankQr.loadConfig(context) }
    var bankCode by remember { mutableStateOf(initialQr.bankCode) }
    var accountNumber by remember { mutableStateOf(initialQr.accountNumber) }
    var accountHolder by remember { mutableStateOf(initialQr.accountHolder) }
    var amount by remember { mutableStateOf(initialQr.amount) }
    var note by remember { mutableStateOf(initialQr.note) }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        Toast.makeText(
            context,
            if (granted) "Đã cấp quyền vị trí cho widget Thời tiết." else "Chưa cấp quyền vị trí, sẽ dùng vị trí mặc định.",
            Toast.LENGTH_SHORT
        ).show()
    }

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
            text = "Xem trước mẫu phẳng, cấp quyền vị trí cho Thời tiết và cấu hình QR ngân hàng.",
            fontSize = 13.sp,
            color = Color(0xFF6B7280)
        )
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        )
                    )
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (hasLocationPermission) "Vị trí: Đã bật" else "Cấp quyền vị trí",
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
            OutlinedButton(
                onClick = { showQrEditor = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Cấu hình QR NH",
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }

        Spacer(Modifier.height(12.dp))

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

                        // Khung xem trước phẳng ngay trong app
                        WidgetFlatPreviewBox(item = item)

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

    if (showQrEditor) {
        AlertDialog(
            onDismissRequest = { showQrEditor = false },
            title = { Text("Cấu hình Widget QR Ngân hàng", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bankCode,
                        onValueChange = { bankCode = it },
                        label = { Text("Mã ngân hàng (VD: VCB, MB, VPB)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = accountNumber,
                        onValueChange = { accountNumber = it },
                        label = { Text("Số tài khoản") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = accountHolder,
                        onValueChange = { accountHolder = it },
                        label = { Text("Tên chủ tài khoản") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Số tiền mặc định (tuỳ chọn)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Nội dung CK (tuỳ chọn)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    ReceiverBankQr.saveConfig(
                        context,
                        BankQrConfig(bankCode, accountNumber, accountHolder, amount, note)
                    )
                    showQrEditor = false
                    Toast.makeText(context, "Đã lưu & cập nhật Widget QR.", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Lưu")
                }
            },
            dismissButton = {
                TextButton(onClick = { showQrEditor = false }) {
                    Text("Huỷ")
                }
            }
        )
    }
}

@Composable
private fun WidgetFlatPreviewBox(item: WidgetCatalogItem) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF9FAFB),
        border = BorderStroke(1.dp, Color(0xFFE5E7EB))
    ) {
        when (item.receiverClass) {
            ReceiverWeather::class.java -> {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Hà Tĩnh", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                            Text("24°", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E3A8A))
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Ít mây", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF374151))
                            Text("C:26° T:19°", fontSize = 11.sp, color = Color(0xFF6B7280))
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf("12h ⛅ 25°", "13h ☀ 26°", "14h ☀ 26°", "15h ⛅ 25°", "16h ☁ 24°", "17h ☁ 23°").forEach { slot ->
                            Text(slot, fontSize = 10.sp, color = Color(0xFF374151))
                        }
                    }
                }
            }
            ReceiverBankQr::class.java -> {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("QR", fontWeight = FontWeight.Bold, color = Color(0xFFB91C1C))
                    }
                    Column {
                        Text("QR Ngân hàng (2×2 → 4×2)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                        Text("Hỗ trợ nhập STK, tên, số tiền & nội dung", fontSize = 11.sp, color = Color(0xFF6B7280))
                    }
                }
            }
            else -> {
                if (item.previewResId != null) {
                    Image(
                        painter = painterResource(id = item.previewResId),
                        contentDescription = item.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF111827))
                        Text("Xem trước phẳng • ${item.sizeLabel}", fontSize = 11.sp, color = Color(0xFF6B7280))
                    }
                }
            }
        }
    }
}
