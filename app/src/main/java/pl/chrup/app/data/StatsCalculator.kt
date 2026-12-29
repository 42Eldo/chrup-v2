package pl.chrup.app.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

enum class StatsPeriod(val label: String, val shortLabel: String) {
    DAYS_7("7 dni", "7 dni"),
    DAYS_30("30 dni", "30 dni"),
    YEAR("Rok", "365 dni"),
    ALL("Wszystko", "Cała historia")
}

data class FlavorStatItem(
    val flavor: FlavorEntity,
    val grams: Int,
    val packs: Float,
    val count: Int,
    val shareByGrams: Float,
    val shareByPacks: Float
)

data class BrandStatItem(
    val brand: BrandEntity,
    val grams: Int,
    val packs: Float,
    val count: Int,
    val shareByGrams: Float
)

data class WeightStatItem(
    val gramsNominal: Int,
    val totalEntries: Int,
    val wholeCount: Int,
    val halfCount: Int,
    val totalPacks: Float,
    val totalGrams: Int
)

data class BarPoint(
    val label: String,
    val subLabel: String = "",
    val grams: Int,
    val packs: Float
)

data class HeatmapDay(
    val date: LocalDate,
    val grams: Int,
    val packs: Float
)

data class StatsSummary(
    val period: StatsPeriod,
    val filteredEntries: List<EntryEntity>,
    val totalGrams: Int,
    val totalPacks: Float,
    val avgGramsPerDay: Float,
    val activeDays: Int,
    val daysSinceLast: Int?,
    val currentStreakDays: Int,
    val wholePackCount: Int,
    val halfPackCount: Int,
    val topFlavor: FlavorStatItem?,
    val topBrand: BrandStatItem?,
    val topWeight: WeightStatItem?,
    val flavorRanking: List<FlavorStatItem>,
    val brandRanking: List<BrandStatItem>,
    val weightRanking: List<WeightStatItem>,
    val storeShare: List<Pair<String, Int>>,
    val recentTrend: List<BarPoint>,
    val monthlyTrend: List<BarPoint>,
    val weekdayStats: List<BarPoint>,
    val heatmap12Weeks: List<HeatmapDay>
)

object StatsCalculator {
    private val zone: ZoneId get() = ZoneId.systemDefault()

    fun compute(
        period: StatsPeriod,
        allEntries: List<EntryEntity>,
        allFlavors: List<FlavorEntity>,
        allBrands: List<BrandEntity>
    ): StatsSummary {
        val today = LocalDate.now(zone)
        val cutoffMillis = when (period) {
            StatsPeriod.DAYS_7 -> today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()
            StatsPeriod.DAYS_30 -> today.minusDays(29).atStartOfDay(zone).toInstant().toEpochMilli()
            StatsPeriod.YEAR -> today.minusDays(364).atStartOfDay(zone).toInstant().toEpochMilli()
            StatsPeriod.ALL -> Long.MIN_VALUE
        }

        val entries = allEntries.filter { it.timestamp >= cutoffMillis }
        val flavorMap = allFlavors.associateBy { it.id }
        val brandMap = allBrands.associateBy { it.id }

        val totalGrams = entries.sumOf { it.effectiveGrams }
        val totalPacks = entries.sumOf { it.packsCount.toDouble() }.toFloat()

        val entryDates = entries.map {
            Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate()
        }
        val activeDaysSet = entryDates.toSet()

        val spanDays = when (period) {
            StatsPeriod.DAYS_7 -> 7
            StatsPeriod.DAYS_30 -> 30
            StatsPeriod.YEAR -> 365
            StatsPeriod.ALL -> {
                val minDate = entryDates.minOrNull()
                if (minDate == null) 1 else (ChronoUnit.DAYS.between(minDate, today).toInt() + 1).coerceAtLeast(1)
            }
        }
        val avgGramsPerDay = if (entries.isEmpty()) 0f else totalGrams.toFloat() / spanDays.toFloat()

        // Streak & days since last (calculated across ALL entries so streak stays realistic)
        val allDates = allEntries.map {
            Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate()
        }.toSet()
        val lastDate = allDates.maxOrNull()
        val daysSinceLast = lastDate?.let { ChronoUnit.DAYS.between(it, today).toInt().coerceAtLeast(0) }

        var streak = 0
        var cursor = if (today in allDates) today else today.minusDays(1)
        while (cursor in allDates) {
            streak++
            cursor = cursor.minusDays(1)
        }

        val wholeCount = entries.count { !it.isHalfPack }
        val halfCount = entries.count { it.isHalfPack }

        val flavorRaw = flavors.mapNotNull { flavor ->
                    val list = entriesByFlavor[flavor.id].orEmpty()
                    if (list.isEmpty()) null
                    else Triple(flavor, list.sumOf { it.grams }, list.sumOf { it.packs.toDouble() }.toFloat())
                }
                val gramShares = largestRemainderShares(flavorRaw.map { it.second.toDouble() }, totalGrams.toDouble())
                val packShares = largestRemainderShares(flavorRaw.map { it.third.toDouble() }, totalPacks.toDouble())
                val flavorRanking = flavorRaw.mapIndexed { idx, (flavor, g, p) ->
                    val count = entriesByFlavor[flavor.id].orEmpty().size
                    FlavorStatItem(
                        flavor = flavor,
                        grams = g,
                        packs = p,
                        count = count,
                        shareByGrams = gramShares.getOrElse(idx) { 0f },
                        shareByPacks = packShares.getOrElse(idx) { 0f }
                    )
                }.sortedByDescending { it.grams }

                val brandRaw = brands.mapNotNull { brand ->
                    val list = entriesByBrand[brand.id].orEmpty()
                    if (list.isEmpty()) null
                    else Triple(brand, list.sumOf { it.grams }, list.sumOf { it.packs.toDouble() }.toFloat())
                }
                val brandGramShares = largestRemainderShares(brandRaw.map { it.second.toDouble() }, totalGrams.toDouble())
                val brandRanking = brandRaw.mapIndexed { idx, (brand, g, p) ->
                    val count = entriesByBrand[brand.id].orEmpty().size
                    BrandStatItem(
                        brand = brand,
                        grams = g,
                        packs = p,
                        count = count,
                        shareByGrams = brandGramShares.getOrElse(idx) { 0f }
                    )
                }.sortedByDescending { it.grams }
                val _unused_brand_marker = entries
            .groupBy { it.brandId }
            .mapNotNull { (bId, list) ->
                val br = brandMap[bId] ?: return@mapNotNull null
                val g = list.sumOf { it.effectiveGrams }
                val p = list.sumOf { it.packsCount.toDouble() }.toFloat()
                BrandStatItem(
                    brand = br,
                    grams = g,
                    packs = p,
                    count = list.size,
                    shareByGrams = if (totalGrams > 0) g.toFloat() / totalGrams else 0f
                )
            }
            .sortedByDescending { it.grams }

        val weightRanking = entries
            .groupBy { it.packGrams }
            .map { (gNom, list) ->
                WeightStatItem(
                    gramsNominal = gNom,
                    totalEntries = list.size,
                    wholeCount = list.count { !it.isHalfPack },
                    halfCount = list.count { it.isHalfPack },
                    totalPacks = list.sumOf { it.packsCount.toDouble() }.toFloat(),
                    totalGrams = list.sumOf { it.effectiveGrams }
                )
            }
            .sortedByDescending { it.totalEntries }

        val storeShare = entries
            .groupBy {
                val badge = brandMap[it.brandId]?.storeBadge?.trim()
                if (badge.isNullOrEmpty()) "Markowe / inne" else badge
            }
            .map { (store, list) -> store to list.sumOf { it.effectiveGrams } }
            .sortedByDescending { it.second }

        // Recent trend: daily for 7d, weekly (8 weeks) otherwise
        val byDate = entries.groupBy {
            Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate()
        }
        val recentTrend = if (period == StatsPeriod.DAYS_7) {
            (6 downTo 0).map { offset ->
                val d = today.minusDays(offset.toLong())
                val list = byDate[d].orEmpty()
                BarPoint(
                    label = shortDayLabel(d.dayOfWeek),
                    subLabel = "${d.dayOfMonth}.${d.monthValue}",
                    grams = list.sumOf { it.effectiveGrams },
                    packs = list.sumOf { it.packsCount.toDouble() }.toFloat()
                )
            }
        } else {
            val currentMonday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val allByDate = allEntries.groupBy {
                Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate()
            }
            (7 downTo 0).map { weeksBack ->
                val start = currentMonday.minusWeeks(weeksBack.toLong())
                val end = start.plusDays(6)
                val list = (0..6).flatMap { d -> allByDate[start.plusDays(d.toLong())].orEmpty() }
                BarPoint(
                    label = "${start.dayOfMonth}.${start.monthValue}",
                    subLabel = "${end.dayOfMonth}.${end.monthValue}",
                    grams = list.sumOf { it.effectiveGrams },
                    packs = list.sumOf { it.packsCount.toDouble() }.toFloat()
                )
            }
        }

        // Last 6 months trend (across ALL entries so user always sees multi-month view)
        val curYm = YearMonth.now(zone)
        val byYm = allEntries.groupBy {
            YearMonth.from(Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate())
        }
        val monthlyTrend = (5 downTo 0).map { mBack ->
            val ym = curYm.minusMonths(mBack.toLong())
            val list = byYm[ym].orEmpty()
            BarPoint(
                label = shortMonthLabel(ym.monthValue),
                subLabel = ym.year.toString().takeLast(2),
                grams = list.sumOf { it.effectiveGrams },
                packs = list.sumOf { it.packsCount.toDouble() }.toFloat()
            )
        }

        // Weekday distribution
        val byDow = entries.groupBy {
            Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate().dayOfWeek
        }
        val weekdayStats = DayOfWeek.entries.map { dow ->
            val list = byDow[dow].orEmpty()
            BarPoint(
                label = shortDayLabel(dow),
                grams = list.sumOf { it.effectiveGrams },
                packs = list.sumOf { it.packsCount.toDouble() }.toFloat()
            )
        }

        // 12-week heatmap ending on current Sunday (aligned Pn-Nd)
        val allByDate = allEntries.groupBy {
            Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate()
        }
        val startHeat = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(11)
        val heatmap = (0 until 84).map { idx ->
            val d = startHeat.plusDays(idx.toLong())
            val list = allByDate[d].orEmpty()
            HeatmapDay(
                date = d,
                grams = list.sumOf { it.effectiveGrams },
                packs = list.sumOf { it.packsCount.toDouble() }.toFloat()
            )
        }

        return StatsSummary(
            period = period,
            filteredEntries = entries,
            totalGrams = totalGrams,
            totalPacks = totalPacks,
            avgGramsPerDay = avgGramsPerDay,
            activeDays = activeDaysSet.size,
            daysSinceLast = daysSinceLast,
            currentStreakDays = streak,
            wholePackCount = wholeCount,
            halfPackCount = halfCount,
            topFlavor = flavorRanking.firstOrNull(),
            topBrand = brandRanking.firstOrNull(),
            topWeight = weightRanking.firstOrNull(),
            flavorRanking = flavorRanking,
            brandRanking = brandRanking,
            weightRanking = weightRanking,
            storeShare = storeShare,
            recentTrend = recentTrend,
            monthlyTrend = monthlyTrend,
            weekdayStats = weekdayStats,
            heatmap12Weeks = heatmap
        )
    }

    private fun shortDayLabel(dow: DayOfWeek): String = when (dow) {
        DayOfWeek.MONDAY -> "Pn"
        DayOfWeek.TUESDAY -> "Wt"
        DayOfWeek.WEDNESDAY -> "Śr"
        DayOfWeek.THURSDAY -> "Cz"
        DayOfWeek.FRIDAY -> "Pt"
        DayOfWeek.SATURDAY -> "Sb"
        DayOfWeek.SUNDAY -> "Nd"
    }

    private fun shortMonthLabel(m: Int): String = when (m) {
        1 -> "Sty"; 2 -> "Lut"; 3 -> "Mar"; 4 -> "Kwi"
        5 -> "Maj"; 6 -> "Cze"; 7 -> "Lip"; 8 -> "Sie"
        9 -> "Wrz"; 10 -> "Paź"; 11 -> "Lis"; else -> "Gru"
    }
}

private fun largestRemainderShares(values: List<Double>, total: Double): List<Float> {
    if (values.isEmpty() || total <= 0.0) return List(values.size) { 0f }
    val exact = values.map { (it / total) * 100.0 }
    val floors = exact.map { kotlin.math.floor(it).toInt() }
    var remainder = 100 - floors.sum()
    val order = exact.indices.sortedByDescending { exact[it] - floors[it] }
    val result = floors.toMutableList()
    var idx = 0
    while (remainder > 0 && order.isNotEmpty()) {
        val target = order[idx % order.size]
        result[target] += 1
        remainder -= 1
        idx += 1
    }
    return result.map { it / 100f }
}
