package com.solarscope.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.solarscope.core.ui.theme.OceanBlue
import com.solarscope.core.ui.theme.SkyBlue
import com.solarscope.core.ui.theme.SolarAmber
import com.solarscope.core.ui.theme.SolarYellow

@Composable
fun SolarScoreBadge(
    score: Int,
    modifier: Modifier = Modifier
) {
    val color = solarScoreColor(score)
    Box(
        modifier = modifier
            .background(color.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$score%",
            style = MaterialTheme.typography.titleMedium,
            color = color
        )
    }
}

fun solarScoreColor(score: Int): Color = when {
    score >= 80 -> SolarAmber
    score >= 60 -> SolarYellow
    score >= 30 -> SkyBlue
    else -> OceanBlue
}
