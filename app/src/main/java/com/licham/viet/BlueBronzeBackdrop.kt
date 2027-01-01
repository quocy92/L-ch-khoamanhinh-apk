package com.licham.viet

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource

@Composable
fun BlueBronzeBackdrop(
    modifier: Modifier = Modifier,
    drumAlpha: Float = 0.35f,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF071A33))
    ) {
        Image(
            painter = painterResource(R.drawable.bg_trong_dong),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = drumAlpha,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xFF071A33).copy(alpha = 0.65f),
                        0.5f to Color(0xFF0F3B6E).copy(alpha = 0.72f),
                        1.0f to Color(0xFF061529).copy(alpha = 0.90f)
                    )
                )
        )
        content()
    }
}
