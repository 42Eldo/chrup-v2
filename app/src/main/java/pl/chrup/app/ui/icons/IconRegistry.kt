package pl.chrup.app.ui.icons

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import pl.chrup.app.R
import pl.chrup.app.ui.theme.contrastingInk
import java.io.File

data class PresetAsset(val key: String, val label: String, @DrawableRes val resId: Int)

val BuiltInFlavorPresets = listOf(
    PresetAsset("res_papryka", "Papryka", R.drawable.flavor_papryka),
    PresetAsset("res_zielona_cebulka", "Zielona cebulka", R.drawable.flavor_zielona_cebulka),
    PresetAsset("res_solone", "Solone", R.drawable.flavor_solone),
    PresetAsset("res_ser_cebula", "Ser-cebula", R.drawable.flavor_ser_cebula),
    PresetAsset("res_ser", "Ser", R.drawable.flavor_ser),
    PresetAsset("res_fromage", "Fromage", R.drawable.flavor_fromage),
    PresetAsset("res_bekon", "Bekon", R.drawable.flavor_bekon),
    PresetAsset("res_chakalaka", "Chakalaka", R.drawable.flavor_chakalaka),
    PresetAsset("res_popcorn", "Popcorn", R.drawable.flavor_popcorn),
    PresetAsset("res_bbq", "BBQ", R.drawable.flavor_bbq),
    PresetAsset("res_chili_limonka", "Chili & limonka", R.drawable.flavor_chili_limonka),
    PresetAsset("res_czosnek", "Czosnek", R.drawable.flavor_czosnek),
    PresetAsset("res_ketchup", "Ketchup", R.drawable.flavor_ketchup),
    PresetAsset("res_koperek", "Koperek", R.drawable.flavor_koperek),
    PresetAsset("res_kurczak", "Kurczak", R.drawable.flavor_kurczak),
    PresetAsset("res_orzechowe", "Orzechowe", R.drawable.flavor_orzechowe),
    PresetAsset("res_pizza", "Pizza", R.drawable.flavor_pizza),
    PresetAsset("res_sweet_chili", "Sweet chili", R.drawable.flavor_sweet_chili)
)

val BuiltInBrandLogos = listOf(
    PresetAsset("logo_lays", "Lay's", R.drawable.brand_lays),
    PresetAsset("logo_crunchips", "Crunchips", R.drawable.brand_crunchips),
    PresetAsset("logo_wiejskie", "Wiejskie", R.drawable.brand_wiejskie),
    PresetAsset("logo_przysnacki", "Przysnacki", R.drawable.brand_przysnacki),
    PresetAsset("logo_topchips", "Top Chips", R.drawable.brand_topchips),
    PresetAsset("logo_bigsnack", "Big Snack", R.drawable.brand_bigsnack),
    PresetAsset("logo_none", "Bez marki", R.drawable.brand_none)
)

@DrawableRes
fun resolveFlavorDrawable(imageKey: String?): Int? = when (imageKey) {
    "res_papryka" -> R.drawable.flavor_papryka
    "res_zielona_cebulka", "res_cebulka" -> R.drawable.flavor_zielona_cebulka
    "res_solone" -> R.drawable.flavor_solone
    "res_ser_cebula" -> R.drawable.flavor_ser_cebula
    "res_ser" -> R.drawable.flavor_ser
    "res_fromage" -> R.drawable.flavor_fromage
    "res_bekon" -> R.drawable.flavor_bekon
    "res_chakalaka" -> R.drawable.flavor_chakalaka
    "res_popcorn" -> R.drawable.flavor_popcorn
    "res_bbq" -> R.drawable.flavor_bbq
    "res_chili_limonka" -> R.drawable.flavor_chili_limonka
    "res_czosnek" -> R.drawable.flavor_czosnek
    "res_ketchup" -> R.drawable.flavor_ketchup
    "res_koperek" -> R.drawable.flavor_koperek
    "res_kurczak" -> R.drawable.flavor_kurczak
    "res_orzechowe" -> R.drawable.flavor_orzechowe
    "res_pizza" -> R.drawable.flavor_pizza
    "res_sweet_chili" -> R.drawable.flavor_sweet_chili
    else -> null
}

@DrawableRes
fun resolveBrandDrawable(logoKey: String?): Int? = when (logoKey) {
    "logo_lays" -> R.drawable.brand_lays
    "logo_crunchips" -> R.drawable.brand_crunchips
    "logo_wiejskie" -> R.drawable.brand_wiejskie
    "logo_przysnacki" -> R.drawable.brand_przysnacki
    "logo_topchips" -> R.drawable.brand_topchips
    "logo_bigsnack" -> R.drawable.brand_bigsnack
    "logo_none" -> R.drawable.brand_none
    else -> null
}

fun hasBrandGraphic(logoKey: String?): Boolean {
    if (logoKey == "logo_none") return false
    if (resolveBrandDrawable(logoKey) != null) return true
    return logoKey
        ?.takeIf { !it.startsWith("res_") && !it.startsWith("logo_") }
        ?.let { File(it) }
        ?.exists() == true
}

@Composable
fun FlavorImage(
    imageKey: String?,
    fallbackColor: Color,
    modifier: Modifier = Modifier,
    fallbackLabel: String = ""
) {
    val localFile = imageKey
        ?.takeIf { !it.startsWith("res_") && !it.startsWith("logo_") }
        ?.let { File(it) }
        ?.takeIf { it.exists() }
    val bundledRes = resolveFlavorDrawable(imageKey)

    when {
        localFile != null -> Image(
            painter = rememberAsyncImagePainter(localFile),
            contentDescription = fallbackLabel.ifEmpty { null },
            contentScale = ContentScale.Crop,
            modifier = modifier.fillMaxSize()
        )
        bundledRes != null -> Image(
            painter = painterResource(id = bundledRes),
            contentDescription = fallbackLabel.ifEmpty { null },
            contentScale = ContentScale.Crop,
            modifier = modifier.fillMaxSize()
        )
        else -> {
            // Neo-Brutalist diagonal halftone pattern fallback w kolorze smaku
            val ink = Color(0xFF111111)
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(fallbackColor.copy(alpha = 0.28f)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 18.dp.toPx()
                    var x = -size.height
                    while (x < size.width + size.height) {
                        drawLine(
                            color = fallbackColor.copy(alpha = 0.45f),
                            start = Offset(x, 0f),
                            end = Offset(x + size.height, size.height),
                            strokeWidth = 6.dp.toPx()
                        )
                        x += step
                    }
                }
                val monogram = fallbackLabel
                    .trim()
                    .take(2)
                    .uppercase()
                    .ifEmpty { "?" }
                Box(
                    modifier = Modifier
                        .background(Color.White, RoundedCornerShape(10.dp))
                        .border(2.dp, ink, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = monogram,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = ink
                    )
                }
            }
        }
    }
}

@Composable
fun BrandLogoImage(
    logoKey: String?,
    brandName: String,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    val localFile = logoKey
        ?.takeIf { !it.startsWith("res_") && !it.startsWith("logo_") }
        ?.let { File(it) }
        ?.takeIf { it.exists() }
    val bundledRes = resolveBrandDrawable(logoKey)

    when {
        localFile != null -> Image(
            painter = rememberAsyncImagePainter(localFile),
            contentDescription = brandName,
            contentScale = ContentScale.Fit,
            modifier = modifier.fillMaxSize()
        )
        bundledRes != null -> Image(
            painter = painterResource(id = bundledRes),
            contentDescription = brandName,
            contentScale = ContentScale.Fit,
            modifier = modifier.fillMaxSize()
        )
        else -> {
            val badgeInk = contrastingInk(bgColor)
            Box(
                modifier = modifier
                    .background(Color.White.copy(alpha = if (badgeInk == Color.White) 0.16f else 0.72f), RoundedCornerShape(10.dp))
                    .border(2.dp, Color(0xFF111111), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = brandName.uppercase(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = if (badgeInk == Color.White) Color.White else Color(0xFF111111),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
