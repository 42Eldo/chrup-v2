package pl.chrup.app.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.chrup.app.ui.theme.LocalChrupTokens
import kotlin.math.roundToInt

data class BagSlice(val label: String, val value: Float, val color: Color)

@Composable
fun ChipBagChart(
    slices: List<BagSlice>,
    modifier: Modifier = Modifier
) {
    val tokens = LocalChrupTokens.current
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 6.dp.toPx()
        val shadow = 4.dp.toPx()
        val bagW = w - pad * 2 - shadow
        val bagH = h - pad * 2 - shadow
        val crimp = bagH * 0.09f
        val teeth = 6
        val toothW = bagW / teeth

        fun buildBagPath(ox: Float = 0f, oy: Float = 0f): Path = Path().apply {
            val l = pad + ox
            val r = pad + bagW + ox
            val t = pad + oy
            val b = pad + bagH + oy
            val waist = bagW * 0.05f

            moveTo(l, t + crimp)
            for (i in 0 until teeth) {
                lineTo(l + i * toothW + toothW * 0.5f, t)
                lineTo(l + (i + 1) * toothW, t + crimp)
            }
            lineTo(r - waist, (t + b) * 0.5f)
            lineTo(r, b - crimp)
            for (i in teeth downTo 1) {
                lineTo(l + i * toothW - toothW * 0.5f, b)
                lineTo(l + (i - 1) * toothW, b - crimp)
            }
            lineTo(l + waist, (t + b) * 0.5f)
            close()
        }

        // Hard offset shadow (neo-brutalist)
        drawPath(buildBagPath(shadow, shadow), color = tokens.ink)

        // Base bag fill
        val bagPath = buildBagPath()
        drawPath(bagPath, color = tokens.surface)

        val total = slices.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(0.0001f)
        clipPath(bagPath) {
            var currentY = pad + bagH
            val fillHeight = bagH - crimp
            slices.filter { it.value > 0f }.forEach { slice ->
                val segH = (slice.value / total) * fillHeight
                val topY = (currentY - segH).coerceAtLeast(pad)
                drawRect(
                    color = slice.color,
                    topLeft = Offset(pad, topY),
                    size = Size(bagW, (currentY - topY).coerceAtLeast(0f))
                )
                drawLine(
                    color = tokens.ink,
                    start = Offset(pad, topY),
                    end = Offset(pad + bagW, topY),
                    strokeWidth = 1.6.dp.toPx()
                )
                currentY = topY
            }
            // Subtle foil sheen band
            drawRect(
                color = Color.White.copy(alpha = 0.14f),
                topLeft = Offset(pad + bagW * 0.14f, pad),
                size = Size(bagW * 0.12f, bagH)
            )
            // Seal lines
            drawLine(
                color = tokens.ink.copy(alpha = 0.45f),
                start = Offset(pad, pad + crimp),
                end = Offset(pad + bagW, pad + crimp),
                strokeWidth = 2.dp.toPx()
            )
            drawLine(
                color = tokens.ink.copy(alpha = 0.45f),
                start = Offset(pad, pad + bagH - crimp),
                end = Offset(pad + bagW, pad + bagH - crimp),
                strokeWidth = 2.dp.toPx()
            )
        }

        // Outer ink stroke
        drawPath(
            path = bagPath,
            color = tokens.ink,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HybridChipBagCard(
    slices: List<BagSlice>,
    modifier: Modifier = Modifier
) {
    val tokens = LocalChrupTokens.current
    val total = slices.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(0.0001f)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ChipBagChart(
            slices = slices,
            modifier = Modifier.size(width = 116.dp, height = 168.dp)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                slices.filter { it.value > 0f }.forEach { slice ->
                    val pct = ((slice.value / total) * 100f).roundToInt()
                    Row(
                        modifier = Modifier
                            .background(tokens.surface, RoundedCornerShape(8.dp))
                            .border(1.5.dp, tokens.ink, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(slice.color, RoundedCornerShape(2.dp))
                                .border(1.dp, tokens.ink, RoundedCornerShape(2.dp))
                        )
                        Text(
                            text = "${slice.label} $pct%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.ink
                        )
                    }
                }
            }
        }
    }
}
