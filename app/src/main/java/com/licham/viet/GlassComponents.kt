package com.licham.viet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val GlassAccentRed = Color(0xFFB91C1C)
private val GlassTextIdle = Color(0xFF374151)

@Composable
fun LiquidGlassOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    val rimBrush = if (selected) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xD9FFFFFF),
                GlassAccentRed.copy(alpha = 0.55f),
                Color(0x33FFFFFF)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0x99FFFFFF),
                Color(0x26000000)
            )
        )
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (selected) 6.dp else 0.dp,
                shape = shape,
                ambientColor = Color(0x14000000),
                spotColor = Color(0x18000000)
            )
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = if (selected) {
                        listOf(Color(0x24FFFFFF), Color(0x08FFFFFF))
                    } else {
                        listOf(Color(0x12FFFFFF), Color(0x00FFFFFF))
                    }
                )
            )
            .border(width = if (selected) 1.2.dp else 1.dp, brush = rimBrush, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) GlassAccentRed else GlassTextIdle,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LiquidGlassZodiacTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val rimBrush = if (selected) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xE6FFFFFF),
                GlassAccentRed.copy(alpha = 0.7f),
                Color(0x33FFFFFF)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0x80FFFFFF),
                Color(0x1F000000)
            )
        )
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) Color(0x14FFFFFF) else Color.Transparent)
            .border(width = if (selected) 1.5.dp else 1.dp, brush = rimBrush, shape = shape)
            .clickable(onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) GlassAccentRed else GlassTextIdle,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
