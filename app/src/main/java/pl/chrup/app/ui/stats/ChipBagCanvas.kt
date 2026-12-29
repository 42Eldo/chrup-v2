package pl.chrup.app.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import pl.chrup.app.ui.theme.LocalChrupTokens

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
        val bagW = w - pad * 2 - 4.dp.toPx()
        val bagH = h - pad * 2 - 4.dp.toPx()
        val crimp = bagH * 0.085f
        val teeth = 6
        val toothW = bagW / teeth

        fun buildBagPath(ox: Float = 0f, oy: Float = 0f): Path = Path().apply {
            val l = pad + ox
            val r = pad + bagW + ox
            val t = pad + oy
            val b = pad + bagH + oy
            val midY = (t + b) / 2f
            val waist = bagW * 0.055f

            moveTo(l, t + crimp)
            for (i in 0 until teeth) {
                lineTo(l + i * toothW + toothW / 2f, t)
                lineTo(l + (i + 1) * toothW, t + crimp)
            }
            lineTo(r - waist, midY)
            lineTo(r, b - crimp)
            for (i in teeth downTo 1) {
                lineTo(l + i * toothW - toothW / 2f, b)
                lineTo(l + (i - 1) * toothW, b - crimp)
            }
            lineTo(l + waist, midY)
            close()
        }

        // Twardy cień Neo-Brutal
        drawPath(buildBagPath(4.dp.toPx(), 4.dp.toPx()), color = tokens.ink)

        val bagPath = buildBagPath()
        val total = slices.sumOf { it.value.toDouble() }.toFloat()

        clipPath(bagPath) {
            drawRect(color = tokens.surfaceMuted, topLeft = Offset.Zero, size = size)
            if (total > 0f) {
                val usableTop = pad + crimp * 0.6f
                val usableH = bagH - crimp * 1.2f
                var curY = usableTop + usableH
                slices.forEach { s ->
                    val segH = (s.value / total) * usableH
                    if (segH > 0.5f) {
                        curY -= segH
                        drawRect(
                            color = s.color,
                            topLeft = Offset(0f, curY),
                            size = Size(w, segH + 1f)
                        )
                        drawLine(
                            color = tokens.ink,
                            start = Offset(0f, curY),
                            end = Offset(w, curY),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                }
            }
            // Subtelny błysk folii po lewej stronie paczki
            drawRect(
                color = Color.White.copy(alpha = 0.24f),
                topLeft = Offset(pad + bagW * 0.14f, pad + crimp),
                size = Size(bagW * 0.11f, bagH - crimp * 2)
            )
            // Zgrzewy górny i dolny
            drawLine(
                color = tokens.ink.copy(alpha = 0.35f),
                start = Offset(pad, pad + crimp * 1.3f),
                end = Offset(pad + bagW, pad + crimp * 1.3f),
                strokeWidth = 1.2.dp.toPx()
            )
            drawLine(
                color = tokens.ink.copy(alpha = 0.35f),
                start = Offset(pad, pad + bagH - crimp * 1.3f),
                end = Offset(pad + bagW, pad + bagH - crimp * 1.3f),
                strokeWidth = 1.2.dp.toPx()
            )
        }

        drawPath(
            path = bagPath,
            color = tokens.ink,
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
