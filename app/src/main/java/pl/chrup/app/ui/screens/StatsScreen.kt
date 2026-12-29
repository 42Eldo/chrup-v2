package pl.chrup.app.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.chrup.app.data.BrandEntity
import pl.chrup.app.data.EntryEntity
import pl.chrup.app.data.FlavorEntity
import pl.chrup.app.data.StatsCalculator
import pl.chrup.app.data.StatsPeriod
import pl.chrup.app.data.StatsSummary
import pl.chrup.app.ui.icons.BrandLogoImage
import pl.chrup.app.ui.icons.FlavorImage
import pl.chrup.app.ui.stats.BagSlice
import pl.chrup.app.ui.stats.ChipBagChart
import pl.chrup.app.ui.stats.NeoBarChart
import pl.chrup.app.ui.stats.NeoHeatmap12Weeks
import pl.chrup.app.ui.stats.NeoShareBar
import pl.chrup.app.ui.theme.LocalChrupTokens
import pl.chrup.app.ui.theme.NeoBackHeader
import pl.chrup.app.ui.theme.NeoCard
import pl.chrup.app.ui.theme.NeoConfirmDialog
import pl.chrup.app.ui.theme.NeoPill
import pl.chrup.app.ui.theme.contrastingInk
import pl.chrup.app.ui.theme.formatPacks
import pl.chrup.app.ui.theme.formatPercent
import pl.chrup.app.ui.theme.formatWeight
import pl.chrup.app.ui.theme.formatWeightFloat
import pl.chrup.app.ui.theme.toComposeColor
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed interface StatsRoute {
    data object Overview : StatsRoute
    data object History : StatsRoute
    data object FlavorRanking : StatsRoute
    data object BrandRanking : StatsRoute
    data object WeightsDetail : StatsRoute
    data object ActivityDetail : StatsRoute
    data object TrendsDetail : StatsRoute
    data class FlavorDetail(val flavorId: Long) : StatsRoute
    data class BrandDetail(val brandId: Long) : StatsRoute
}

private fun openEntryDateTimePicker(
    context: Context,
    entry: EntryEntity,
    onPicked: (Long) -> Unit
) {
    val zone = ZoneId.systemDefault()
    val current = Instant.ofEpochMilli(entry.timestamp).atZone(zone).toLocalDateTime()

    DatePickerDialog(
        context,
        { _, year, monthZeroBased, dayOfMonth ->
            TimePickerDialog(
                context,
                { _, hourOfDay, minute ->
                    val updatedDt = LocalDateTime.of(
                        year,
                        monthZeroBased + 1,
                        dayOfMonth,
                        hourOfDay,
                        minute,
                        0,
                        0
                    )
                    onPicked(updatedDt.atZone(zone).toInstant().toEpochMilli())
                },
                current.hour,
                current.minute,
                true
            ).show()
        },
        current.year,
        current.monthValue - 1,
        current.dayOfMonth
    ).show()
}

@Composable
fun StatsScreen(
    entries: List<EntryEntity>,
    flavors: List<FlavorEntity>,
    brands: List<BrandEntity>,
    defaultUsePacks: Boolean,
    useKg: Boolean,
    onToggleEntryHalf: (EntryEntity) -> Unit,
    onUpdateEntry: (EntryEntity) -> Unit,
    onDeleteEntry: (EntryEntity) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalChrupTokens.current
    var period by remember { mutableStateOf(StatsPeriod.DAYS_30) }
    var usePacks by remember(defaultUsePacks) { mutableStateOf(defaultUsePacks) }
    var routeStack by remember { mutableStateOf(listOf<StatsRoute>(StatsRoute.Overview)) }
    val route = routeStack.lastOrNull() ?: StatsRoute.Overview
    var entryToDelete by remember { mutableStateOf<EntryEntity?>(null) }

    fun pushRoute(next: StatsRoute) {
        routeStack = routeStack + next
    }

    fun popRoute() {
        routeStack = if (routeStack.size > 1) routeStack.dropLast(1) else listOf(StatsRoute.Overview)
    }

    BackHandler(enabled = routeStack.size > 1) {
        popRoute()
    }

    val openDateEditor: (EntryEntity) -> Unit = { entry ->
        openEntryDateTimePicker(context, entry) { newTs ->
            onUpdateEntry(entry.copy(timestamp = newTs))
        }
    }

    val flavorMap = remember(flavors) { flavors.associateBy { it.id } }
    val brandMap = remember(brands) { brands.associateBy { it.id } }
    val summary = remember(period, entries, flavors, brands) {
        StatsCalculator.compute(period, entries, flavors, brands)
    }

    Box(modifier = Modifier.fillMaxSize().background(tokens.bg)) {
        when (val r = route) {
            StatsRoute.Overview -> StatsOverviewView(
                summary = summary,
                period = period,
                usePacks = usePacks,
                useKg = useKg,
                onPeriodChange = { period = it },
                onToggleUnit = { usePacks = !usePacks },
                onNavigate = ::pushRoute
            )
            StatsRoute.History -> StatsHistoryView(
                entries = summary.filteredEntries,
                period = period,
                useKg = useKg,
                flavorMap = flavorMap,
                brandMap = brandMap,
                onBack = ::popRoute,
                onToggleHalf = onToggleEntryHalf,
                onEditDateTime = openDateEditor,
                onRequestDelete = { entryToDelete = it }
            )
            StatsRoute.FlavorRanking -> StatsFlavorRankingView(
                summary = summary,
                usePacks = usePacks,
                useKg = useKg,
                onBack = ::popRoute,
                onOpenFlavor = { pushRoute(StatsRoute.FlavorDetail(it)) }
            )
            StatsRoute.BrandRanking -> StatsBrandRankingView(
                summary = summary,
                useKg = useKg,
                onBack = ::popRoute,
                onOpenBrand = { pushRoute(StatsRoute.BrandDetail(it)) }
            )
            StatsRoute.WeightsDetail -> StatsWeightsDetailView(
                summary = summary,
                useKg = useKg,
                onBack = ::popRoute
            )
            StatsRoute.ActivityDetail -> StatsActivityDetailView(
                summary = summary,
                usePacks = usePacks,
                useKg = useKg,
                onBack = ::popRoute
            )
            StatsRoute.TrendsDetail -> StatsTrendsDetailView(
                summary = summary,
                usePacks = usePacks,
                useKg = useKg,
                onBack = ::popRoute
            )
            is StatsRoute.FlavorDetail -> {
                val fl = flavorMap[r.flavorId]
                if (fl != null) {
                    StatsFlavorDetailView(
                        flavor = fl,
                        entries = summary.filteredEntries.filter { it.flavorId == fl.id },
                        period = period,
                        useKg = useKg,
                        brandMap = brandMap,
                        onBack = ::popRoute,
                        onToggleHalf = onToggleEntryHalf,
                        onEditDateTime = openDateEditor,
                        onRequestDelete = { entryToDelete = it }
                    )
                } else {
                    LaunchedEffect(r) { popRoute() }
                }
            }
            is StatsRoute.BrandDetail -> {
                val br = brandMap[r.brandId]
                if (br != null) {
                    StatsBrandDetailView(
                        brand = br,
                        entries = summary.filteredEntries.filter { it.brandId == br.id },
                        period = period,
                        useKg = useKg,
                        flavorMap = flavorMap,
                        onBack = ::popRoute,
                        onToggleHalf = onToggleEntryHalf,
                        onEditDateTime = openDateEditor,
                        onRequestDelete = { entryToDelete = it }
                    )
                } else {
                    LaunchedEffect(r) { popRoute() }
                }
            }
        }
    }

    entryToDelete?.let { target ->
        val fName = flavorMap[target.flavorId]?.name ?: "Smak"
        NeoConfirmDialog(
            title = "Usunąć wpis?",
            message = "$fName (${formatWeight(target.effectiveGrams, useKg)}) zostanie trwale usunięty z historii.",
            confirmText = "Usuń",
            onConfirm = {
                onDeleteEntry(target)
                entryToDelete = null
            },
            onDismiss = { entryToDelete = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatsOverviewView(
    summary: StatsSummary,
    period: StatsPeriod,
    usePacks: Boolean,
    useKg: Boolean,
    onPeriodChange: (StatsPeriod) -> Unit,
    onToggleUnit: () -> Unit,
    onNavigate: (StatsRoute) -> Unit
) {
    val tokens = LocalChrupTokens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("STATYSTYKI", fontSize = 24.sp, fontWeight = FontWeight.Black, color = tokens.ink)

        // Filtr okresu
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatsPeriod.entries.forEach { p ->
                val active = period == p
                val shape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(if (active) tokens.accent else tokens.surface, shape)
                        .border(2.dp, tokens.ink, shape)
                        .clickable { onPeriodChange(p) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(p.label, fontSize = 11.sp, fontWeight = FontWeight.Black, color = tokens.ink, maxLines = 1)
                }
            }
        }

        // Hero KPI -> Historia
        NeoCard(bgColor = tokens.heroBg, onClick = { onNavigate(StatsRoute.History) }) {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ZJEDZONE • ${period.shortLabel.uppercase()}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.heroSubText
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("HISTORIA", fontSize = 10.sp, fontWeight = FontWeight.Black, color = tokens.accent)
                        Spacer(Modifier.width(3.dp))
                        Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = formatWeight(summary.totalGrams, useKg),
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${formatPacks(summary.totalPacks)} paczek • śr. ${formatWeightFloat(summary.avgGramsPerDay, useKg)}/dzień • ${summary.filteredEntries.size} wpisów",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accent
                )
            }
        }

        if (summary.filteredEntries.isEmpty()) {
            NeoCard(bgColor = tokens.surface) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Brak wpisów w tym okresie", fontSize = 16.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                    Text(
                        "Dodaj pierwszą paczkę w zakładce + Dodaj albo przełącz okres na Wszystko.",
                        fontSize = 13.sp,
                        color = tokens.mutedInk
                    )
                }
            }
            return@Column
        }

        // Top smak + Top marka
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val topF = summary.topFlavor
            val fBg = topF?.flavor?.colorHex?.toComposeColor() ?: Color(0xFFFE4E4B)
            val fInk = contrastingInk(fBg)
            NeoCard(
                modifier = Modifier.weight(1f),
                bgColor = fBg,
                onClick = { if (topF != null) onNavigate(StatsRoute.FlavorDetail(topF.flavor.id)) }
            ) {
                Column(Modifier.fillMaxWidth().height(112.dp).padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("TOP SMAK", fontSize = 10.sp, fontWeight = FontWeight.Black, color = fInk.copy(alpha = 0.85f))
                        Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = fInk, modifier = Modifier.size(15.dp))
                    }
                    Column {
                        Text(
                            text = topF?.flavor?.name ?: "—",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = fInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (topF != null) {
                            Text(
                                text = "${formatWeight(topF.grams, useKg)} (${formatPercent(topF.shareByGrams)})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = fInk.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            val topB = summary.topBrand
            val bBg = topB?.brand?.colorHex?.toComposeColor() ?: Color(0xFFFFD23F)
            val bInk = contrastingInk(bBg)
            NeoCard(
                modifier = Modifier.weight(1f),
                bgColor = bBg,
                onClick = { if (topB != null) onNavigate(StatsRoute.BrandDetail(topB.brand.id)) }
            ) {
                Column(Modifier.fillMaxWidth().height(112.dp).padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("TOP MARKA", fontSize = 10.sp, fontWeight = FontWeight.Black, color = bInk.copy(alpha = 0.85f))
                        Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = bInk, modifier = Modifier.size(15.dp))
                    }
                    Column {
                        Text(
                            text = topB?.brand?.name ?: "—",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = bInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (topB != null) {
                            Text(
                                text = "${formatPacks(topB.packs)} szt. (${formatPercent(topB.shareByGrams)})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = bInk.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }
        }

        // Paczka chipsów (warstwowy rozkład smaków) -> Ranking smaków
        NeoCard(bgColor = tokens.surface, onClick = { onNavigate(StatsRoute.FlavorRanking) }) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("ROZKŁAD SMAKÓW", fontSize = 12.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(14.dp))
                    }
                    // Przełącznik g / szt.
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.8.dp, tokens.ink, RoundedCornerShape(8.dp))
                            .background(tokens.surfaceMuted)
                            .clickable(onClick = onToggleUnit)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (usePacks) "szt." else "g",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = tokens.ink
                        )
                        Text(
                            text = "/ ${if (usePacks) "g" else "szt."}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.mutedInk
                        )
                    }
                }

                val slices = summary.flavorRanking.map {
                    BagSlice(
                        label = it.flavor.name,
                        value = if (usePacks) it.packs else it.grams.toFloat(),
                        color = it.flavor.colorHex.toComposeColor()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HybridChipBagCard(
                        slices = slices,
                        modifier = Modifier.width(106.dp).height(142.dp)
                    )
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        summary.flavorRanking.take(6).forEach { item ->
                            val share = if (usePacks) item.shareByPacks else item.shareByGrams
                            NeoPill(
                                text = "${item.flavor.name} ${formatPercent(share)}",
                                bgColor = item.flavor.colorHex.toComposeColor(),
                                onClick = { onNavigate(StatsRoute.FlavorDetail(item.flavor.id)) }
                            )
                        }
                    }
                }
            }
        }

        // Gramatura + Seria/Rytm
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val topW = summary.topWeight
            NeoCard(
                modifier = Modifier.weight(1f),
                bgColor = Color(0xFFFFEFC2),
                onClick = { onNavigate(StatsRoute.WeightsDetail) }
            ) {
                Column(Modifier.fillMaxWidth().height(104.dp).padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("GRAMATURA", fontSize = 10.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                        Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(14.dp))
                    }
                    Column {
                        Text(
                            text = if (topW != null) "${topW.gramsNominal} g" else "—",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = tokens.ink
                        )
                        Text(
                            text = "Całe: ${summary.wholePackCount} • ½: ${summary.halfPackCount}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.mutedInk
                        )
                    }
                }
            }

            NeoCard(
                modifier = Modifier.weight(1f),
                bgColor = Color(0xFF36C36F),
                onClick = { onNavigate(StatsRoute.ActivityDetail) }
            ) {
                Column(Modifier.fillMaxWidth().height(104.dp).padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("AKTYWNOŚĆ", fontSize = 10.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                        Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(14.dp))
                    }
                    Column {
                        val lastTxt = when (val d = summary.daysSinceLast) {
                            null -> "—"
                            0 -> "Dziś"
                            1 -> "Wczoraj"
                            else -> "$d dni temu"
                        }
                        Text(lastTxt, fontSize = 20.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                        Text(
                            text = "Seria: ${summary.currentStreakDays} d • Dni: ${summary.activeDays}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.ink.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Trend (7 dni lub 8 tygodni) -> TrendsDetail
        NeoCard(bgColor = tokens.surface, onClick = { onNavigate(StatsRoute.TrendsDetail) }) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (period == StatsPeriod.DAYS_7) "TREND DZIENNY (7 DNI)" else "TREND TYGODNIOWY (8 TYG.)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = tokens.ink
                    )
                    Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(15.dp))
                }
                NeoBarChart(
                    points = summary.recentTrend,
                    usePacks = usePacks,
                    useKg = useKg,
                    barColor = tokens.accent,
                    chartHeight = 104.dp
                )
            }
        }

        // Marki / sklepy compact -> BrandRanking
        NeoCard(bgColor = tokens.surface, onClick = { onNavigate(StatsRoute.BrandRanking) }) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("MARKI I SKLEPY", fontSize = 12.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                    Icon(Icons.Rounded.NorthEast, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(15.dp))
                }
                summary.storeShare.take(4).forEach { (store, grams) ->
                    val sh = if (summary.totalGrams > 0) grams.toFloat() / summary.totalGrams else 0f
                    val color = when {
                        store.contains("Biedronka", ignoreCase = true) -> Color(0xFFFE4E4B)
                        store.contains("Dino", ignoreCase = true) -> Color(0xFF0F766E)
                        else -> Color(0xFF40B9F5)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(store, fontSize = 12.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                            Text("${formatWeight(grams, useKg)} (${formatPercent(sh)})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = tokens.mutedInk)
                        }
                        NeoShareBar(share = sh, color = color, height = 11.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsHistoryView(
    entries: List<EntryEntity>,
    period: StatsPeriod,
    useKg: Boolean,
    flavorMap: Map<Long, FlavorEntity>,
    brandMap: Map<Long, BrandEntity>,
    onBack: () -> Unit,
    onToggleHalf: (EntryEntity) -> Unit,
    onEditDateTime: (EntryEntity) -> Unit,
    onRequestDelete: (EntryEntity) -> Unit
) {
    val tokens = LocalChrupTokens.current
    var search by remember { mutableStateOf("") }
    val dateFmt = remember { DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("pl-PL")) }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault()) }

    val filtered = remember(entries, search, flavorMap, brandMap) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) entries else entries.filter { e ->
            val f = flavorMap[e.flavorId]?.name.orEmpty().lowercase()
            val b = brandMap[e.brandId]?.name.orEmpty().lowercase()
            val s = brandMap[e.brandId]?.storeBadge.orEmpty().lowercase()
            f.contains(q) || b.contains(q) || s.contains(q) || "${e.packGrams}".contains(q)
        }
    }

    val grouped = remember(filtered) {
        filtered.groupBy { Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate() }
            .entries.sortedByDescending { it.key }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            NeoBackHeader(
                title = "Historia wpisów",
                subtitle = "${filtered.size} z ${entries.size} • ${period.shortLabel}",
                onBack = onBack
            )
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Szukaj smaku, marki, sklepu lub gramatury") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
            )
        }
        grouped.forEach { (date, list) ->
            item(key = "hdr_$date") {
                val label = when (date) {
                    LocalDate.now() -> "Dzisiaj"
                    LocalDate.now().minusDays(1) -> "Wczoraj"
                    else -> date.format(dateFmt)
                }
                Text(
                    text = "$label (${formatWeight(list.sumOf { it.effectiveGrams }, useKg)})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = tokens.mutedInk,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(list, key = { it.id }) { e ->
                EntryRowCard(
                    entry = e,
                    flavor = flavorMap[e.flavorId],
                    brand = brandMap[e.brandId],
                    useKg = useKg,
                    timeText = timeFmt.format(Instant.ofEpochMilli(e.timestamp)),
                    onToggleHalf = { onToggleHalf(e) },
                    onEditDateTime = { onEditDateTime(e) },
                    onDelete = { onRequestDelete(e) }
                )
            }
        }
    }
}

@Composable
private fun EntryRowCard(
    entry: EntryEntity,
    flavor: FlavorEntity?,
    brand: BrandEntity?,
    useKg: Boolean,
    timeText: String,
    onToggleHalf: () -> Unit,
    onEditDateTime: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalChrupTokens.current
    val fColor = flavor?.colorHex?.toComposeColor() ?: Color(0xFFE5E7EB)
    NeoCard(bgColor = tokens.surface, shadowOffset = 2.dp, radius = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(2.dp, tokens.ink, RoundedCornerShape(10.dp))
            ) {
                FlavorImage(imageKey = flavor?.imageKey, fallbackColor = fColor, fallbackLabel = flavor?.name ?: "?")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(flavor?.name ?: "Usunięty smak", fontSize = 14.sp, fontWeight = FontWeight.Black, color = tokens.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${brand?.name ?: "Bez marki"} • ${formatWeight(entry.effectiveGrams, useKg)} • $timeText",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.mutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Edycja daty i godziny
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(tokens.surfaceMuted)
                    .border(1.6.dp, tokens.ink, CircleShape)
                    .clickable(onClick = onEditDateTime),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = "Zmień datę i godzinę", tint = tokens.ink, modifier = Modifier.size(15.dp))
            }
            // Klikalna pigułka ½ / 1
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (entry.isHalfPack) Color(0xFFFB841B) else tokens.surfaceMuted, RoundedCornerShape(8.dp))
                    .border(1.8.dp, tokens.ink, RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleHalf)
                    .padding(horizontal = 7.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (entry.isHalfPack) "½" else "1×",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = tokens.ink
                )
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFE4E4))
                    .border(1.6.dp, tokens.ink, CircleShape)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = "Usuń", tint = Color(0xFFC92E2F), modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun StatsFlavorRankingView(
    summary: StatsSummary,
    usePacks: Boolean,
    useKg: Boolean,
    onBack: () -> Unit,
    onOpenFlavor: (Long) -> Unit
) {
    val tokens = LocalChrupTokens.current
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            NeoBackHeader(
                title = "Ranking smaków",
                subtitle = "${summary.flavorRanking.size} smaków • ${summary.period.shortLabel}",
                onBack = onBack
            )
        }
        items(summary.flavorRanking, key = { it.flavor.id }) { item ->
            val share = if (usePacks) item.shareByPacks else item.shareByGrams
            val bg = item.flavor.colorHex.toComposeColor()
            NeoCard(bgColor = tokens.surface, shadowOffset = 3.dp, onClick = { onOpenFlavor(item.flavor.id) }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 64.dp, height = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(2.dp, tokens.ink, RoundedCornerShape(8.dp))
                    ) {
                        FlavorImage(imageKey = item.flavor.imageKey, fallbackColor = bg, fallbackLabel = item.flavor.name)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.flavor.name, fontSize = 14.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                            Text(formatPercent(share), fontSize = 13.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                        }
                        NeoShareBar(share = share, color = bg, height = 10.dp)
                        Text(
                            "${formatWeight(item.grams, useKg)} • ${formatPacks(item.packs)} paczek • ${item.count} wpisów",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.mutedInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsBrandRankingView(
    summary: StatsSummary,
    useKg: Boolean,
    onBack: () -> Unit,
    onOpenBrand: (Long) -> Unit
) {
    val tokens = LocalChrupTokens.current
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            NeoBackHeader(
                title = "Ranking marek i sklepów",
                subtitle = "${summary.brandRanking.size} marek • ${summary.period.shortLabel}",
                onBack = onBack
            )
        }
        items(summary.brandRanking, key = { it.brand.id }) { item ->
            val bg = item.brand.colorHex.toComposeColor()
            NeoCard(bgColor = tokens.surface, shadowOffset = 3.dp, onClick = { onOpenBrand(item.brand.id) }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 72.dp, height = 46.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(bg)
                            .border(2.dp, tokens.ink, RoundedCornerShape(8.dp))
                            .padding(2.dp)
                    ) {
                        BrandLogoImage(item.brand.logoKey, item.brand.name, bg)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                modifier = Modifier.weight(1f).padding(end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    item.brand.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    color = tokens.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (!item.brand.storeBadge.isNullOrBlank()) {
                                    NeoPill(text = item.brand.storeBadge, bgColor = Color(0xFF1A1A1A), textColor = Color.White)
                                }
                            }
                            Text(formatPercent(item.shareByGrams), fontSize = 13.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                        }
                        NeoShareBar(share = item.shareByGrams, color = bg, height = 10.dp)
                        Text(
                            "${formatWeight(item.grams, useKg)} • ${formatPacks(item.packs)} paczek",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.mutedInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsWeightsDetailView(summary: StatsSummary, useKg: Boolean, onBack: () -> Unit) {
    val tokens = LocalChrupTokens.current
    val totalCount = summary.filteredEntries.size.coerceAtLeast(1)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NeoBackHeader(title = "Rozkład gramatur", subtitle = summary.period.shortLabel, onBack = onBack)

        NeoCard(bgColor = Color(0xFFFFEFC2)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("CAŁE PACZKI", fontSize = 10.sp, fontWeight = FontWeight.Black, color = tokens.mutedInk)
                    Text("${summary.wholePackCount}", fontSize = 26.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("PÓŁ PACZKI (½)", fontSize = 10.sp, fontWeight = FontWeight.Black, color = tokens.mutedInk)
                    Text("${summary.halfPackCount}", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Color(0xFFFB841B))
                }
            }
        }

        summary.weightRanking.forEach { w ->
            val sh = w.totalEntries.toFloat() / totalCount.toFloat()
            NeoCard(bgColor = tokens.surface, shadowOffset = 3.dp) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${w.gramsNominal} g", fontSize = 18.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                        Text("${w.totalEntries} wpisów (${formatPercent(sh)})", fontSize = 12.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                    }
                    NeoShareBar(share = sh, color = Color(0xFFFB841B), height = 12.dp)
                    Text(
                        "Całe: ${w.wholeCount} • Pół: ${w.halfCount} • Łącznie ${formatWeight(w.totalGrams, useKg)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.mutedInk
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsActivityDetailView(summary: StatsSummary, usePacks: Boolean, useKg: Boolean, onBack: () -> Unit) {
    val tokens = LocalChrupTokens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NeoBackHeader(title = "Aktywność i rytm", subtitle = "Ostatnie 12 tygodni", onBack = onBack)

        NeoCard(bgColor = tokens.surface) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("MAPA DNI (12 TYGODNI)", fontSize = 12.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                NeoHeatmap12Weeks(summary.heatmap12Weeks)
            }
        }

        NeoCard(bgColor = tokens.surface) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("DNI TYGODNIA (${summary.period.shortLabel.uppercase()})", fontSize = 12.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                NeoBarChart(
                    points = summary.weekdayStats,
                    usePacks = usePacks,
                    useKg = useKg,
                    barColor = Color(0xFF36C36F),
                    chartHeight = 115.dp
                )
            }
        }
    }
}

@Composable
private fun StatsTrendsDetailView(summary: StatsSummary, usePacks: Boolean, useKg: Boolean, onBack: () -> Unit) {
    val tokens = LocalChrupTokens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NeoBackHeader(title = "Trendy w czasie", subtitle = "Tygodnie i miesiące", onBack = onBack)

        NeoCard(bgColor = tokens.surface) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("OSTATNIE 8 TYGODNI", fontSize = 12.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                NeoBarChart(
                    points = summary.recentTrend,
                    usePacks = usePacks,
                    useKg = useKg,
                    barColor = tokens.accent,
                    chartHeight = 130.dp
                )
            }
        }

        NeoCard(bgColor = tokens.surface) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("OSTATNIE 6 MIESIĘCY", fontSize = 12.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                NeoBarChart(
                    points = summary.monthlyTrend,
                    usePacks = usePacks,
                    useKg = useKg,
                    barColor = Color(0xFF40B9F5),
                    chartHeight = 130.dp,
                    showSubLabels = true
                )
            }
        }
    }
}

@Composable
private fun StatsFlavorDetailView(
    flavor: FlavorEntity,
    entries: List<EntryEntity>,
    period: StatsPeriod,
    useKg: Boolean,
    brandMap: Map<Long, BrandEntity>,
    onBack: () -> Unit,
    onToggleHalf: (EntryEntity) -> Unit,
    onEditDateTime: (EntryEntity) -> Unit,
    onRequestDelete: (EntryEntity) -> Unit
) {
    val tokens = LocalChrupTokens.current
    val bg = flavor.colorHex.toComposeColor()
    val totalG = entries.sumOf { it.effectiveGrams }
    val totalP = entries.sumOf { it.packsCount.toDouble() }.toFloat()
    val byBrand = entries.groupBy { it.brandId }
        .map { (id, list) -> (brandMap[id]?.name ?: "Bez marki") to list.sumOf { it.effectiveGrams } }
        .sortedByDescending { it.second }
    val timeFmt = remember { DateTimeFormatter.ofPattern("d.MM HH:mm").withZone(ZoneId.systemDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            NeoBackHeader(title = flavor.name, subtitle = period.shortLabel, onBack = onBack)
            NeoCard(bgColor = bg) {
                Column(Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth().height(126.dp)) {
                        FlavorImage(flavor.imageKey, bg, fallbackLabel = flavor.name)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("ZJEDZONE", fontSize = 10.sp, fontWeight = FontWeight.Black, color = contrastingInk(bg))
                            Text(formatWeight(totalG, useKg), fontSize = 24.sp, fontWeight = FontWeight.Black, color = contrastingInk(bg))
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("PACZEK", fontSize = 10.sp, fontWeight = FontWeight.Black, color = contrastingInk(bg))
                            Text(formatPacks(totalP), fontSize = 24.sp, fontWeight = FontWeight.Black, color = contrastingInk(bg))
                        }
                    }
                }
            }
        }
        if (byBrand.isNotEmpty()) {
            item {
                NeoCard(bgColor = tokens.surface) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("WG MAREK", fontSize = 12.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                        byBrand.forEach { (bName, g) ->
                            val sh = if (totalG > 0) g.toFloat() / totalG else 0f
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(bName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tokens.ink)
                                    Text("${formatWeight(g, useKg)} (${formatPercent(sh)})", fontSize = 11.sp, fontWeight = FontWeight.Black, color = tokens.mutedInk)
                                }
                                NeoShareBar(share = sh, color = bg, height = 10.dp)
                            }
                        }
                    }
                }
            }
        }
        item {
            Text("WPISY (${entries.size})", fontSize = 12.sp, fontWeight = FontWeight.Black, color = tokens.mutedInk)
        }
        items(entries, key = { it.id }) { e ->
            EntryRowCard(
                entry = e,
                flavor = flavor,
                brand = brandMap[e.brandId],
                useKg = useKg,
                timeText = timeFmt.format(Instant.ofEpochMilli(e.timestamp)),
                onToggleHalf = { onToggleHalf(e) },
                onEditDateTime = { onEditDateTime(e) },
                onDelete = { onRequestDelete(e) }
            )
        }
    }
}

@Composable
private fun StatsBrandDetailView(
    brand: BrandEntity,
    entries: List<EntryEntity>,
    period: StatsPeriod,
    useKg: Boolean,
    flavorMap: Map<Long, FlavorEntity>,
    onBack: () -> Unit,
    onToggleHalf: (EntryEntity) -> Unit,
    onEditDateTime: (EntryEntity) -> Unit,
    onRequestDelete: (EntryEntity) -> Unit
) {
    val tokens = LocalChrupTokens.current
    val bg = brand.colorHex.toComposeColor()
    val ink = contrastingInk(bg)
    val totalG = entries.sumOf { it.effectiveGrams }
    val totalP = entries.sumOf { it.packsCount.toDouble() }.toFloat()
    val byFlavor = entries.groupBy { it.flavorId }
        .map { (id, list) -> flavorMap[id] to list.sumOf { it.effectiveGrams } }
        .sortedByDescending { it.second }
    val timeFmt = remember { DateTimeFormatter.ofPattern("d.MM HH:mm").withZone(ZoneId.systemDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            NeoBackHeader(title = brand.name, subtitle = brand.storeBadge ?: period.shortLabel, onBack = onBack)
            NeoCard(bgColor = bg) {
                Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(76.dp)) {
                        BrandLogoImage(brand.logoKey, brand.name, bg)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("ZJEDZONE", fontSize = 10.sp, fontWeight = FontWeight.Black, color = ink)
                            Text(formatWeight(totalG, useKg), fontSize = 24.sp, fontWeight = FontWeight.Black, color = ink)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("PACZEK", fontSize = 10.sp, fontWeight = FontWeight.Black, color = ink)
                            Text(formatPacks(totalP), fontSize = 24.sp, fontWeight = FontWeight.Black, color = ink)
                        }
                    }
                }
            }
        }
        if (byFlavor.isNotEmpty()) {
            item {
                NeoCard(bgColor = tokens.surface) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("WG SMAKÓW", fontSize = 12.sp, fontWeight = FontWeight.Black, color = tokens.ink)
                        byFlavor.forEach { (fl, g) ->
                            val sh = if (totalG > 0) g.toFloat() / totalG else 0f
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(fl?.name ?: "Usunięty", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tokens.ink)
                                    Text("${formatWeight(g, useKg)} (${formatPercent(sh)})", fontSize = 11.sp, fontWeight = FontWeight.Black, color = tokens.mutedInk)
                                }
                                NeoShareBar(share = sh, color = fl?.colorHex?.toComposeColor() ?: Color(0xFF40B9F5), height = 10.dp)
                            }
                        }
                    }
                }
            }
        }
        item {
            Text("WPISY (${entries.size})", fontSize = 12.sp, fontWeight = FontWeight.Black, color = tokens.mutedInk)
        }
        items(entries, key = { it.id }) { e ->
            EntryRowCard(
                entry = e,
                flavor = flavorMap[e.flavorId],
                brand = brand,
                useKg = useKg,
                timeText = timeFmt.format(Instant.ofEpochMilli(e.timestamp)),
                onToggleHalf = { onToggleHalf(e) },
                onEditDateTime = { onEditDateTime(e) },
                onDelete = { onRequestDelete(e) }
            )
        }
    }
}
