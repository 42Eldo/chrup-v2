package pl.chrup.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import pl.chrup.app.data.ImageStorage
import pl.chrup.app.ui.icons.BrandLogoImage
import pl.chrup.app.ui.icons.BuiltInBrandLogos
import pl.chrup.app.ui.icons.BuiltInFlavorPresets
import pl.chrup.app.ui.icons.FlavorImage
import pl.chrup.app.ui.theme.LocalChrupTokens
import pl.chrup.app.ui.theme.NeoCard
import pl.chrup.app.ui.theme.NeoPaletteHexes
import pl.chrup.app.ui.theme.contrastingInk
import pl.chrup.app.ui.theme.toComposeColor

enum class CustomModalType { FLAVOR, WEIGHT, BRAND }

data class CustomModalInitial(
    val title: String? = null,
    val name: String = "",
    val colorHex: String = "#FED001",
    val imageKey: String? = null,
    val storeBadge: String = "",
    val isPinned: Boolean = true,
    val isEditing: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddCustomModal(
    type: CustomModalType,
    initial: CustomModalInitial = CustomModalInitial(),
    onDismiss: () -> Unit,
    onSaveFlavor: (name: String, colorHex: String, imageKey: String?, pin: Boolean) -> Unit = { _, _, _, _ -> },
    onSaveWeight: (grams: Int, pin: Boolean) -> Unit = { _, _ -> },
    onSaveBrand: (name: String, colorHex: String, logoKey: String?, storeBadge: String?, pin: Boolean) -> Unit = { _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = LocalChrupTokens.current

    var textValue by remember(initial) { mutableStateOf(initial.name) }
    var storeBadge by remember(initial) { mutableStateOf(initial.storeBadge) }
    var selectedColor by remember(initial) { mutableStateOf(initial.colorHex.ifBlank { NeoPaletteHexes[2] }) }
    var imageKey by remember(initial) { mutableStateOf(initial.imageKey) }
    var pinPermanently by remember(initial) { mutableStateOf(initial.isPinned) }
    var isImporting by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            isImporting = true
            scope.launch {
                val savedPath = ImageStorage.importFromUri(context, uri)
                if (savedPath != null) imageKey = savedPath
                isImporting = false
            }
        }
    }

    val headerTitle = initial.title ?: when (type) {
        CustomModalType.FLAVOR -> if (initial.isEditing) "Edytuj smak" else "Nowy smak"
        CustomModalType.WEIGHT -> if (initial.isEditing) "Edytuj gramaturę" else "Inna gramatura"
        CustomModalType.BRAND -> if (initial.isEditing) "Edytuj markę" else "Nowa marka"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        NeoCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            bgColor = tokens.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(headerTitle, fontSize = 19.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(tokens.surfaceMuted)
                            .border(2.dp, tokens.ink, CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Zamknij", tint = tokens.ink, modifier = Modifier.size(18.dp))
                    }
                }

                // Live Preview dla smaku i marki
                if (type == CustomModalType.FLAVOR) {
                    val previewColor = selectedColor.toComposeColor()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(2.2.dp, tokens.ink, RoundedCornerShape(12.dp))
                    ) {
                        Column(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f).fillMaxWidth()) {
                                FlavorImage(
                                    imageKey = imageKey,
                                    fallbackColor = previewColor,
                                    fallbackLabel = textValue.ifBlank { "?" }
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(previewColor)
                                    .border(1.5.dp, tokens.ink)
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = textValue.ifBlank { "Podgląd smaku" },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = contrastingInk(previewColor),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else if (type == CustomModalType.BRAND) {
                    val previewColor = selectedColor.toComposeColor()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(86.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(previewColor)
                            .border(2.2.dp, tokens.ink, RoundedCornerShape(12.dp))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BrandLogoImage(
                            logoKey = imageKey,
                            brandName = textValue.ifBlank { "MARKA" },
                            bgColor = previewColor
                        )
                    }
                }

                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    label = {
                        Text(
                            when (type) {
                                CustomModalType.WEIGHT -> "Gramatura (np. 145)"
                                CustomModalType.FLAVOR -> "Nazwa smaku (np. Ketchup)"
                                CustomModalType.BRAND -> "Nazwa marki (np. Pringles)"
                            }
                        )
                    },
                    keyboardOptions = if (type == CustomModalType.WEIGHT) {
                        KeyboardOptions(keyboardType = KeyboardType.Number)
                    } else KeyboardOptions.Default,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (type == CustomModalType.BRAND) {
                    OutlinedTextField(
                        value = storeBadge,
                        onValueChange = { storeBadge = it },
                        label = { Text("Etykieta sklepu (opcjonalnie, np. Biedronka)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (type != CustomModalType.WEIGHT) {
                    Text("Kolor kafelka", fontSize = 12.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeoPaletteHexes.forEach { hex ->
                            val isSel = hex.equals(selectedColor, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(hex.toComposeColor())
                                    .border(if (isSel) 3.5.dp else 1.8.dp, tokens.ink, CircleShape)
                                    .clickable { selectedColor = hex }
                            )
                        }
                    }

                    // Przyciski wyboru obrazka
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeoCard(
                            modifier = Modifier.weight(1f),
                            bgColor = tokens.surfaceMuted,
                            shadowOffset = 2.dp,
                            radius = 10.dp,
                            onClick = { galleryLauncher.launch("image/*") }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = tokens.ink)
                                Spacer(Modifier.width(5.dp))
                                Text(if (isImporting) "Ładuję…" else "Galeria", fontSize = 12.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                            }
                        }
                        NeoCard(
                            modifier = Modifier.weight(1f),
                            bgColor = tokens.surfaceMuted,
                            shadowOffset = 2.dp,
                            radius = 10.dp,
                            onClick = {
                                val suffix = if (type == CustomModalType.BRAND) "chipsy logo" else "chipsy smak"
                                val q = Uri.encode("${textValue.ifBlank { "chipsy" }} $suffix")
                                val url = "https://www.google.com/search?tbm=isch&q=$q"
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp), tint = tokens.ink)
                                Spacer(Modifier.width(5.dp))
                                Text("Google", fontSize = 12.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                            }
                        }
                        if (imageKey != null) {
                            NeoCard(
                                bgColor = tokens.surfaceMuted,
                                shadowOffset = 2.dp,
                                radius = 10.dp,
                                onClick = { imageKey = null }
                            ) {
                                Box(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Usuń grafikę", modifier = Modifier.size(16.dp), tint = tokens.ink)
                                }
                            }
                        }
                    }

                    Text(
                        if (type == CustomModalType.FLAVOR) "Gotowe zdjęcia w aplikacji" else "Gotowe logotypy w aplikacji",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.mutedInk
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presets = if (type == CustomModalType.FLAVOR) BuiltInFlavorPresets else BuiltInBrandLogos
                        presets.forEach { p ->
                            val isSelected = imageKey == p.key
                            Box(
                                modifier = Modifier
                                    .size(width = if (type == CustomModalType.FLAVOR) 72.dp else 76.dp, height = 46.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (type == CustomModalType.BRAND) selectedColor.toComposeColor().copy(alpha = 0.3f) else tokens.surfaceMuted)
                                    .border(if (isSelected) 3.dp else 1.5.dp, tokens.ink, RoundedCornerShape(8.dp))
                                    .clickable {
                                        imageKey = p.key
                                        if (textValue.isBlank()) textValue = p.label
                                    }
                            ) {
                                Image(
                                    painter = painterResource(p.resId),
                                    contentDescription = p.label,
                                    contentScale = if (type == CustomModalType.FLAVOR) ContentScale.Crop else ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(if (type == CustomModalType.BRAND) 4.dp else 0.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { pinPermanently = !pinPermanently }
                ) {
                    Checkbox(
                        checked = pinPermanently,
                        onCheckedChange = { pinPermanently = it },
                        colors = CheckboxDefaults.colors(checkedColor = tokens.ink)
                    )
                    Text("Przypnij na stałe na ekranie głównym", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = tokens.ink)
                }

                val isValid = if (type == CustomModalType.WEIGHT) {
                    (textValue.toIntOrNull() ?: 0) > 0
                } else textValue.trim().isNotEmpty()

                NeoCard(
                    bgColor = if (isValid) tokens.accent else tokens.surfaceMuted,
                    onClick = if (isValid && !isImporting) {
                        {
                            when (type) {
                                CustomModalType.FLAVOR -> onSaveFlavor(textValue.trim(), selectedColor, imageKey, pinPermanently)
                                CustomModalType.WEIGHT -> {
                                    val g = textValue.toIntOrNull() ?: return@NeoCard
                                    if (g > 0) onSaveWeight(g, pinPermanently)
                                }
                                CustomModalType.BRAND -> onSaveBrand(
                                    textValue.trim(),
                                    selectedColor,
                                    imageKey,
                                    storeBadge.trim().ifEmpty { null },
                                    pinPermanently
                                )
                            }
                        }
                    } else null
                ) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (initial.isEditing) "ZAPISZ ZMIANY" else "ZAPISZ",
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = tokens.ink.copy(alpha = if (isValid) 1f else 0.4f)
                        )
                    }
                }
            }
        }
    }
}
