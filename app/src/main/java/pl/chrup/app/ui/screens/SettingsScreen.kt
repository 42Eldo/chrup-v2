package pl.chrup.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import pl.chrup.app.data.BackupManager
import pl.chrup.app.data.BrandEntity
import pl.chrup.app.data.BrandWithStats
import pl.chrup.app.data.ChrupDatabase
import pl.chrup.app.data.FlavorEntity
import pl.chrup.app.data.FlavorWithStats
import pl.chrup.app.data.ThemeVariant
import pl.chrup.app.data.WeightEntity
import pl.chrup.app.data.WeightWithStats
import pl.chrup.app.ui.icons.BrandLogoImage
import pl.chrup.app.ui.icons.FlavorImage
import pl.chrup.app.ui.theme.LocalChrupTokens
import pl.chrup.app.ui.theme.NeoCard
import pl.chrup.app.ui.theme.NeoConfirmDialog
import pl.chrup.app.ui.theme.NeoDashedButton
import pl.chrup.app.ui.theme.NeoPill
import pl.chrup.app.ui.theme.contrastingInk
import pl.chrup.app.ui.theme.formatPacks
import pl.chrup.app.ui.theme.toComposeColor
import java.time.LocalDate

private enum class SettingsTab(val label: String) {
    LISTS("Listy"),
    DATA("Kopia i CSV"),
    OPTIONS("Opcje")
}

private enum class ListSubTab(val label: String) {
    FLAVORS("Smaki"),
    WEIGHTS("Wagi"),
    BRANDS("Marki")
}

@Composable
fun SettingsScreen(
    db: ChrupDatabase,
    allFlavors: List<FlavorWithStats>,
    allWeights: List<WeightWithStats>,
    allBrands: List<BrandWithStats>,
    entriesCount: Int,
    themeVariant: ThemeVariant,
    defaultUsePacks: Boolean,
    useKgThreshold: Boolean,
    onThemeChange: (ThemeVariant) -> Unit,
    onDefaultUnitChange: (Boolean) -> Unit,
    onUseKgThresholdChange: (Boolean) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = LocalChrupTokens.current
    val dao = db.dao()

    var tab by remember { mutableStateOf(SettingsTab.LISTS) }
    var listTab by remember { mutableStateOf(ListSubTab.FLAVORS) }

    var editingFlavor by remember { mutableStateOf<FlavorWithStats?>(null) }
    var editingBrand by remember { mutableStateOf<BrandWithStats?>(null) }
    var addModalType by remember { mutableStateOf<CustomModalType?>(null) }

    var pendingImportJson by remember { mutableStateOf<String?>(null) }
    var showClearEntriesDialog by remember { mutableStateOf(false) }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val csv = BackupManager.buildCsv(db)
                    BackupManager.writeToUri(context, uri, csv)
                }.onSuccess { onShowMessage("Zapisano plik CSV") }
                    .onFailure { onShowMessage("Błąd zapisu CSV: ${it.message}") }
            }
        }
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = BackupManager.buildJsonBackup(db)
                    BackupManager.writeToUri(context, uri, json)
                }.onSuccess { onShowMessage("Zapisano kopię JSON") }
                    .onFailure { onShowMessage("Błąd zapisu kopii: ${it.message}") }
            }
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    BackupManager.readFromUri(context, uri)
                }.onSuccess { json -> pendingImportJson = json }
                    .onFailure { onShowMessage("Nie udało się odczytać pliku") }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bg)
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp)
    ) {
        Text("USTAWIENIA", fontSize = 24.sp, fontWeight = FontWeight.Black, color = tokens.ink)
        Spacer(Modifier.height(10.dp))

        // Zakładki główne
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsTab.entries.forEach { t ->
                val active = tab == t
                val shape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(if (active) tokens.accent else tokens.surface, shape)
                        .border(2.dp, tokens.ink, shape)
                        .clickable { tab = t }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(t.label.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Black, color = tokens.ink, maxLines = 1)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        when (tab) {
            SettingsTab.LISTS -> {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ListSubTab.entries.forEach { st ->
                        val active = listTab == st
                        NeoPill(
                            text = when (st) {
                                ListSubTab.FLAVORS -> "Smaki (${allFlavors.size})"
                                ListSubTab.WEIGHTS -> "Wagi (${allWeights.size})"
                                ListSubTab.BRANDS -> "Marki (${allBrands.size})"
                            },
                            bgColor = if (active) Color(0xFF1A1A1A) else tokens.surface,
                            textColor = if (active) Color.White else tokens.ink,
                            modifier = Modifier.weight(1f),
                            onClick = { listTab = st }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (listTab) {
                        ListSubTab.FLAVORS -> {
                            items(allFlavors, key = { it.id }) { fl ->
                                val bg = fl.colorHex.toComposeColor()
                                NeoCard(
                                    bgColor = if (fl.isArchived) tokens.surfaceMuted else tokens.surface,
                                    shadowOffset = 2.dp,
                                    radius = 12.dp
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 58.dp, height = 42.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(2.dp, tokens.ink, RoundedCornerShape(8.dp))
                                        ) {
                                            FlavorImage(fl.imageKey, bg, fallbackLabel = fl.name)
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Text(fl.name, fontSize = 14.sp, fontWeight = FontWeight.Black, color = tokens.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${formatPacks(fl.totalPacks)} paczek" + when {
                                                    fl.isArchived -> " • archiwum"
                                                    !fl.isPinned -> " • ukryty"
                                                    else -> ""
                                                },
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.mutedInk
                                            )
                                        }
                                        SmallIconBtn(Icons.Rounded.Edit, "Edytuj", tokens.surfaceMuted) { editingFlavor = fl }
                                        SmallIconBtn(
                                            Icons.Rounded.PushPin,
                                            "Przypnij",
                                            if (fl.isPinned && !fl.isArchived) tokens.accent else tokens.surfaceMuted
                                        ) {
                                            scope.launch {
                                                dao.updateFlavor(
                                                    FlavorEntity(
                                                        id = fl.id,
                                                        name = fl.name,
                                                        colorHex = fl.colorHex,
                                                        imageKey = fl.imageKey,
                                                        isPinned = !fl.isPinned,
                                                        isArchived = false
                                                    )
                                                )
                                            }
                                        }
                                        SmallIconBtn(
                                            if (fl.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                            "Archiwizuj",
                                            if (fl.isArchived) Color(0xFF36C36F) else tokens.surfaceMuted
                                        ) {
                                            scope.launch {
                                                if (!fl.isArchived && dao.countEntriesForFlavor(fl.id) == 0) {
                                                    dao.deleteFlavor(
                                                        FlavorEntity(fl.id, fl.name, fl.colorHex, fl.imageKey, fl.isPinned, false)
                                                    )
                                                    onShowMessage("Usunięto nieużywany smak")
                                                } else {
                                                    dao.updateFlavor(
                                                        FlavorEntity(fl.id, fl.name, fl.colorHex, fl.imageKey, fl.isPinned, !fl.isArchived)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            item {
                                NeoDashedButton(
                                    modifier = Modifier.fillMaxWidth().height(50.dp),
                                    onClick = { addModalType = CustomModalType.FLAVOR }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.ink)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Dodaj smak", fontWeight = FontWeight.Black, fontSize = 14.sp, color = tokens.ink)
                                    }
                                }
                            }
                        }

                        ListSubTab.WEIGHTS -> {
                            items(allWeights, key = { it.id }) { w ->
                                NeoCard(bgColor = tokens.surface, shadowOffset = 2.dp, radius = 12.dp) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text("${w.grams} g", fontSize = 18.sp, fontWeight = FontWeight.Black, color = tokens.ink, modifier = Modifier.width(74.dp))
                                        Text(
                                            "${w.usageCount} wpisów" + if (!w.isPinned) " • ukryta" else "",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.mutedInk,
                                            modifier = Modifier.weight(1f)
                                        )
                                        SmallIconBtn(
                                            Icons.Rounded.PushPin,
                                            "Przypnij",
                                            if (w.isPinned) tokens.accent else tokens.surfaceMuted
                                        ) {
                                            scope.launch { dao.updateWeight(WeightEntity(w.id, w.grams, !w.isPinned)) }
                                        }
                                        SmallIconBtn(Icons.Rounded.Delete, "Usuń", Color(0xFFFFE4E4), Color(0xFFC92E2F)) {
                                            scope.launch {
                                                dao.deleteWeight(WeightEntity(w.id, w.grams, w.isPinned))
                                                onShowMessage("Usunięto gramaturę ${w.grams} g")
                                            }
                                        }
                                    }
                                }
                            }
                            item {
                                NeoDashedButton(
                                    modifier = Modifier.fillMaxWidth().height(50.dp),
                                    onClick = { addModalType = CustomModalType.WEIGHT }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.ink)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Dodaj gramaturę", fontWeight = FontWeight.Black, fontSize = 14.sp, color = tokens.ink)
                                    }
                                }
                            }
                        }

                        ListSubTab.BRANDS -> {
                            items(allBrands, key = { it.id }) { b ->
                                val bg = b.colorHex.toComposeColor()
                                NeoCard(
                                    bgColor = if (b.isArchived) tokens.surfaceMuted else tokens.surface,
                                    shadowOffset = 2.dp,
                                    radius = 12.dp
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 62.dp, height = 42.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(bg)
                                                .border(2.dp, tokens.ink, RoundedCornerShape(8.dp))
                                                .padding(2.dp)
                                        ) {
                                            BrandLogoImage(b.logoKey, b.name, bg)
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Text(b.name, fontSize = 14.sp, fontWeight = FontWeight.Black, color = tokens.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            val extra = listOfNotNull(
                                                b.storeBadge?.takeIf { it.isNotBlank() },
                                                "${formatPacks(b.totalPacks)} szt.",
                                                if (b.isArchived) "archiwum" else null
                                            ).joinToString(" • ")
                                            Text(extra, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = tokens.mutedInk, maxLines = 1)
                                        }
                                        SmallIconBtn(Icons.Rounded.Edit, "Edytuj", tokens.surfaceMuted) { editingBrand = b }
                                        SmallIconBtn(
                                            Icons.Rounded.PushPin,
                                            "Przypnij",
                                            if (b.isPinned && !b.isArchived) tokens.accent else tokens.surfaceMuted
                                        ) {
                                            scope.launch {
                                                dao.updateBrand(
                                                    BrandEntity(b.id, b.name, b.colorHex, b.logoKey, b.storeBadge, !b.isPinned, false)
                                                )
                                            }
                                        }
                                        SmallIconBtn(
                                            if (b.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                            "Archiwizuj",
                                            if (b.isArchived) Color(0xFF36C36F) else tokens.surfaceMuted
                                        ) {
                                            scope.launch {
                                                if (!b.isArchived && dao.countEntriesForBrand(b.id) == 0) {
                                                    dao.deleteBrand(
                                                        BrandEntity(b.id, b.name, b.colorHex, b.logoKey, b.storeBadge, b.isPinned, false)
                                                    )
                                                    onShowMessage("Usunięto nieużywaną markę")
                                                } else {
                                                    dao.updateBrand(
                                                        BrandEntity(b.id, b.name, b.colorHex, b.logoKey, b.storeBadge, b.isPinned, !b.isArchived)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            item {
                                NeoDashedButton(
                                    modifier = Modifier.fillMaxWidth().height(50.dp),
                                    onClick = { addModalType = CustomModalType.BRAND }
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
                }
            }

            SettingsTab.DATA -> {
                val stamp = LocalDate.now().toString()
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        NeoCard(bgColor = tokens.heroBg) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("BAZA LOKALNA (100% OFFLINE)", fontSize = 11.sp, fontWeight = FontWeight.Black, color = tokens.accent)
                                Text(
                                    "$entriesCount wpisów • ${allFlavors.size} smaków • ${allWeights.size} wag • ${allBrands.size} marek",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    item {
                        ActionRowCard(
                            title = "Zapisz eksport CSV",
                            subtitle = "Średniki + polskie znaki (UTF-8 BOM dla Excela)",
                            icon = Icons.Rounded.Download,
                            bgColor = Color(0xFF36C36F)
                        ) { saveCsvLauncher.launch("chrup_eksport_$stamp.csv") }
                    }
                    item {
                        ActionRowCard(
                            title = "Udostępnij CSV",
                            subtitle = "Wyślij plik przez Gmail, Dysk lub komunikator",
                            icon = Icons.Rounded.Share,
                            bgColor = Color(0xFF40B9F5)
                        ) {
                            scope.launch {
                                runCatching {
                                    BackupManager.shareTextFile(
                                        context,
                                        "chrup_eksport_$stamp.csv",
                                        "text/csv",
                                        BackupManager.buildCsv(db)
                                    )
                                }.onFailure { onShowMessage("Nie udało się udostępnić CSV") }
                            }
                        }
                    }
                    item {
                        ActionRowCard(
                            title = "Kopiuj CSV do schowka",
                            subtitle = "Szybkie wklejenie bezpośrednio do arkusza",
                            icon = Icons.Rounded.ContentCopy,
                            bgColor = tokens.surface
                        ) {
                            scope.launch {
                                val csv = BackupManager.buildCsv(db)
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("CHRUP CSV", csv))
                                onShowMessage("Skopiowano CSV do schowka")
                            }
                        }
                    }
                    item {
                        ActionRowCard(
                            title = "Zapisz pełną kopię JSON",
                            subtitle = "Wszystkie wpisy, smaki, wagi i marki",
                            icon = Icons.Rounded.Download,
                            bgColor = tokens.accent
                        ) { saveJsonLauncher.launch("chrup_backup_$stamp.json") }
                    }
                    item {
                        ActionRowCard(
                            title = "Udostępnij kopię JSON",
                            subtitle = "Zapisz kopię bezpieczeństwa poza telefonem",
                            icon = Icons.Rounded.Share,
                            bgColor = Color(0xFFFFEFC2)
                        ) {
                            scope.launch {
                                runCatching {
                                    BackupManager.shareTextFile(
                                        context,
                                        "chrup_backup_$stamp.json",
                                        "application/json",
                                        BackupManager.buildJsonBackup(db)
                                    )
                                }.onFailure { onShowMessage("Nie udało się udostępnić kopii") }
                            }
                        }
                    }
                    item {
                        ActionRowCard(
                            title = "Importuj kopię JSON",
                            subtitle = "Przywróć lub dołącz dane z pliku .json",
                            icon = Icons.Rounded.Upload,
                            bgColor = Color(0xFFFB841B)
                        ) { openJsonLauncher.launch(arrayOf("application/json", "*/*")) }
                    }
                }
            }

            SettingsTab.OPTIONS -> {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        NeoCard(bgColor = tokens.surface) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("WARIANT TŁA", fontSize = 12.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ThemeVariant.entries.forEach { v ->
                                        val active = themeVariant == v
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (active) tokens.accent else tokens.surfaceMuted)
                                                .border(2.dp, tokens.ink, RoundedCornerShape(10.dp))
                                                .clickable { onThemeChange(v) }
                                                .padding(vertical = 10.dp, horizontal = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(v.label, fontSize = 11.sp, fontWeight = FontWeight.Black, color = tokens.ink, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        NeoCard(bgColor = tokens.surface) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onDefaultUnitChange(!defaultUsePacks) }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Domyślna jednostka w Statystykach", fontSize = 14.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                                    Text(
                                        if (defaultUsePacks) "Paczki (szt.)" else "Gramy (g)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.mutedInk
                                    )
                                }
                                Switch(
                                    checked = defaultUsePacks,
                                    onCheckedChange = onDefaultUnitChange,
                                    colors = SwitchDefaults.colors(checkedTrackColor = tokens.accent, checkedThumbColor = tokens.ink)
                                )
                            }
                        }
                    }
                    item {
                        NeoCard(bgColor = tokens.surface) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onUseKgThresholdChange(!useKgThreshold) }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Przeliczaj na kg od 1000 g", fontSize = 14.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                                    Text(
                                        if (useKgThreshold) "Włączone: np. 1,2 kg" else "Wyłączone: zawsze gramy (np. 1200 g)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.mutedInk
                                    )
                                }
                                Switch(
                                    checked = useKgThreshold,
                                    onCheckedChange = onUseKgThresholdChange,
                                    colors = SwitchDefaults.colors(checkedTrackColor = tokens.accent, checkedThumbColor = tokens.ink)
                                )
                            }
                        }
                    }
                    item {
                        ActionRowCard(
                            title = "Przywróć domyślne kategorie",
                            subtitle = "Odtwarza brakujące lub ukryte startowe smaki, wagi i marki",
                            icon = Icons.Rounded.Restore,
                            bgColor = Color(0xFFFFEFC2)
                        ) {
                            scope.launch {
                                val count = ChrupDatabase.restoreMissingDefaults(db)
                                onShowMessage(if (count > 0) "Przywrócono $count elementów" else "Wszystkie domyślne już są aktywne")
                            }
                        }
                    }
                    item {
                        ActionRowCard(
                            title = "Wyczyść historię wpisów",
                            subtitle = "Usuwa wszystkie zapisane paczki (kategorie zostają)",
                            icon = Icons.Rounded.Delete,
                            bgColor = Color(0xFFFE4E4B)
                        ) { showClearEntriesDialog = true }
                    }
                    item {
                        NeoCard(bgColor = tokens.surfaceMuted, shadowOffset = 2.dp) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text("CHRUP! v2.1", fontSize = 14.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                                Text(
                                    "Lokalny rejestr chipsów • SQLite (Room) • Zero reklam i chmury • Wbudowane zdjęcia smaków i logotypy marek.",
                                    fontSize = 11.sp,
                                    color = tokens.mutedInk
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal dodawania nowej pozycji ze Settings
    addModalType?.let { type ->
        AddCustomModal(
            type = type,
            onDismiss = { addModalType = null },
            onSaveFlavor = { name, hex, key, pin ->
                scope.launch {
                    dao.insertFlavor(FlavorEntity(name = name, colorHex = hex, imageKey = key, isPinned = pin))
                    onShowMessage("Dodano smak: $name")
                }
                addModalType = null
            },
            onSaveWeight = { g, pin ->
                scope.launch {
                    dao.insertWeight(WeightEntity(grams = g, isPinned = pin))
                    onShowMessage("Dodano gramaturę: $g g")
                }
                addModalType = null
            },
            onSaveBrand = { name, hex, key, store, pin ->
                scope.launch {
                    dao.insertBrand(BrandEntity(name = name, colorHex = hex, logoKey = key, storeBadge = store, isPinned = pin))
                    onShowMessage("Dodano markę: $name")
                }
                addModalType = null
            }
        )
    }

    // Modal edycji smaku
    editingFlavor?.let { fl ->
        AddCustomModal(
            type = CustomModalType.FLAVOR,
            initial = CustomModalInitial(
                name = fl.name,
                colorHex = fl.colorHex,
                imageKey = fl.imageKey,
                isPinned = fl.isPinned,
                isEditing = true
            ),
            onDismiss = { editingFlavor = null },
            onSaveFlavor = { name, hex, key, pin ->
                scope.launch {
                    dao.updateFlavor(
                        FlavorEntity(
                            id = fl.id,
                            name = name,
                            colorHex = hex,
                            imageKey = key,
                            isPinned = pin,
                            isArchived = fl.isArchived
                        )
                    )
                    onShowMessage("Zapisano smak: $name")
                }
                editingFlavor = null
            }
        )
    }

    // Modal edycji marki
    editingBrand?.let { br ->
        AddCustomModal(
            type = CustomModalType.BRAND,
            initial = CustomModalInitial(
                name = br.name,
                colorHex = br.colorHex,
                imageKey = br.logoKey,
                storeBadge = br.storeBadge.orEmpty(),
                isPinned = br.isPinned,
                isEditing = true
            ),
            onDismiss = { editingBrand = null },
            onSaveBrand = { name, hex, key, store, pin ->
                scope.launch {
                    dao.updateBrand(
                        BrandEntity(
                            id = br.id,
                            name = name,
                            colorHex = hex,
                            logoKey = key,
                            storeBadge = store,
                            isPinned = pin,
                            isArchived = br.isArchived
                        )
                    )
                    onShowMessage("Zapisano markę: $name")
                }
                editingBrand = null
            }
        )
    }

    // Potwierdzenie importu JSON
    pendingImportJson?.let { raw ->
        NeoConfirmDialog(
            title = "Import kopii JSON",
            message = "Dołączyć dane z kopii do obecnej bazy (bez duplikatów) czy zastąpić całą obecną bazę?",
            confirmText = "Zastąp",
            confirmColor = Color(0xFFFE4E4B),
            dismissText = "Dołącz",
            onConfirm = {
                scope.launch {
                    runCatching {
                        BackupManager.importJsonBackup(db, raw, replaceExisting = true)
                    }.onSuccess { r ->
                        onShowMessage("Zastąpiono: ${r.entries} wpisów, ${r.flavors} smaków, ${r.brands} marek")
                    }.onFailure {
                        onShowMessage("Nieprawidłowy plik kopii JSON")
                    }
                }
                pendingImportJson = null
            },
            onDismiss = {
                scope.launch {
                    runCatching {
                        BackupManager.importJsonBackup(db, raw, replaceExisting = false)
                    }.onSuccess { r ->
                        onShowMessage("Dołączono: +${r.entries} wpisów, +${r.flavors} smaków, +${r.brands} marek")
                    }.onFailure {
                        onShowMessage("Nieprawidłowy plik kopii JSON")
                    }
                }
                pendingImportJson = null
            }
        )
    }

    if (showClearEntriesDialog) {
        NeoConfirmDialog(
            title = "Wyczyścić historię?",
            message = "Wszystkie zapisane wpisy ($entriesCount) zostaną trwale usunięte. Zrób najpierw kopię JSON, jeśli chcesz je zachować.",
            confirmText = "Wyczyść",
            onConfirm = {
                scope.launch {
                    dao.clearAllEntries()
                    onShowMessage("Historia wyczyszczona")
                }
                showClearEntriesDialog = false
            },
            onDismiss = { showClearEntriesDialog = false }
        )
    }
}

@Composable
private fun SmallIconBtn(
    icon: ImageVector,
    description: String,
    bgColor: Color,
    tint: Color = Color(0xFF111111),
    onClick: () -> Unit
) {
    val tokens = LocalChrupTokens.current
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor, RoundedCornerShape(8.dp))
            .border(1.8.dp, tokens.ink, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun ActionRowCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    bgColor: Color,
    onClick: () -> Unit
) {
    val tokens = LocalChrupTokens.current
    val ink = contrastingInk(bgColor)
    NeoCard(bgColor = bgColor, shadowOffset = 3.dp, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (ink == Color.White) 0.22f else 0.72f))
                    .border(2.dp, tokens.ink, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = if (ink == Color.White) Color.White else tokens.ink, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Black, color = ink)
                Text(subtitle, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ink.copy(alpha = 0.85f))
            }
        }
    }
}
