package pl.chrup.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [FlavorEntity::class, WeightEntity::class, BrandEntity::class, EntryEntity::class],
    version = 2,
    exportSchema = false
)
abstract class ChrupDatabase : RoomDatabase() {
    abstract fun dao(): ChrupDao

    companion object {
        @Volatile private var INSTANCE: ChrupDatabase? = null
        private val seedMutex = Mutex()

        val defaultFlavors = listOf(
            FlavorEntity(name = "Papryka", colorHex = "#FE5252", imageKey = "res_papryka"),
            FlavorEntity(name = "Zielona cebulka", colorHex = "#2B9348", imageKey = "res_zielona_cebulka"),
            FlavorEntity(name = "Solone", colorHex = "#FFC857", imageKey = "res_solone"),
            FlavorEntity(name = "Ser-cebula", colorHex = "#FB841B", imageKey = "res_ser_cebula"),
            FlavorEntity(name = "Ser", colorHex = "#F5A623", imageKey = "res_ser"),
            FlavorEntity(name = "Fromage", colorHex = "#40B9F5", imageKey = "res_fromage"),
            FlavorEntity(name = "Bekon", colorHex = "#FF6CB5", imageKey = "res_bekon"),
            FlavorEntity(name = "Chakalaka", colorHex = "#8B5EF2", imageKey = "res_chakalaka"),
            FlavorEntity(name = "Popcorn", colorHex = "#FFEFC2", imageKey = "res_popcorn"),
            FlavorEntity(name = "BBQ", colorHex = "#D96B1A", imageKey = "res_bbq"),
            FlavorEntity(name = "Chili & limonka", colorHex = "#7ED321", imageKey = "res_chili_limonka"),
            FlavorEntity(name = "Czosnek", colorHex = "#B8C4F0", imageKey = "res_czosnek"),
            FlavorEntity(name = "Ketchup", colorHex = "#E85D4A", imageKey = "res_ketchup"),
            FlavorEntity(name = "Koperek", colorHex = "#4CD4C0", imageKey = "res_koperek"),
            FlavorEntity(name = "Kurczak", colorHex = "#F4A261", imageKey = "res_kurczak"),
            FlavorEntity(name = "Orzechowe", colorHex = "#D4A373", imageKey = "res_orzechowe"),
            FlavorEntity(name = "Pizza", colorHex = "#6BA38A", imageKey = "res_pizza"),
            FlavorEntity(name = "Sweet chili", colorHex = "#F28C8C", imageKey = "res_sweet_chili")
        )

        val defaultWeights = listOf(100, 130, 160, 200)

        val defaultBrands = listOf(
            BrandEntity(name = "Lay's", colorHex = "#FFD23F", logoKey = "logo_lays"),
            BrandEntity(name = "Crunchips", colorHex = "#FF5252", logoKey = "logo_crunchips"),
            BrandEntity(name = "Wiejskie Ziemniaczki", colorHex = "#2ECC71", logoKey = "logo_wiejskie"),
            BrandEntity(name = "Przysnacki", colorHex = "#B45309", logoKey = "logo_przysnacki"),
            BrandEntity(name = "Top Chips", colorHex = "#38BDF8", logoKey = "logo_topchips", storeBadge = "Biedronka"),
            BrandEntity(name = "Big Snack", colorHex = "#0F766E", logoKey = "logo_bigsnack", storeBadge = "Dino"),
            BrandEntity(name = "Bez marki", colorHex = "#E5E7EB", logoKey = "logo_none")
        )

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Aktualizacja starych kluczy grafik z v2.1 do nowych nazw plików .webp
                db.execSQL("UPDATE flavors SET imageKey = 'res_zielona_cebulka' WHERE imageKey = 'res_cebulka'")
                db.execSQL("UPDATE flavors SET imageKey = 'res_ser_cebula' WHERE imageKey = 'res_ser' AND LOWER(name) LIKE '%cebul%'")

                // Odświeżenie kolorów wyłącznie dla domyślnych niezmienionych wartości z v2.1
                db.execSQL("UPDATE flavors SET colorHex = '#FE5252' WHERE imageKey = 'res_papryka' AND UPPER(colorHex) = '#FE4E4B'")
                db.execSQL("UPDATE flavors SET colorHex = '#2B9348' WHERE imageKey = 'res_zielona_cebulka' AND UPPER(colorHex) = '#36C36F'")
                db.execSQL("UPDATE flavors SET colorHex = '#FFC857' WHERE imageKey = 'res_solone' AND UPPER(colorHex) = '#FED001'")

                // Dogranie brakujących domyślnych smaków z zestawu 18 grafik .webp
                defaultFlavors.forEach { def ->
                    db.execSQL(
                        """
                        INSERT INTO flavors (name, colorHex, imageKey, isPinned, isArchived)
                        SELECT ?, ?, ?, 1, 0
                        WHERE NOT EXISTS (
                            SELECT 1 FROM flavors WHERE imageKey = ? OR LOWER(name) = LOWER(?)
                        )
                        """.trimIndent(),
                        arrayOf<Any?>(def.name, def.colorHex, def.imageKey, def.imageKey, def.name)
                    )
                }
            }
        }

        fun get(context: Context): ChrupDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChrupDatabase::class.java,
                    "chrup.db"
                ).addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigrationOnDowngrade()
                .build().also { INSTANCE = it }
            }

        suspend fun ensureSeeded(db: ChrupDatabase) {
            seedMutex.withLock {
                db.withTransaction {
                    val dao = db.dao()
                    if (dao.countFlavors() == 0) {
                        defaultFlavors.forEach { dao.insertFlavor(it) }
                    }
                    if (dao.countWeights() == 0) {
                        defaultWeights.forEach { dao.insertWeight(WeightEntity(grams = it)) }
                    }
                    if (dao.countBrands() == 0) {
                        defaultBrands.forEach { dao.insertBrand(it) }
                    }
                }
            }
        }

        suspend fun restoreMissingDefaults(db: ChrupDatabase): Int {
            var restored = 0
            seedMutex.withLock {
                db.withTransaction {
                    val dao = db.dao()
                    val existingFlavors = dao.getAllFlavorsOnce()
                    defaultFlavors.forEach { def ->
                        val found = existingFlavors.find {
                            it.imageKey == def.imageKey || it.name.equals(def.name, ignoreCase = true)
                        }
                        if (found == null) {
                            dao.insertFlavor(def)
                            restored++
                        } else if (!found.isPinned || found.isArchived) {
                            dao.updateFlavor(found.copy(isPinned = true, isArchived = false))
                            restored++
                        }
                    }

                    val existingWeights = dao.getAllWeightsOnce()
                    defaultWeights.forEach { g ->
                        val found = existingWeights.find { it.grams == g }
                        if (found == null) {
                            dao.insertWeight(WeightEntity(grams = g, isPinned = true))
                            restored++
                        } else if (!found.isPinned) {
                            dao.updateWeight(found.copy(isPinned = true))
                            restored++
                        }
                    }

                    val existingBrands = dao.getAllBrandsOnce()
                    defaultBrands.forEach { def ->
                        val found = existingBrands.find {
                            it.logoKey == def.logoKey || it.name.equals(def.name, ignoreCase = true)
                        }
                        if (found == null) {
                            dao.insertBrand(def)
                            restored++
                        } else if (!found.isPinned || found.isArchived) {
                            dao.updateBrand(found.copy(isPinned = true, isArchived = false))
                            restored++
                        }
                    }
                }
            }
            return restored
        }
    }
}
