package pl.chrup.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun NeoCard(
    modifier: Modifier = Modifier,
    bgColor: Color = LocalChrupTokens.current.surface,
    shadowOffset: Dp = LocalChrupTokens.current.shadowOffset,
    radius: Dp = LocalChrupTokens.current.radius,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalChrupTokens.current
    val shape = RoundedCornerShape(radius)
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .background(tokens.ink, shape)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(bgColor, shape)
                .border(tokens.borderWidth, tokens.ink, shape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            content = content
        )
    }
}

@Composable
fun NeoDashedButton(
    modifier: Modifier = Modifier,
    bgColor: Color = LocalChrupTokens.current.surface,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalChrupTokens.current
    val shape = RoundedCornerShape(tokens.radius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor, shape)
            .drawBehind {
                val strokePx = 2.2.dp.toPx()
                val dashPx = 8.dp.toPx()
                val gapPx = 6.dp.toPx()
                val radiusPx = tokens.radius.toPx()
                drawRoundRect(
                    color = tokens.ink,
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(
                        width = strokePx,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashPx, gapPx), 0f)
                    )
                )
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun NeoPill(
    text: String,
    bgColor: Color,
    textColor: Color = contrastingInk(bgColor),
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val tokens = LocalChrupTokens.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor, shape)
            .border(2.dp, tokens.ink, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun NeoBackHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    val tokens = LocalChrupTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val btnShape = RoundedCornerShape(10.dp)
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(btnShape)
                .background(tokens.surface, btnShape)
                .border(2.2.dp, tokens.ink, btnShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Wróć",
                tint = tokens.ink,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = tokens.ink,
                lineHeight = 22.sp
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.mutedInk
                )
            }
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun NeoConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    confirmColor: Color = Color(0xFFFE4E4B),
    dismissText: String = "Anuluj",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalChrupTokens.current
    Dialog(onDismissRequest = onDismiss) {
        NeoCard(bgColor = tokens.surface) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                Text(message, fontSize = 14.sp, color = tokens.mutedInk, lineHeight = 20.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeoCard(
                        modifier = Modifier.weight(1f),
                        bgColor = tokens.surfaceMuted,
                        shadowOffset = 2.dp,
                        radius = 10.dp,
                        onClick = onDismiss
                    ) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text(dismissText, fontWeight = FontWeight.Bold, color = tokens.ink, fontSize = 13.sp)
                        }
                    }
                    NeoCard(
                        modifier = Modifier.weight(1f),
                        bgColor = confirmColor,
                        shadowOffset = 2.dp,
                        radius = 10.dp,
                        onClick = onConfirm
                    ) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text(
                                confirmText,
                                fontWeight = FontWeight.Black,
                                color = contrastingInk(confirmColor),
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
