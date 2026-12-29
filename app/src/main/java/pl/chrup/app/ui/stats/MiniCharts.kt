package pl.chrup.app.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.chrup.app.data.BarPoint
import pl.chrup.app.data.HeatmapDay
import pl.chrup.app.ui.theme.LocalChrupTokens
import pl.chrup.app.ui.theme.formatPacks
import pl.chrup.app.ui.theme.formatWeightChartLabel

@Composable
fun NeoBarChart(
    points: List<BarPoint>,
    usePacks: Boolean,
    useKg: Boolean,
    barColor: Color,
    chartHeight: Dp = 120.dp,
    showSubLabels: Boolean = false
) {
    val tokens = LocalChrupTokens.current
    val values = points.map { if (usePacks) it.packs else it.grams.toFloat() }
    val maxVal = values.maxOrNull()?.takeIf { it > 0f } ?: 1f

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        points.forEachIndexed { idx, p ->
            val v = values[idx]
            val ratio = (v / maxVal).coerceIn(0f, 1f)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (v > 0f) {
                    val valueLabel = if (usePacks) formatPacks(p.packs) else formatWeightChartLabel(p.grams, useKg)
                    Text(
                        text = valueLabel,
                        fontSize = if (valueLabel.length >= 6) 7.5.sp else 9.sp,
                        fontWeight = FontWeight.Black,
                        color = tokens.ink,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                } else {
                    Text(text = " ", fontSize = 9.sp)
                }
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight)
                        .background(tokens.surfaceMuted.copy(alpha = 0.55f), RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (v > 0f) {
                        val barFillH = (ratio).coerceAtLeast(0.08f)
                        val isMax = v >= maxVal - 0.001f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(barFillH)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                .background(if (isMax) Color(0xFFFE4E4B) else barColor)
                                .border(
                                    1.8.dp,
                                    tokens.ink,
                                    RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                                )
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(tokens.ink.copy(alpha = 0.16f))
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = p.label,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    textAlign = TextAlign.Center
                )
                if (showSubLabels && p.subLabel.isNotBlank()) {
                    Text(
                        text = p.subLabel,
                        fontSize = 8.sp,
                        color = tokens.mutedInk,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun NeoShareBar(
    share: Float,
    color: Color,
    height: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalChrupTokens.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(tokens.surfaceMuted, shape)
            .border(1.8.dp, tokens.ink, shape)
    ) {
        if (share > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(share.coerceIn(0.05f, 1f))
                    .fillMaxHeight()
                    .background(color, shape)
                    .border(1.2.dp, tokens.ink, shape)
            )
        }
    }
}

@Composable
fun NeoHeatmap12Weeks(days: List<HeatmapDay>) {
    val tokens = LocalChrupTokens.current
    if (days.size < 84) return
    val weeks = days.chunked(7)
    val maxG = days.maxOfOrNull { it.grams }?.takeIf { it > 0 } ?: 1
    val dayNames = listOf("Pn", "Wt", "Śr", "Cz", "Pt", "Sb", "Nd")

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Column(
            modifier = Modifier.width(20.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            dayNames.forEach { d ->
                Box(
                    modifier = Modifier.height(18.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(d, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = tokens.mutedInk)
                }
            }
        }
        weeks.forEach { week ->
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                week.forEach { day ->
                    val ratio = day.grams.toFloat() / maxG.toFloat()
                    val cellColor = when {
                        day.grams <= 0 -> tokens.surfaceMuted
                        ratio < 0.34f -> Color(0xFFFFEFC2)
                        ratio < 0.67f -> Color(0xFFFED001)
                        ratio < 0.9f -> Color(0xFFFB841B)
                        else -> Color(0xFFFE4E4B)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(cellColor, RoundedCornerShape(4.dp))
                            .border(
                                if (day.grams > 0) 1.4.dp else 0.8.dp,
                                if (day.grams > 0) tokens.ink else tokens.ink.copy(alpha = 0.25f),
                                RoundedCornerShape(4.dp)
                            )
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("Mniej", fontSize = 10.sp, color = tokens.mutedInk, fontWeight = FontWeight.Bold)
        listOf(tokens.surfaceMuted, Color(0xFFFFEFC2), Color(0xFFFED001), Color(0xFFFB841B), Color(0xFFFE4E4B)).forEach { c ->
            Box(
                Modifier
                    .height(12.dp)
                    .width(12.dp)
                    .background(c, RoundedCornerShape(3.dp))
                    .border(1.dp, tokens.ink, RoundedCornerShape(3.dp))
            )
        }
        Text("Więcej", fontSize = 10.sp, color = tokens.mutedInk, fontWeight = FontWeight.Bold)
    }
}
