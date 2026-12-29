package pl.chrup.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChrupDao {
    @Query("""
        SELECT f.id, f.name, f.colorHex, f.imageKey, f.isPinned, f.isArchived,
               COALESCE(SUM(e.packsCount), 0.0) AS totalPacks,
               MAX(e.timestamp) AS lastTimestamp
        FROM flavors f
        LEFT JOIN entries e ON e.flavorId = f.id
        WHERE f.isPinned = 1 AND f.isArchived = 0
        GROUP BY f.id
        ORDER BY totalPacks DESC, lastTimestamp DESC, f.name ASC
    """)
    fun observePinnedFlavorsSorted(): Flow<List<FlavorWithStats>>

    @Query("""
        SELECT f.id, f.name, f.colorHex, f.imageKey, f.isPinned, f.isArchived,
               COALESCE(SUM(e.packsCount), 0.0) AS totalPacks,
               MAX(e.timestamp) AS lastTimestamp
        FROM flavors f
        LEFT JOIN entries e ON e.flavorId = f.id
        GROUP BY f.id
        ORDER BY f.isArchived ASC, f.isPinned DESC, totalPacks DESC, f.name ASC
    """)
    fun observeAllFlavorsWithStats(): Flow<List<FlavorWithStats>>

    @Query("SELECT * FROM weights WHERE isPinned = 1 ORDER BY grams ASC")
    fun observePinnedWeights(): Flow<List<WeightEntity>>

    @Query("""
        SELECT w.id, w.grams, w.isPinned,
               COALESCE(SUM(e.packsCount), 0.0) AS totalPacks,
               COUNT(e.id) AS usageCount
        FROM weights w
        LEFT JOIN entries e ON e.packGrams = w.grams
        GROUP BY w.id
        ORDER BY w.isPinned DESC, w.grams ASC
    """)
    fun observeAllWeightsWithStats(): Flow<List<WeightWithStats>>

    @Query("SELECT * FROM brands WHERE isPinned = 1 AND isArchived = 0 ORDER BY id ASC")
    fun observePinnedBrands(): Flow<List<BrandEntity>>

    @Query("""
        SELECT b.id, b.name, b.colorHex, b.logoKey, b.storeBadge, b.isPinned, b.isArchived,
               COALESCE(SUM(e.packsCount), 0.0) AS totalPacks,
               COALESCE(SUM(e.effectiveGrams), 0) AS totalGrams
        FROM brands b
        LEFT JOIN entries e ON e.brandId = b.id
        GROUP BY b.id
        ORDER BY b.isArchived ASC, b.isPinned DESC, totalGrams DESC, b.id ASC
    """)
    fun observeAllBrandsWithStats(): Flow<List<BrandWithStats>>

    @Query("SELECT * FROM flavors")
    fun observeAllFlavors(): Flow<List<FlavorEntity>>

    @Query("SELECT * FROM brands")
    fun observeAllBrands(): Flow<List<BrandEntity>>

    @Query("SELECT * FROM weights ORDER BY grams ASC")
    fun observeAllWeights(): Flow<List<WeightEntity>>

    @Query("SELECT * FROM entries ORDER BY timestamp DESC")
    fun observeAllEntries(): Flow<List<EntryEntity>>

    @Query("SELECT COUNT(*) FROM flavors")
    suspend fun countFlavors(): Int

    @Query("SELECT COUNT(*) FROM weights")
    suspend fun countWeights(): Int

    @Query("SELECT COUNT(*) FROM brands")
    suspend fun countBrands(): Int

    @Query("SELECT COUNT(*) FROM entries WHERE flavorId = :flavorId")
    suspend fun countEntriesForFlavor(flavorId: Long): Int

    @Query("SELECT COUNT(*) FROM entries WHERE brandId = :brandId")
    suspend fun countEntriesForBrand(brandId: Long): Int

    @Query("SELECT * FROM flavors")
    suspend fun getAllFlavorsOnce(): List<FlavorEntity>

    @Query("SELECT * FROM weights ORDER BY grams ASC")
    suspend fun getAllWeightsOnce(): List<WeightEntity>

    @Query("SELECT * FROM brands")
    suspend fun getAllBrandsOnce(): List<BrandEntity>

    @Query("SELECT * FROM entries ORDER BY timestamp DESC")
    suspend fun getAllEntriesOnce(): List<EntryEntity>

    @Insert suspend fun insertFlavor(flavor: FlavorEntity): Long
    @Update suspend fun updateFlavor(flavor: FlavorEntity)
    @Delete suspend fun deleteFlavor(flavor: FlavorEntity)

    @Insert suspend fun insertWeight(weight: WeightEntity): Long
    @Update suspend fun updateWeight(weight: WeightEntity)
    @Delete suspend fun deleteWeight(weight: WeightEntity)

    @Insert suspend fun insertBrand(brand: BrandEntity): Long
    @Update suspend fun updateBrand(brand: BrandEntity)
    @Delete suspend fun deleteBrand(brand: BrandEntity)

    @Insert suspend fun insertEntry(entry: EntryEntity): Long
    @Update suspend fun updateEntry(entry: EntryEntity)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun deleteEntry(id: Long)

    @Query("DELETE FROM entries")
    suspend fun clearAllEntries()

    @Query("DELETE FROM flavors")
    suspend fun clearAllFlavors()

    @Query("DELETE FROM weights")
    suspend fun clearAllWeights()

    @Query("DELETE FROM brands")
    suspend fun clearAllBrands()
}
