package com.licham.viet

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// Khớp với model chi tiết sao trả về từ UtilityDataLoader.starDetails(context)
data class StarDetail(
    val name: String = "",
    val overview: String? = null,
    val career: String? = null,
    val finance: String? = null,
    val health: String? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChartView(
    starNames: List<String> = listOf("Tử Vi", "Thiên Cơ", "Thái Dương", "Vũ Khúc", "Thiên Đồng", "Liêm Trinh"),
    initialSelectedStar: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Đọc bảng luận giải chi tiết các sao 1 lần cho mỗi context
    val starDetailsMap = remember(context) {
        UtilityDataLoader.starDetails(context)
    }

    var selectedStarName by remember(starNames, initialSelectedStar) {
        mutableStateOf(initialSelectedStar ?: starNames.firstOrNull())
    }

    val activeDetail: StarDetail? = remember(starDetailsMap, selectedStarName) {
        selectedStarName?.let { name ->
            starDetailsMap[name] ?: starDetailsMap[name.removePrefix("Sao ").trim()]
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Lá số Tử vi — Chi tiết sao",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            starNames.forEach { star ->
                FilterChip(
                    selected = selectedStarName == star,
                    onClick = { selectedStarName = star },
                    label = { Text(star) }
                )
            }
        }

        if (selectedStarName != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = selectedStarName!!,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (!activeDetail?.overview.isNullOrBlank()) {
                        Text(
                            text = activeDetail!!.overview!!,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    StarAspectDetails(detail = activeDetail)
                }
            }
        }
    }
}

@Composable
private fun StarAspectDetails(detail: StarDetail?) {
    if (detail == null) {
        Text(
            text = "Chưa có dữ liệu luận giải chi tiết cho sao này.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val hasAnyAspect = !detail.career.isNullOrBlank() ||
        !detail.finance.isNullOrBlank() ||
        !detail.health.isNullOrBlank()

    if (!hasAnyAspect) return

    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

    if (!detail.career.isNullOrBlank()) {
        AspectBlock(title = "Sự nghiệp", content = detail.career)
    }

    if (!detail.finance.isNullOrBlank()) {
        AspectBlock(title = "Tài chính", content = detail.finance)
    }

    if (!detail.health.isNullOrBlank()) {
        AspectBlock(title = "Sức khỏe", content = detail.health)
    }
}

@Composable
private fun AspectBlock(
    title: String,
    content: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = content,
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(2.dp))
    }
}
