package pl.chrup.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "flavors")
data class FlavorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: String,
    val imageKey: String? = null,
    val isPinned: Boolean = true,
    val isArchived: Boolean = false
)

@Entity(tableName = "weights")
data class WeightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val grams: Int,
    val isPinned: Boolean = true
)

@Entity(tableName = "brands")
data class BrandEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: String,
    val logoKey: String? = null,
    val storeBadge: String? = null,
    val isPinned: Boolean = true,
    val isArchived: Boolean = false
)

@Entity(tableName = "entries")
data class EntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val flavorId: Long,
    val brandId: Long,
    val packGrams: Int,
    val isHalfPack: Boolean,
    val effectiveGrams: Int,
    val packsCount: Float
)

data class FlavorWithStats(
    val id: Long,
    val name: String,
    val colorHex: String,
    val imageKey: String?,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val totalPacks: Float,
    val lastTimestamp: Long?
)

data class BrandWithStats(
    val id: Long,
    val name: String,
    val colorHex: String,
    val logoKey: String?,
    val storeBadge: String?,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val totalPacks: Float,
    val totalGrams: Int
)

data class WeightWithStats(
    val id: Long,
    val grams: Int,
    val isPinned: Boolean,
    val totalPacks: Float,
    val usageCount: Int
)
