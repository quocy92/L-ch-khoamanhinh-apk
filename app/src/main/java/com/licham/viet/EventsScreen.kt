package com.licham.viet

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class LunarEventItem(
    val id: String,
    val title: String,
    val lunarDate: String,
    val category: String,
    val note: String = ""
)

private object EventStore {
    private const val FILE_PATH = "utilities_override/events_local.json"

    fun defaults(): List<LunarEventItem> = listOf(
        LunarEventItem("e1", "Tết Nguyên Đán", "01/01 ÂL", "Lễ Tết", "Sum họp gia đình, chúc Tết."),
        LunarEventItem("e2", "Rằm tháng Giêng", "15/01 ÂL", "Tâm linh", "Lễ Thượng Nguyên, cầu bình an."),
        LunarEventItem("e3", "Giỗ Tổ Hùng Vương", "10/03 ÂL", "Gia tiên", "Tưởng nhớ cội nguồn."),
        LunarEventItem("e4", "Vu Lan báo hiếu", "15/07 ÂL", "Tâm linh", "Tri ân cha mẹ, làm việc thiện."),
        LunarEventItem("e5", "Tết Trung Thu", "15/08 ÂL", "Lễ Tết", "Phá cỗ, đoàn viên.")
    )

    fun load(context: Context): List<LunarEventItem> {
        val file = File(context.filesDir, FILE_PATH)
        if (!file.exists()) return defaults()
        return runCatching {
            val arr = JSONArray(file.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        LunarEventItem(
                            id = o.optString("id", "ev_$i"),
                            title = o.optString("title", "Sự kiện"),
                            lunarDate = o.optString("lunarDate", ""),
                            category = o.optString("category", "Cá nhân"),
                            note = o.optString("note", "")
                        )
                    )
                }
            }.ifEmpty { defaults() }
        }.getOrElse { defaults() }
    }

    fun save(context: Context, items: List<LunarEventItem>) {
        runCatching {
            val arr = JSONArray()
            items.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("title", item.title)
                        put("lunarDate", item.lunarDate)
                        put("category", item.category)
                        put("note", item.note)
                    }
                )
            }
            val file = File(context.filesDir, FILE_PATH)
            file.parentFile?.mkdirs()
            file.writeText(arr.toString(2))
        }
    }
}

@Composable
fun EventsScreen() {
    val context = LocalContext.current
    var events by remember { mutableStateOf(EventStore.load(context)) }
    val categories = listOf("Tất cả", "Lễ Tết", "Tâm linh", "Gia tiên", "Cá nhân")
    var selectedCategoryIdx by rememberSaveable { mutableIntStateOf(0) }
    var showAddForm by rememberSaveable { mutableStateOf(false) }

    var newTitle by rememberSaveable { mutableStateOf("") }
    var newLunarDate by rememberSaveable { mutableStateOf("") }
    var newCategory by rememberSaveable { mutableStateOf("Cá nhân") }
    var newNote by rememberSaveable { mutableStateOf("") }

    val activeCategory = categories[selectedCategoryIdx]
    val filtered = remember(events, activeCategory) {
        if (activeCategory == "Tất cả") events else events.filter { it.category == activeCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FlatPalette.Background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "SỰ KIỆN ÂM LỊCH",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = FlatPalette.TextPrimary
                )
                Text(
                    text = "${filtered.size} mục đang hiển thị",
                    fontSize = 12.sp,
                    color = FlatPalette.TextSecondary
                )
            }
            Button(
                onClick = { showAddForm = !showAddForm },
                shape = RoundedCornerShape(10.dp),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FlatPalette.Primary)
            ) {
                Text(if (showAddForm) "Đóng" else "+ Thêm")
            }
        }

        // Bộ lọc phẳng
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEachIndexed { idx, cat ->
                val selected = idx == selectedCategoryIdx
                FilterChip(
                    selected = selected,
                    onClick = { selectedCategoryIdx = idx },
                    label = { Text(cat, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (selected) FlatPalette.Primary else FlatPalette.Border),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = FlatPalette.Surface,
                        labelColor = FlatPalette.TextSecondary,
                        selectedContainerColor = FlatPalette.Primary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        if (showAddForm) {
            FlatCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Thêm sự kiện mới", fontWeight = FontWeight.Bold, color = FlatPalette.Primary)
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Tên sự kiện / ngày giỗ *") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newLunarDate,
                        onValueChange = { newLunarDate = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Ngày âm lịch (VD: 12/04 ÂL)") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Cá nhân", "Gia tiên", "Tâm linh", "Lễ Tết").forEach { cat ->
                            val active = newCategory == cat
                            Surface(
                                onClick = { newCategory = cat },
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) FlatPalette.PrimarySoft else FlatPalette.SurfaceMuted,
                                border = BorderStroke(1.dp, if (active) FlatPalette.Primary else FlatPalette.Border)
                            ) {
                                Text(
                                    text = cat,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (active) FlatPalette.Primary else FlatPalette.TextSecondary
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = newNote,
                        onValueChange = { newNote = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Ghi chú") }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showAddForm = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Hủy")
                        }
                        Button(
                            onClick = {
                                val title = newTitle.trim()
                                if (title.isEmpty()) return@Button
                                val updated = listOf(
                                    LunarEventItem(
                                        id = "ev_${System.currentTimeMillis()}",
                                        title = title,
                                        lunarDate = newLunarDate.trim().ifEmpty { "Chưa đặt ngày" },
                                        category = newCategory,
                                        note = newNote.trim()
                                    )
                                ) + events
                                events = updated
                                EventStore.save(context, updated)
                                newTitle = ""
                                newLunarDate = ""
                                newNote = ""
                                showAddForm = false
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp)
                        ) {
                            Text("Lưu")
                        }
                    }
                }
            }
        }

        filtered.forEach { item ->
            val stripeColor = when (item.category) {
                "Lễ Tết" -> FlatPalette.Accent
                "Gia tiên" -> FlatPalette.Gold
                "Tâm linh" -> FlatPalette.Primary
                else -> FlatPalette.Success
            }
            FlatCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(stripeColor)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = FlatPalette.TextPrimary
                            )
                            Text(
                                text = item.lunarDate,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = stripeColor
                            )
                        }
                        Text(
                            text = item.category,
                            fontSize = 11.sp,
                            color = FlatPalette.TextSecondary
                        )
                        if (item.note.isNotBlank()) {
                            Text(
                                text = item.note,
                                fontSize = 13.sp,
                                color = FlatPalette.TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
