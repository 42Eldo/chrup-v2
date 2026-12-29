package pl.chrup.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ImportResult(val flavors: Int, val weights: Int, val brands: Int, val entries: Int)

object BackupManager {
    private val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        .withZone(ZoneId.systemDefault())

    suspend fun buildCsv(db: ChrupDatabase): String = withContext(Dispatchers.IO) {
        val dao = db.dao()
        val flavors = dao.getAllFlavorsOnce().associateBy { it.id }
        val brands = dao.getAllBrandsOnce().associateBy { it.id }
        val entries = dao.getAllEntriesOnce()

        val sb = StringBuilder()
        sb.append('\uFEFF') // BOM dla poprawnego otwierania polskich znaków w Excelu
        sb.appendLine("id;data;smak;marka;sklep;gramatura_opakowania_g;czy_pol_paczki;gramy_zjedzone;paczki")
        entries.forEach { e ->
            val flavorName = flavors[e.flavorId]?.name ?: "Usunięty"
            val brand = brands[e.brandId]
            val brandName = brand?.name ?: "Usunięta"
            val store = brand?.storeBadge.orEmpty()
            val half = if (e.isHalfPack) "TAK" else "NIE"
            val packsStr = String.format(Locale.forLanguageTag("pl-PL"), "%.1f", e.packsCount)
            sb.appendLine(
                listOf(
                    e.id.toString(),
                    csvEscape(dateFmt.format(Instant.ofEpochMilli(e.timestamp))),
                    csvEscape(flavorName),
                    csvEscape(brandName),
                    csvEscape(store),
                    e.packGrams.toString(),
                    half,
                    e.effectiveGrams.toString(),
                    packsStr
                ).joinToString(";")
            )
        }
        sb.toString()
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace('\n', ' ').replace('\r', ' ')
        return if (clean.contains(';') || clean.contains('"')) {
            "\"" + clean.replace("\"", "\"\"") + "\""
        } else clean
    }

    suspend fun buildJsonBackup(db: ChrupDatabase): String = withContext(Dispatchers.IO) {
        val dao = db.dao()
        val root = JSONObject()
        root.put("app", "CHRUP")
        root.put("schemaVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val fArr = JSONArray()
        dao.getAllFlavorsOnce().forEach { f ->
            fArr.put(JSONObject().apply {
                put("id", f.id)
                put("name", f.name)
                put("colorHex", f.colorHex)
                put("imageKey", f.imageKey ?: JSONObject.NULL)
                put("isPinned", f.isPinned)
                put("isArchived", f.isArchived)
            })
        }
        root.put("flavors", fArr)

        val wArr = JSONArray()
        dao.getAllWeightsOnce().forEach { w ->
            wArr.put(JSONObject().apply {
                put("id", w.id)
                put("grams", w.grams)
                put("isPinned", w.isPinned)
            })
        }
        root.put("weights", wArr)

        val bArr = JSONArray()
        dao.getAllBrandsOnce().forEach { b ->
            bArr.put(JSONObject().apply {
                put("id", b.id)
                put("name", b.name)
                put("colorHex", b.colorHex)
                put("logoKey", b.logoKey ?: JSONObject.NULL)
                put("storeBadge", b.storeBadge ?: JSONObject.NULL)
                put("isPinned", b.isPinned)
                put("isArchived", b.isArchived)
            })
        }
        root.put("brands", bArr)

        val eArr = JSONArray()
        dao.getAllEntriesOnce().forEach { e ->
            eArr.put(JSONObject().apply {
                put("timestamp", e.timestamp)
                put("flavorId", e.flavorId)
                put("brandId", e.brandId)
                put("packGrams", e.packGrams)
                put("isHalfPack", e.isHalfPack)
                put("effectiveGrams", e.effectiveGrams)
                put("packsCount", e.packsCount.toDouble())
            })
        }
        root.put("entries", eArr)
        root.toString(2)
    }

    suspend fun importJsonBackup(
        db: ChrupDatabase,
        rawJson: String,
        replaceExisting: Boolean
    ): ImportResult = withContext(Dispatchers.IO) {
        val root = JSONObject(rawJson)
        val fArr = root.optJSONArray("flavors") ?: JSONArray()
        val wArr = root.optJSONArray("weights") ?: JSONArray()
        val bArr = root.optJSONArray("brands") ?: JSONArray()
        val eArr = root.optJSONArray("entries") ?: JSONArray()

        var addedFlavors = 0
        var addedWeights = 0
        var addedBrands = 0
        var addedEntries = 0

        db.withTransaction {
            val dao = db.dao()
            if (replaceExisting) {
                dao.clearAllEntries()
                dao.clearAllFlavors()
                dao.clearAllWeights()
                dao.clearAllBrands()
            }

            val existingFlavors = if (replaceExisting) emptyList() else dao.getAllFlavorsOnce()
            val flavorIdMap = mutableMapOf<Long, Long>()
            for (i in 0 until fArr.length()) {
                val obj = fArr.getJSONObject(i)
                val oldId = obj.optLong("id", -1L)
                val name = obj.optString("name").trim()
                if (name.isEmpty()) continue
                val colorHex = obj.optString("colorHex", "#FED001")
                val imageKey = if (obj.isNull("imageKey")) null else obj.optString("imageKey").ifBlank { null }
                val safeImageKey = imageKey?.takeIf {
                    it.startsWith("res_") || File(it).exists()
                }
                val isPinned = obj.optBoolean("isPinned", true)
                val isArchived = obj.optBoolean("isArchived", false)

                val match = existingFlavors.find { it.name.equals(name, ignoreCase = true) }
                val newId = if (match != null) {
                    match.id
                } else {
                    addedFlavors++
                    dao.insertFlavor(
                        FlavorEntity(
                            name = name,
                            colorHex = colorHex,
                            imageKey = safeImageKey,
                            isPinned = isPinned,
                            isArchived = isArchived
                        )
                    )
                }
                if (oldId >= 0) flavorIdMap[oldId] = newId
            }

            val existingWeights = if (replaceExisting) emptyList() else dao.getAllWeightsOnce()
            for (i in 0 until wArr.length()) {
                val obj = wArr.getJSONObject(i)
                val grams = obj.optInt("grams", 0)
                if (grams <= 0) continue
                val isPinned = obj.optBoolean("isPinned", true)
                if (existingWeights.none { it.grams == grams }) {
                    dao.insertWeight(WeightEntity(grams = grams, isPinned = isPinned))
                    addedWeights++
                }
            }

            val existingBrands = if (replaceExisting) emptyList() else dao.getAllBrandsOnce()
            val brandIdMap = mutableMapOf<Long, Long>()
            for (i in 0 until bArr.length()) {
                val obj = bArr.getJSONObject(i)
                val oldId = obj.optLong("id", -1L)
                val name = obj.optString("name").trim()
                if (name.isEmpty()) continue
                val colorHex = obj.optString("colorHex", "#E5E7EB")
                val logoKey = if (obj.isNull("logoKey")) null else obj.optString("logoKey").ifBlank { null }
                val safeLogoKey = logoKey?.takeIf {
                    it.startsWith("logo_") || File(it).exists()
                }
                val storeBadge = if (obj.isNull("storeBadge")) null else obj.optString("storeBadge").ifBlank { null }
                val isPinned = obj.optBoolean("isPinned", true)
                val isArchived = obj.optBoolean("isArchived", false)

                val match = existingBrands.find { it.name.equals(name, ignoreCase = true) }
                val newId = if (match != null) {
                    match.id
                } else {
                    addedBrands++
                    dao.insertBrand(
                        BrandEntity(
                            name = name,
                            colorHex = colorHex,
                            logoKey = safeLogoKey,
                            storeBadge = storeBadge,
                            isPinned = isPinned,
                            isArchived = isArchived
                        )
                    )
                }
                if (oldId >= 0) brandIdMap[oldId] = newId
            }

            val fallbackFlavorId = flavorIdMap.values.firstOrNull() ?: dao.getAllFlavorsOnce().firstOrNull()?.id
            val fallbackBrandId = brandIdMap.values.firstOrNull() ?: dao.getAllBrandsOnce().firstOrNull()?.id

            val existingSignatures = if (replaceExisting) emptySet() else {
                dao.getAllEntriesOnce().map { "${it.timestamp}_${it.effectiveGrams}_${it.flavorId}" }.toSet()
            }

            for (i in 0 until eArr.length()) {
                val obj = eArr.getJSONObject(i)
                val ts = obj.optLong("timestamp", System.currentTimeMillis())
                val fId = flavorIdMap[obj.optLong("flavorId")] ?: fallbackFlavorId ?: continue
                val bId = brandIdMap[obj.optLong("brandId")] ?: fallbackBrandId ?: continue
                val packGrams = obj.optInt("packGrams", 130).coerceAtLeast(1)
                val isHalf = obj.optBoolean("isHalfPack", false)
                val effGrams = obj.optInt("effectiveGrams", if (isHalf) (packGrams / 2).coerceAtLeast(1) else packGrams)
                val packsCount = obj.optDouble("packsCount", if (isHalf) 0.5 else 1.0).toFloat()

                val sig = "${ts}_${effGrams}_${fId}"
                if (sig !in existingSignatures) {
                    dao.insertEntry(
                        EntryEntity(
                            timestamp = ts,
                            flavorId = fId,
                            brandId = bId,
                            packGrams = packGrams,
                            isHalfPack = isHalf,
                            effectiveGrams = effGrams,
                            packsCount = packsCount
                        )
                    )
                    addedEntries++
                }
            }
        }
        ImportResult(addedFlavors, addedWeights, addedBrands, addedEntries)
    }

    suspend fun writeToUri(context: Context, uri: Uri, text: String) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
        } ?: error("Nie udało się zapisać pliku")
    }

    suspend fun readFromUri(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes().toString(Charsets.UTF_8)
        } ?: error("Nie udało się odczytać pliku")
    }

    suspend fun shareTextFile(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String
    ) {
        val file = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            File(dir, fileName).apply { writeText(content, Charsets.UTF_8) }
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Udostępnij plik $fileName"))
    }
}
