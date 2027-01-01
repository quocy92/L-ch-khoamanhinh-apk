package com.licham.viet

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class WidgetCatalogItem(
    val title: String,
    val sizeLabel: String,
    val description: String,
    val badgeColor: Color,
    val receiverClass: Class<*>,
    val previewKind: String
)

private val WIDGET_CATALOG = listOf(
    WidgetCatalogItem("Lịch ngày", "2×2", "Số ngày dương lớn căn giữa, thứ, chấm Hoàng/Hắc đạo và ngày âm lịch.", Color(0xFF0284C7), ReceiverDay::class.java, "day"),
    WidgetCatalogItem("Lịch ngày 4x2", "4×2", "Thẻ dọc ngày hôm nay bên trái kết hợp lưới lịch tháng gọn gàng bên phải.", Color(0xFF15803D), ReceiverThay::class.java, "thay"),
    WidgetCatalogItem("Lịch Tháng 4x5", "4×5", "Lịch tháng đầy đủ âm dương, đánh dấu hôm nay và hiển thị giờ tốt trong ngày.", Color(0xFF0369A1), ReceiverMonth::class.java, "month"),
    WidgetCatalogItem("Sự kiện sắp tới", "4×2", "Hiển thị tối đa 3 sự kiện âm/dương lịch gần nhất và số ngày còn lại.", Color(0xFFB45309), ReceiverTet::class.java, "events"),
    WidgetCatalogItem("Viên thuốc 4x1", "4×1", "Thanh viên thuốc phẳng, đồng hồ thu gọn 26sp chống cắt chữ kèm icon thời tiết.", Color(0xFF0369A1), ReceiverClockPill::class.java, "pill"),
    WidgetCatalogItem("Thời tiết 2×2 → 4×2", "2×2–4×2", "Nổi bật ngày hiện tại; kéo ngang 4×2 hiện dự báo theo Thứ trong tuần.", Color(0xFF0284C7), ReceiverWeather::class.java, "weather"),
    WidgetCatalogItem("QR Ngân hàng 2×2 → 4×2", "2×2–4×2", "Đọc mã VietQR trong ảnh, dựng lại mã vừa khung và điền thông tin.", Color(0xFFB45309), ReceiverBankQr::class.java, "qr")
)

private val FlatRed = Color(0xFFDC2626)
private val FlatSheet = Color(0xFFFFFFFF)
private val FlatPreviewBg = Color(0xFFF8FAFC)
private val FlatBorder = Color(0xFFE2E8F0)
private val FlatInk = Color(0xFF0F172A)
private val FlatSub = Color(0xFF64748B)
private val FlatOnDark = Color(0xFFF0F9FF)
private val FlatOnDarkSub = Color(0xFFCBD5E1)

@Composable
private fun FlatModeChoices(names: List<String>, selected: Int, onPick: (Int) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        names.forEachIndexed { index, label ->
            val active = index == selected
            Surface(
                modifier = Modifier.clickable { onPick(index) },
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(
                    width = if (active) 1.5.dp else 1.dp,
                    color = if (active) FlatRed else FlatBorder
                ),
                shadowElevation = 0.dp
            ) {
                Text(
                    text = label,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    fontSize = 14.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) FlatRed else FlatInk
                )
            }
        }
    }
}

private fun requestPinWidget(context: Context, receiverClass: Class<*>, title: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, receiverClass)
        if (manager.isRequestPinAppWidgetSupported) {
            val requested = manager.requestPinAppWidget(provider, null, null)
            if (!requested) {
                Toast.makeText(context, "Không thể ghim tự động. Hãy nhấn giữ màn hình chính → Widget → Lịch Việt.", Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(context, "Trình khởi chạy không hỗ trợ thêm nhanh. Nhấn giữ màn hình chính → Widget để thêm \"$title\".", Toast.LENGTH_LONG).show()
        }
    } else {
        Toast.makeText(context, "Nhấn giữ màn hình chính → Widget để thêm \"$title\".", Toast.LENGTH_LONG).show()
    }
}

private fun hasWeatherLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

@Composable
fun WidgetsScreen() {
    val context = LocalContext.current
    var showQrEditor by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    var widgetStyle by remember { mutableIntStateOf(runCatching { Store(context).widgetStyle }.getOrDefault(0)) }

    val initialQr = remember { ReceiverBankQr.loadConfig(context) }
    var bankCode by remember { mutableStateOf(initialQr.bankCode) }
    var accountNumber by remember { mutableStateOf(initialQr.accountNumber) }
    var accountHolder by remember { mutableStateOf(initialQr.accountHolder) }
    var rawQr by remember { mutableStateOf(initialQr.rawQrValue) }
    var qrPreviewBmp by remember { mutableStateOf<Bitmap?>(ReceiverBankQr.loadFramedQrBitmap(context)) }

    var showWeatherLocationPicker by remember { mutableStateOf(false) }
    var weatherQuery by remember { mutableStateOf("") }
    var weatherResults by remember { mutableStateOf<List<LocationOption>>(emptyList()) }
    var isSearchingWeatherLocation by remember { mutableStateOf(false) }
    var isManualWeatherLocation by remember { mutableStateOf(ReceiverWeather.isManualLocation(context)) }
    var currentWeatherCity by remember { mutableStateOf(ReceiverWeather.getSavedCity(context)) }

    fun setWidgetMode(mode: Int) {
        widgetStyle = mode
        runCatching { Store(context).widgetStyle = mode }
        scope.launch(Dispatchers.IO) { refreshAllWidgets(context.applicationContext) }
    }

    fun activateAutoWeatherLocation() {
        ReceiverWeather.setAutoLocation(context)
        isManualWeatherLocation = false
        currentWeatherCity = "Đang định vị..."
        scope.launch {
            delay(1500)
            currentWeatherCity = ReceiverWeather.getSavedCity(context)
        }
        Toast.makeText(context, "Đã bật tự động theo GPS.", Toast.LENGTH_SHORT).show()
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) activateAutoWeatherLocation()
        else Toast.makeText(context, "Chưa cấp quyền vị trí. Vẫn giữ vị trí hiện tại.", Toast.LENGTH_SHORT).show()
    }

    fun requestGpsWeatherLocation() {
        if (hasWeatherLocationPermission(context)) activateAutoWeatherLocation()
        else locationPermissionLauncher.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    LaunchedEffect(weatherQuery, showWeatherLocationPicker) {
        if (!showWeatherLocationPicker) {
            weatherResults = emptyList()
            isSearchingWeatherLocation = false
            return@LaunchedEffect
        }
        val q = weatherQuery.trim()
        if (q.length < 2) {
            weatherResults = emptyList()
            isSearchingWeatherLocation = false
            return@LaunchedEffect
        }
        delay(400)
        isSearchingWeatherLocation = true
        ReceiverWeather.searchLocationOpenMeteo(q) { list ->
            weatherResults = list
            isSearchingWeatherLocation = false
        }
    }

    val pickQrImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val found = withContext(Dispatchers.Default) {
                    val bmp = ReceiverBankQr.decodeBitmapFromUri(context, uri) ?: return@withContext null
                    val payload = QrReader.decode(bmp)
                    if (payload == null) ReceiverBankQr.saveFramedQrBitmap(context, bmp)
                    else ReceiverBankQr.saveQrBitmap(context, QrReader.encode(payload))
                    bmp to payload
                }
                if (found == null) {
                    Toast.makeText(context, "Không mở được ảnh này.", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val (bmp, payload) = found
                val info = payload?.let { VietQr.parse(it) }
                bankCode = info?.bank ?: ""
                accountNumber = info?.account ?: ""
                accountHolder = info?.holder ?: ""
                rawQr = payload ?: ""
                fun finish() {
                    ReceiverBankQr.saveConfig(context, BankQrConfig(bankCode, accountNumber, accountHolder, rawQr))
                    qrPreviewBmp = ReceiverBankQr.loadFramedQrBitmap(context)
                    val message = when {
                        payload == null -> "Không đọc được mã QR. Hãy chọn ảnh rõ hơn hoặc cắt sát mã."
                        info == null -> "Đã cập nhật QR từ ảnh. Kiểm tra lại thông tin nếu cần."
                        else -> "Đã nhận diện QR và cập nhật widget."
                    }
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }
                if (accountHolder.isNotBlank()) finish()
                else QrReader.readHolder(bmp) { name -> accountHolder = name; finish() }
            }
        }
    }

    BronzeDrumBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(14.dp))
            Text("Widget màn hình chính", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = FlatOnDark)
            Spacer(Modifier.height(4.dp))
            Text("Thiết kế phẳng đồng bộ cho các widget trên màn hình chính.", fontSize = 13.sp, color = FlatOnDarkSub)
            Spacer(Modifier.height(10.dp))
            FlatModeChoices(listOf("Phẳng", "Kính lỏng"), widgetStyle) { picked -> setWidgetMode(picked) }
            Spacer(Modifier.height(12.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                items(WIDGET_CATALOG) { item ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = FlatSheet,
                        border = BorderStroke(1.dp, FlatBorder),
                        shadowElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(item.title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = FlatInk, modifier = Modifier.weight(1f))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, item.badgeColor.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        item.sizeLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = item.badgeColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            WidgetLivePreview(
                                item = item,
                                weatherCity = currentWeatherCity,
                                qrBitmap = qrPreviewBmp,
                                qrConfig = BankQrConfig(bankCode, accountNumber, accountHolder, rawQr)
                            )

                            Text(item.description, fontSize = 13.sp, color = FlatSub, lineHeight = 18.sp)

                            if (item.previewKind == "weather") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Vị trí: $currentWeatherCity (${if (isManualWeatherLocation) "Thủ công" else "GPS"})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = FlatInk,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { requestGpsWeatherLocation() }) {
                                        Text("GPS", fontSize = 12.sp, color = FlatRed, fontWeight = FontWeight.Bold)
                                    }
                                }

                                OutlinedButton(
                                    onClick = { showWeatherLocationPicker = !showWeatherLocationPicker },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, FlatBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                                ) {
                                    Text(
                                        if (showWeatherLocationPicker) "Ẩn ô tìm vị trí" else "Chọn vị trí thời tiết",
                                        fontSize = 13.sp,
                                        color = FlatInk
                                    )
                                }

                                if (showWeatherLocationPicker) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = weatherQuery,
                                            onValueChange = { weatherQuery = it },
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = true,
                                            label = { Text("Nhập tỉnh / thành phố", color = FlatSub) },
                                            placeholder = { Text("VD: Hà Nội, Đà Nẵng, Hà Tĩnh...", color = FlatSub) },
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = Color.White,
                                                unfocusedContainerColor = Color.White,
                                                focusedTextColor = FlatInk,
                                                unfocusedTextColor = FlatInk,
                                                focusedBorderColor = FlatRed,
                                                unfocusedBorderColor = FlatBorder
                                            )
                                        )

                                        if (isSearchingWeatherLocation) {
                                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = FlatRed)
                                        }

                                        weatherResults.forEach { option ->
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        ReceiverWeather.setManualLocation(context, option.name, option.lat, option.lon)
                                                        isManualWeatherLocation = true
                                                        currentWeatherCity = option.name
                                                        weatherQuery = ""
                                                        weatherResults = emptyList()
                                                        showWeatherLocationPicker = false
                                                        Toast.makeText(context, "Đã chọn vị trí: ${option.name}", Toast.LENGTH_SHORT).show()
                                                    },
                                                shape = RoundedCornerShape(12.dp),
                                                color = FlatPreviewBg,
                                                border = BorderStroke(1.dp, FlatBorder)
                                            ) {
                                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                                    Text(option.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = FlatInk)
                                                    if (option.admin.isNotBlank()) Text(option.admin, fontSize = 12.sp, color = FlatSub)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (item.previewKind == "qr") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { pickQrImageLauncher.launch("image/*") },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, FlatBorder),
                                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                                    ) {
                                        Text("Chọn ảnh QR", fontSize = 13.sp, color = FlatInk)
                                    }
                                    OutlinedButton(
                                        onClick = { showQrEditor = true },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, FlatBorder),
                                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                                    ) {
                                        Text("Sửa thông tin", fontSize = 13.sp, color = FlatInk)
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { requestPinWidget(context, item.receiverClass, item.title) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.5.dp, FlatRed),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White,
                                    contentColor = FlatRed
                                ),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Text("Thêm vào màn hình", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = FlatRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQrEditor) {
        AlertDialog(
            onDismissRequest = { showQrEditor = false },
            containerColor = FlatSheet,
            title = { Text("Cấu hình Widget QR Ngân hàng", fontWeight = FontWeight.Bold, color = FlatInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { pickQrImageLauncher.launch("image/*") },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.5.dp, FlatRed),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = FlatRed)
                    ) { Text("Thêm ảnh mã QR từ album", fontWeight = FontWeight.Bold) }
                    OutlinedTextField(value = bankCode, onValueChange = { bankCode = it }, label = { Text("Ngân hàng (VD: VCB, TCB, MB)") }, singleLine = true)
                    OutlinedTextField(value = accountNumber, onValueChange = { accountNumber = it }, label = { Text("Số tài khoản") }, singleLine = true)
                    OutlinedTextField(value = accountHolder, onValueChange = { accountHolder = it }, label = { Text("Tên chủ tài khoản") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    ReceiverBankQr.saveConfig(context, BankQrConfig(bankCode, accountNumber, accountHolder, rawQr))
                    showQrEditor = false
                    Toast.makeText(context, "Đã lưu cấu hình QR.", Toast.LENGTH_SHORT).show()
                }) { Text("Lưu", color = FlatRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showQrEditor = false }) { Text("Huỷ", color = FlatSub) }
            }
        )
    }
}

@Composable
private fun WidgetLivePreview(
    item: WidgetCatalogItem,
    weatherCity: String,
    qrBitmap: Bitmap?,
    qrConfig: BankQrConfig
) {
    val context = LocalContext.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = FlatPreviewBg,
        border = BorderStroke(1.dp, FlatBorder),
        shadowElevation = 0.dp
    ) {
        val today = remember { LocalDate.now() }
        val lunar = remember(today) { LunarCalendar.toLunar(today) }

        when (item.previewKind) {
            "weather" -> {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(painterResource(id = R.drawable.ic_weather_cloud_sun), null, Modifier.size(34.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(weatherCity, fontSize = 11.sp, color = FlatSub, fontWeight = FontWeight.Bold)
                            Text("25°", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = FlatInk)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Phẳng", fontSize = 11.sp, color = FlatRed, fontWeight = FontWeight.Bold)
                            Text("2×2 → 4×2", fontSize = 11.sp, color = FlatSub)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf(
                            Triple("T5", R.drawable.ic_weather_cloud_sun, "25°"),
                            Triple("T6", R.drawable.ic_weather_sun, "26°"),
                            Triple("T7", R.drawable.ic_weather_cloud, "24°"),
                            Triple("CN", R.drawable.ic_weather_rain, "22°"),
                            Triple("T2", R.drawable.ic_weather_cloud_sun, "23°"),
                            Triple("T3", R.drawable.ic_weather_sun, "25°")
                        ).forEachIndexed { idx, (day, iconRes, temp) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(day, fontSize = 11.sp, fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal, color = if (idx == 0) FlatRed else FlatSub)
                                Image(painterResource(id = iconRes), null, Modifier.size(18.dp))
                                Text(temp, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = FlatInk)
                            }
                        }
                    }
                }
            }
            "qr" -> {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (qrBitmap != null) {
                        Image(qrBitmap.asImageBitmap(), "QR", Modifier.size(76.dp).clip(RoundedCornerShape(12.dp)))
                    } else {
                        Box(Modifier.size(76.dp).clip(RoundedCornerShape(12.dp)).background(Color.White), Alignment.Center) {
                            Text("QR", fontWeight = FontWeight.Bold, color = FlatRed)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(qrConfig.bankCode.ifBlank { "QR Ngân hàng" }, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = FlatRed)
                        Text(qrConfig.accountNumber.ifBlank { "Chưa nhập STK" }, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = FlatInk)
                        Text(qrConfig.accountHolder.ifBlank { "Chưa có tên chủ TK" }, fontSize = 11.sp, color = FlatSub)
                    }
                }
            }
            "day" -> {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Tháng ${today.monthValue}/${today.year}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = FlatSub)
                    Text("${today.dayOfMonth}", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = FlatInk)
                    Text("${lunar.day}/${lunar.month} ÂL", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = FlatRed)
                }
            }
            "thay" -> {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        modifier = Modifier.width(76.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("${today.dayOfMonth}", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = FlatInk)
                        Text("${lunar.day}/${lunar.month} ÂL", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = FlatRed)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Lịch tháng ${today.monthValue}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = FlatInk)
                        Text("Giờ tốt: ${LunarCalendar.goodHours(today).take(36)}", fontSize = 11.sp, color = FlatSub, maxLines = 2)
                    }
                }
            }
            "month" -> {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tháng ${today.monthValue}, ${today.year}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = FlatInk)
                        Text(if (LunarCalendar.isGoodDay(today)) "Hoàng đạo" else "Hắc đạo", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15803D))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEach {
                            Text(it, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = FlatSub)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        (1..7).forEach { dayNum ->
                            val isToday = dayNum == today.dayOfMonth
                            Text(
                                "$dayNum",
                                fontSize = 11.sp,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                color = if (isToday) FlatRed else FlatInk
                            )
                        }
                    }
                }
            }
            "events" -> {
                val upcoming = remember(context, today) {
                    val store = Store(context)
                    store.events.mapNotNull { e ->
                        (0L..400L).asSequence().map { today.plusDays(it) }.firstOrNull { e.on(it) }?.let { e to it }
                    }.sortedBy { it.second }.take(3)
                }
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (upcoming.isEmpty()) {
                        Text("Chưa có sự kiện sắp tới — xem ở tab Sự kiện.", fontSize = 12.sp, color = FlatSub)
                    } else {
                        upcoming.forEach { (ev, date) ->
                            val left = date.toEpochDay() - today.toEpochDay()
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ev.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = FlatInk, modifier = Modifier.weight(1f))
                                Text(if (left == 0L) "Hôm nay" else "Còn ${left}d", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = FlatRed)
                            }
                        }
                    }
                }
            }
            else -> {
                Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("13:14", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = FlatInk)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${today.dayOfMonth}/${today.monthValue}/${today.year}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = FlatInk)
                        Text("${lunar.day}/${lunar.month} ÂL", fontSize = 11.sp, color = FlatRed, fontWeight = FontWeight.SemiBold)
                    }
                    Image(painterResource(id = R.drawable.ic_weather_cloud_sun), null, Modifier.size(22.dp))
                }
            }
        }
    }
}
