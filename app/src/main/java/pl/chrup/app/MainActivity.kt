package pl.chrup.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.IntentCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pl.chrup.app.data.AppPreferences
import pl.chrup.app.data.BrandEntity
import pl.chrup.app.data.ChrupDatabase
import pl.chrup.app.data.EntryEntity
import pl.chrup.app.data.FlavorEntity
import pl.chrup.app.data.FlavorWithStats
import pl.chrup.app.data.ImageStorage
import pl.chrup.app.data.ThemeVariant
import pl.chrup.app.data.WeightEntity
import pl.chrup.app.ui.screens.AddCustomModal
import pl.chrup.app.ui.screens.AddFlowScreen
import pl.chrup.app.ui.screens.CustomModalInitial
import pl.chrup.app.ui.screens.CustomModalType
import pl.chrup.app.ui.screens.SettingsScreen
import pl.chrup.app.ui.screens.StatsScreen
import pl.chrup.app.ui.theme.LocalChrupTokens
import pl.chrup.app.ui.theme.tokensFor

class MainActivity : ComponentActivity() {
    private val pendingSharedUri = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureSharedImage(intent)

        val db = ChrupDatabase.get(this)
        val prefs = AppPreferences(this)

        setContent {
            var themeVariant by remember { mutableStateOf(prefs.getThemeVariant()) }
            var defaultUsePacks by remember { mutableStateOf(prefs.getDefaultStatsUnitPacks()) }
            var useKgThreshold by remember { mutableStateOf(prefs.getUseKgThreshold()) }
            val tokens = remember(themeVariant) { tokensFor(themeVariant) }

            CompositionLocalProvider(LocalChrupTokens provides tokens) {
                ChrupAppRoot(
                    db = db,
                    sharedUri = pendingSharedUri.value,
                    onConsumeSharedUri = { pendingSharedUri.value = null },
                    themeVariant = themeVariant,
                    defaultUsePacks = defaultUsePacks,
                    useKgThreshold = useKgThreshold,
                    onThemeChange = {
                        themeVariant = it
                        prefs.setThemeVariant(it)
                    },
                    onDefaultUnitChange = {
                        defaultUsePacks = it
                        prefs.setDefaultStatsUnitPacks(it)
                    },
                    onUseKgThresholdChange = {
                        useKgThreshold = it
                        prefs.setUseKgThreshold(it)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureSharedImage(intent)
    }

    private fun captureSharedImage(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true) {
            val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            if (uri != null) {
                pendingSharedUri.value = uri
                intent.action = Intent.ACTION_MAIN
            }
        }
    }
}

private enum class AppTab(val label: String) {
    ADD("Dodaj"),
    STATS("Statystyki"),
    SETTINGS("Ustawienia")
}

private data class SavedToast(val entryId: Long, val entry: EntryEntity, val label: String)

@Composable
private fun ChrupAppRoot(
    db: ChrupDatabase,
    sharedUri: Uri?,
    onConsumeSharedUri: () -> Unit,
    themeVariant: ThemeVariant,
    defaultUsePacks: Boolean,
    useKgThreshold: Boolean,
    onThemeChange: (ThemeVariant) -> Unit,
    onDefaultUnitChange: (Boolean) -> Unit,
    onUseKgThresholdChange: (Boolean) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val tokens = LocalChrupTokens.current
    val dao = db.dao()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        ChrupDatabase.ensureSeeded(db)
    }

    val pinnedFlavors by dao.observePinnedFlavorsSorted().collectAsState(initial = emptyList())
    val pinnedWeights by dao.observePinnedWeights().collectAsState(initial = emptyList())
    val pinnedBrands by dao.observePinnedBrands().collectAsState(initial = emptyList())

    val allFlavorsStats by dao.observeAllFlavorsWithStats().collectAsState(initial = emptyList())
    val allWeightsStats by dao.observeAllWeightsWithStats().collectAsState(initial = emptyList())
    val allBrandsStats by dao.observeAllBrandsWithStats().collectAsState(initial = emptyList())

    val allFlavors by dao.observeAllFlavors().collectAsState(initial = emptyList())
    val allBrands by dao.observeAllBrands().collectAsState(initial = emptyList())
    val allEntries by dao.observeAllEntries().collectAsState(initial = emptyList())

    var currentTab by remember { mutableStateOf(AppTab.ADD) }
    var flowStep by remember { mutableIntStateOf(1) }
    var chosenFlavor by remember { mutableStateOf<FlavorWithStats?>(null) }
    var chosenWeight by remember { mutableStateOf<Int?>(null) }
    var isHalfPack by remember { mutableStateOf(false) }

    var modalType by remember { mutableStateOf<CustomModalType?>(null) }
    var modalInitial by remember { mutableStateOf(CustomModalInitial()) }

    var savedToast by remember { mutableStateOf<SavedToast?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(savedToast) {
        if (savedToast != null) {
            delay(4500)
            savedToast = null
        }
    }

    LaunchedEffect(infoMessage) {
        if (infoMessage != null) {
            delay(3200)
            infoMessage = null
        }
    }

    // Obsługa systemowego przycisku Wstecz na krokach dodawania (3 -> 2 -> 1)
    BackHandler(enabled = currentTab == AppTab.ADD && flowStep > 1 && modalType == null) {
        flowStep = (flowStep - 1).coerceAtLeast(1)
    }

    // Obsługa obrazka udostępnionego z Google Grafiki: Udostępnij -> CHRUP!
    LaunchedEffect(sharedUri) {
        if (sharedUri != null) {
            val savedPath = ImageStorage.importFromUri(context, sharedUri)
            onConsumeSharedUri()
            if (savedPath != null) {
                currentTab = AppTab.ADD
                modalInitial = CustomModalInitial(
                    title = "Nowy smak z udostępnionego zdjęcia",
                    imageKey = savedPath,
                    colorHex = "#FED001",
                    isPinned = true
                )
                modalType = CustomModalType.FLAVOR
            } else {
                infoMessage = "Nie udało się odczytać udostępnionego obrazka"
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (currentTab) {
                    AppTab.ADD -> AddFlowScreen(
                        flavors = pinnedFlavors,
                        weights = pinnedWeights,
                        brands = pinnedBrands,
                        step = flowStep,
                        selectedFlavor = chosenFlavor,
                        selectedWeight = chosenWeight,
                        isHalfPack = isHalfPack,
                        onStepChange = { flowStep = it },
                        onSelectFlavor = {
                            chosenFlavor = it
                            flowStep = 2
                        },
                        onSelectWeight = {
                            chosenWeight = it
                            flowStep = 3
                        },
                        onHalfPackToggle = { isHalfPack = it },
                        onSelectBrand = { brand ->
                            val fl = chosenFlavor ?: return@AddFlowScreen
                            val w = chosenWeight ?: return@AddFlowScreen
                            val half = isHalfPack
                            val effG = if (half) (w / 2).coerceAtLeast(1) else w
                            val entry = EntryEntity(
                                flavorId = fl.id,
                                brandId = brand.id,
                                packGrams = w,
                                isHalfPack = half,
                                effectiveGrams = effG,
                                packsCount = if (half) 0.5f else 1.0f
                            )
                            scope.launch {
                                val id = dao.insertEntry(entry)
                                savedToast = SavedToast(
                                    entryId = id,
                                    entry = entry,
                                    label = "Dodano: ${fl.name} • $effG g • ${brand.name}"
                                )
                            }
                            // Reset ścieżki dodawania i automatyczne przejście do Statystyk
                            flowStep = 1
                            chosenFlavor = null
                            chosenWeight = null
                            isHalfPack = false
                            currentTab = AppTab.STATS
                        },
                        onOpenAddCustom = { type ->
                            modalInitial = CustomModalInitial(isPinned = true)
                            modalType = type
                        }
                    )

                    AppTab.STATS -> StatsScreen(
                        entries = allEntries,
                        flavors = allFlavors,
                        brands = allBrands,
                        defaultUsePacks = defaultUsePacks,
                        useKg = useKgThreshold,
                        onToggleEntryHalf = { e ->
                            scope.launch {
                                val newHalf = !e.isHalfPack
                                val newEff = if (newHalf) (e.packGrams / 2).coerceAtLeast(1) else e.packGrams
                                dao.updateEntry(
                                    e.copy(
                                        isHalfPack = newHalf,
                                        effectiveGrams = newEff,
                                        packsCount = if (newHalf) 0.5f else 1.0f
                                    )
                                )
                            }
                        },
                        onUpdateEntry = { updated ->
                            scope.launch {
                                dao.updateEntry(updated)
                                infoMessage = "Zapisano datę i godzinę"
                            }
                        },
                        onDeleteEntry = { e ->
                            scope.launch {
                                dao.deleteEntry(e.id)
                                infoMessage = "Usunięto wpis"
                            }
                        }
                    )

                    AppTab.SETTINGS -> SettingsScreen(
                        db = db,
                        allFlavors = allFlavorsStats,
                        allWeights = allWeightsStats,
                        allBrands = allBrandsStats,
                        entriesCount = allEntries.size,
                        themeVariant = themeVariant,
                        defaultUsePacks = defaultUsePacks,
                        useKgThreshold = useKgThreshold,
                        onThemeChange = onThemeChange,
                        onDefaultUnitChange = onDefaultUnitChange,
                        onUseKgThresholdChange = onUseKgThresholdChange,
                        onShowMessage = { infoMessage = it }
                    )
                }
            }

            // Dolny pasek nawigacji Neo-Brutalistyczny
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.surface)
                    .border(2.2.dp, tokens.ink)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val navItems = listOf(
                    Triple(AppTab.ADD, Icons.Rounded.Add, "Dodaj"),
                    Triple(AppTab.STATS, Icons.Rounded.BarChart, "Statystyki"),
                    Triple(AppTab.SETTINGS, Icons.Rounded.Settings, "Ustawienia")
                )
                navItems.forEach { (tab, icon, label) ->
                    val active = currentTab == tab
                    val shape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(shape)
                            .background(if (active) tokens.accent else tokens.bg, shape)
                            .border(2.dp, tokens.ink, shape)
                            .clickable {
                                if (tab == AppTab.ADD && currentTab == AppTab.ADD) {
                                    flowStep = 1
                                }
                                currentTab = tab
                            }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = label, tint = tokens.ink, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Black, color = tokens.ink, maxLines = 1)
                    }
                }
            }
        }

        // Toast po dodaniu paczki z COFNIJ i +1
        savedToast?.let { t ->
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 74.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.heroBg)
                    .border(2.dp, tokens.ink, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = t.label,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "COFNIJ",
                    color = Color(0xFFFF6B6B),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.clickable {
                        scope.launch { dao.deleteEntry(t.entryId) }
                        savedToast = null
                    }
                )
                Text(
                    text = "+1",
                    color = tokens.accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.clickable {
                        scope.launch {
                            val clone = t.entry.copy(id = 0, timestamp = System.currentTimeMillis())
                            val newId = dao.insertEntry(clone)
                            savedToast = SavedToast(newId, clone, "+1 • ${t.label.removePrefix("Dodano: ")}")
                        }
                    }
                )
            }
        } ?: infoMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 74.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.heroBg)
                    .border(2.dp, tokens.ink, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(msg, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    // Modal dodawania z ekranu głównego / Share Sheet
    modalType?.let { type ->
        AddCustomModal(
            type = type,
            initial = modalInitial,
            onDismiss = { modalType = null },
            onSaveFlavor = { name, hex, key, pin ->
                scope.launch {
                    val newId = dao.insertFlavor(
                        FlavorEntity(name = name, colorHex = hex, imageKey = key, isPinned = pin)
                    )
                    chosenFlavor = FlavorWithStats(
                        id = newId,
                        name = name,
                        colorHex = hex,
                        imageKey = key,
                        isPinned = pin,
                        isArchived = false,
                        totalPacks = 0f,
                        lastTimestamp = null
                    )
                    flowStep = if (pin && modalInitial.title == null) 1 else 2
                    infoMessage = "Dodano smak: $name"
                }
                modalType = null
            },
            onSaveWeight = { g, pin ->
                scope.launch {
                    dao.insertWeight(WeightEntity(grams = g, isPinned = pin))
                    chosenWeight = g
                    flowStep = 3
                    infoMessage = "Dodano gramaturę: $g g"
                }
                modalType = null
            },
            onSaveBrand = { name, hex, key, store, pin ->
                scope.launch {
                    val newId = dao.insertBrand(
                        BrandEntity(name = name, colorHex = hex, logoKey = key, storeBadge = store, isPinned = pin)
                    )
                    if (!pin) {
                        val fl = chosenFlavor
                        val w = chosenWeight
                        if (fl != null && w != null) {
                            val half = isHalfPack
                            val effG = if (half) (w / 2).coerceAtLeast(1) else w
                            val entry = EntryEntity(
                                flavorId = fl.id,
                                brandId = newId,
                                packGrams = w,
                                isHalfPack = half,
                                effectiveGrams = effG,
                                packsCount = if (half) 0.5f else 1.0f
                            )
                            val entryId = dao.insertEntry(entry)
                            savedToast = SavedToast(entryId, entry, "Dodano: ${fl.name} • $effG g • $name")
                            flowStep = 1
                            chosenFlavor = null
                            chosenWeight = null
                            isHalfPack = false
                            currentTab = AppTab.STATS
                        }
                    } else {
                        infoMessage = "Dodano markę: $name"
                    }
                }
                modalType = null
            }
        )
    }
}
