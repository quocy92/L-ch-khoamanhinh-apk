package com.licham.viet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

val CardBorder = Color(0xFFE2E8F0)

private val ComponentBlue = Color(0xFF004AAD)

@Composable
fun Choices(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEachIndexed { i, label ->
            val active = i == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) ComponentBlue else Color.White)
                    .border(1.dp, if (active) ComponentBlue else CardBorder, RoundedCornerShape(12.dp))
                    .clickable { onSelect(i) }
                    .padding(horizontal = 8.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (active) Color.White else Color(0xFF0F172A),
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) = Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = Color.White,
    border = BorderStroke(1.dp, CardBorder)
) {
    Column(
        Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content
    )
}

@Composable
fun Rows(items: List<Pair<String, String>>) = Panel {
    items.forEachIndexed { idx, (k, v) ->
        if (idx > 0) HorizontalDivider(color = CardBorder)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(k, fontWeight = FontWeight.SemiBold, color = ComponentBlue, fontSize = 13.sp)
            Text(v, color = Color(0xFF0F172A), fontSize = 14.sp)
        }
    }
}

@Composable
fun YearPick(label: String, year: Int, onChange: (Int) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton({ onChange((year - 1).coerceAtLeast(1900)) }) { Text("−") }
        Text(
            "$label: $year (${canChiOf(year)})",
            Modifier.weight(1f),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.SemiBold
        )
        OutlinedButton({ onChange((year + 1).coerceAtMost(2100)) }) { Text("+") }
    }
}

@Composable
fun Gender(male: Boolean, onChange: (Boolean) -> Unit) {
    Choices(listOf("Nam", "Nữ"), if (male) 0 else 1) { onChange(it == 0) }
}

@Composable
fun DatePickButton(label: String, date: LocalDate, onPick: (LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    if (open) {
        WheelDateDialog(date, { open = false }, allowLunar = true) {
            onPick(it)
            open = false
        }
    }
    OutlinedButton({ open = true }, Modifier.fillMaxWidth()) {
        Text("$label: ${date.dayOfMonth}/${date.monthValue}/${date.year}")
    }
}
