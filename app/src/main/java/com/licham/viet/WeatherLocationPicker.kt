package com.licham.viet

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun WeatherLocationPickerCard(
    context: Context,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<LocationOption>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var isManual by remember { mutableStateOf(ReceiverWeather.isManualLocation(context)) }
    var currentCity by remember { mutableStateOf(ReceiverWeather.getSavedCity(context)) }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 2) {
            results = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        delay(400)
        isSearching = true
        ReceiverWeather.searchLocationOpenMeteo(q) { list ->
            results = list
            isSearching = false
        }
    }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Widget Thời tiết — Vị trí",
                style = MaterialTheme.typography.titleMedium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isManual) "Đang dùng: $currentCity (Thủ công)" else "Đang dùng: $currentCity (GPS)",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (isManual) {
                    TextButton(
                        onClick = {
                            ReceiverWeather.setAutoLocation(context)
                            isManual = false
                            currentCity = ReceiverWeather.getSavedCity(context)
                        }
                    ) {
                        Text("Tự động GPS")
                    }
                }
            }

            HorizontalDivider()

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Nhập tên tỉnh / thành phố") },
                placeholder = { Text("VD: Hà Nội, Đà Nẵng, Hà Tĩnh...") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                query = ""
                                results = emptyList()
                            }
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = "Xóa")
                        }
                    }
                }
            )

            if (isSearching) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            results.forEach { option ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            ReceiverWeather.setManualLocation(
                                context = context,
                                city = option.name,
                                lat = option.lat,
                                lon = option.lon
                            )
                            isManual = true
                            currentCity = option.name
                            query = ""
                            results = emptyList()
                        }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(option.name, style = MaterialTheme.typography.bodyLarge)
                        if (option.admin.isNotBlank()) {
                            Text(
                                option.admin,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
