package pl.chrup.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.chrup.app.data.BrandEntity
import pl.chrup.app.data.FlavorWithStats
import pl.chrup.app.data.WeightEntity
import pl.chrup.app.ui.icons.BrandLogoImage
import pl.chrup.app.ui.icons.FlavorImage
import pl.chrup.app.ui.theme.LocalChrupTokens
import pl.chrup.app.ui.theme.NeoCard
import pl.chrup.app.ui.theme.NeoDashedButton
import pl.chrup.app.ui.theme.NeoPill
import pl.chrup.app.ui.theme.contrastingInk
import pl.chrup.app.ui.theme.formatPacks
import pl.chrup.app.ui.theme.toComposeColor

@Composable
fun AddFlowScreen(
    flavors: List<FlavorWithStats>,
    weights: List<WeightEntity>,
    brands: List<BrandEntity>,
    step: Int,
    selectedFlavor: FlavorWithStats?,
    selectedWeight: Int?,
    isHalfPack: Boolean,
    onStepChange: (Int) -> Unit,
    onSelectFlavor: (FlavorWithStats) -> Unit,
    onSelectWeight: (Int) -> Unit,
    onHalfPackToggle: (Boolean) -> Unit,
    onSelectBrand: (BrandEntity) -> Unit,
    onOpenAddCustom: (CustomModalType) -> Unit
) {
    val tokens = LocalChrupTokens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bg)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Pasek kroków 1 | 2 | 3
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(1 to "1. Smak", 2 to "2. Waga", 3 to "3. Marka").forEach { (s, label) ->
                val active = step == s
                val enabled = s == 1 || (s == 2 && selectedFlavor != null) || (s == 3 && selectedFlavor != null && selectedWeight != null)
                val shape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(
                            when {
                                active -> tokens.accent
                                enabled -> tokens.surface
                                else -> tokens.surfaceMuted
                            },
                            shape
                        )
                        .border(2.dp, tokens.ink.copy(alpha = if (enabled || active) 1f else 0.4f), shape)
                        .clickable(enabled = enabled) { onStepChange(s) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label.uppercase(),
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        color = tokens.ink.copy(alpha = if (enabled || active) 1f else 0.4f),
                        maxLines = 1
                    )
                }
            }
        }

        // Wybrane pigułki kontekstowe na kroku 2 i 3
        if (step >= 2 && selectedFlavor != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeoPill(
                    text = selectedFlavor.name,
                    bgColor = selectedFlavor.colorHex.toComposeColor(),
                    onClick = { onStepChange(1) }
                )
                if (step == 3 && selectedWeight != null) {
                    val effG = if (isHalfPack) (selectedWeight / 2).coerceAtLeast(1) else selectedWeight
                    NeoPill(
                        text = if (isHalfPack) "½ × $selectedWeight g ($effG g)" else "$selectedWeight g",
                        bgColor = tokens.accent,
                        onClick = { onStepChange(2) }
                    )
                }
            }
        }

        when (step) {
            1 -> FlavorGridStep(
                flavors = flavors,
                onSelect = onSelectFlavor,
                onAddClick = { onOpenAddCustom(CustomModalType.FLAVOR) }
            )
            2 -> WeightGridStep(
                weights = weights,
                isHalfPack = isHalfPack,
                onHalfToggle = onHalfPackToggle,
                onSelect = onSelectWeight,
                onAddClick = { onOpenAddCustom(CustomModalType.WEIGHT) }
            )
            3 -> BrandGridStep(
                brands = brands,
                onSelect = onSelectBrand,
                onAddClick = { onOpenAddCustom(CustomModalType.BRAND) }
            )
        }
    }
}

@Composable
private fun FlavorGridStep(
    flavors: List<FlavorWithStats>,
    onSelect: (FlavorWithStats) -> Unit,
    onAddClick: () -> Unit
) {
    val tokens = LocalChrupTokens.current
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        items(flavors, key = { it.id }) { fl ->
            val bg = fl.colorHex.toComposeColor()
            val labelInk = contrastingInk(bg)
            NeoCard(
                bgColor = tokens.surface,
                onClick = { onSelect(fl) }
            ) {
                Column(modifier = Modifier.fillMaxWidth().height(126.dp)) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        FlavorImage(
                            imageKey = fl.imageKey,
                            fallbackColor = bg,
                            fallbackLabel = fl.name
                        )
                        // Licznik paczek w prawym górnym rogu
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(28.dp)
                                .background(Color.White, CircleShape)
                                .border(2.dp, tokens.ink, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = formatPacks(fl.totalPacks),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = tokens.ink,
                                maxLines = 1
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bg)
                            .drawTopBorder(tokens.ink)
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = fl.name,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = labelInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        item(span = { GridItemSpan(2) }) {
            NeoDashedButton(
                modifier = Modifier.fillMaxWidth().height(54.dp),
                onClick = onAddClick
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.ink)
                    Spacer(Modifier.width(6.dp))
                    Text("Dodaj smak", fontWeight = FontWeight.Black, fontSize = 14.sp, color = tokens.ink)
                }
            }
        }
    }
}

private fun Modifier.drawTopBorder(color: Color): Modifier =
    this.drawBehind {
        val sw = 2.dp.toPx()
        drawLine(color = color, start = Offset(0f, sw / 2f), end = Offset(size.width, sw / 2f), strokeWidth = sw)
    }

@Composable
private fun WeightGridStep(
    weights: List<WeightEntity>,
    isHalfPack: Boolean,
    onHalfToggle: (Boolean) -> Unit,
    onSelect: (Int) -> Unit,
    onAddClick: () -> Unit
) {
    val tokens = LocalChrupTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Suwak ½ paczki
        NeoCard(bgColor = if (isHalfPack) Color(0xFFFFEFC2) else tokens.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onHalfToggle(!isHalfPack) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Zjadłem pół paczki (½)", fontWeight = FontWeight.Black, fontSize = 15.sp, color = tokens.ink)
                    Text(
                        if (isHalfPack) "Aktywne: zapisze 0,5 paczki i połowę gramów" else "Wyłączone: zapisze całą paczkę",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.mutedInk
                    )
                }
                Switch(
                    checked = isHalfPack,
                    onCheckedChange = onHalfToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFFFB841B),
                        uncheckedThumbColor = tokens.ink,
                        uncheckedTrackColor = tokens.surfaceMuted
                    )
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            items(weights, key = { it.id }) { w ->
                val eff = if (isHalfPack) (w.grams / 2).coerceAtLeast(1) else w.grams
                NeoCard(
                    bgColor = if (isHalfPack) Color(0xFFFFF8DC) else tokens.surface,
                    onClick = { onSelect(w.grams) }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().height(98.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("${w.grams} g", fontSize = 26.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                        if (isHalfPack) {
                            Spacer(Modifier.height(2.dp))
                            NeoPill(text = "½ = $eff g", bgColor = Color(0xFFFB841B))
                        }
                    }
                }
            }
            item(span = { GridItemSpan(2) }) {
                NeoDashedButton(
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    onClick = onAddClick
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.ink)
                        Spacer(Modifier.width(6.dp))
                        Text("Inna gramatura", fontWeight = FontWeight.Black, fontSize = 14.sp, color = tokens.ink)
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandGridStep(
    brands: List<BrandEntity>,
    onSelect: (BrandEntity) -> Unit,
    onAddClick: () -> Unit
) {
    val tokens = LocalChrupTokens.current
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        items(brands, key = { it.id }) { b ->
            val bg = b.colorHex.toComposeColor()
            val textInk = contrastingInk(bg)
            NeoCard(bgColor = bg, onClick = { onSelect(b) }) {
                Box(modifier = Modifier.fillMaxWidth().height(112.dp)) {
                    BrandLogoImage(
                        logoKey = b.logoKey,
                        brandName = b.name,
                        bgColor = bg,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 10.dp, end = 10.dp, top = 16.dp, bottom = 22.dp)
                    )
                    if (!b.storeBadge.isNullOrBlank()) {
                        val badgeColor = when {
                            b.storeBadge.contains("Biedronka", ignoreCase = true) -> Color(0xFFFE4E4B)
                            b.storeBadge.contains("Dino", ignoreCase = true) -> Color(0xFFDC2626)
                            else -> Color(0xFF1A1A1A)
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .background(badgeColor, RoundedCornerShape(6.dp))
                                .border(1.5.dp, tokens.ink, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = b.storeBadge,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                    Text(
                        text = b.name,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = textInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
        }
        item(span = { GridItemSpan(2) }) {
            NeoDashedButton(
                modifier = Modifier.fillMaxWidth().height(54.dp),
                onClick = onAddClick
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.ink)
                    Spacer(Modifier.width(6.dp))
                    Text("Dodaj markę", fontWeight = FontWeight.Black, fontSize = 14.sp, color = tokens.ink)
                }
            }
        }
    }
}
