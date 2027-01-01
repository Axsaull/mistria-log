package com.mistrialog.fieldsofmistria.data.local

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Immutable
@Entity(tableName = "farm_saves")
data class FarmSaveEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val farmName: String = "Emerald Glade Farm",
    val farmerName: String = "Ari",
    val year: Int = 1,
    val season: String = "Spring",
    val day: Int = 1,
    val completedSeals: Set<String> = emptySet(),
    val completedQuests: Set<String> = emptySet(),
    val donatedMuseum: Set<String> = emptySet(),
    val unlockedSpells: Set<String> = setOf("spell-full-restore"),
    val mineFloors: Map<String, Int> = mapOf(
        "upperMines" to 0,
        "tideCaverns" to 0,
        "deepEarth" to 0,
        "lavaCaves" to 0,
        "ancientRuins" to 0,
    ),
    val toolTiers: Map<String, String> = mapOf(
        "sword" to "Worn",
        "pickaxe" to "Worn",
        "axe" to "Worn",
        "wateringCan" to "Worn",
        "shovel" to "Worn",
        "hoe" to "Worn",
        "fishingRod" to "Worn",
        "bugNet" to "Worn",
    ),
    val villagerHearts: Map<String, Int> = emptyMap(),
    val villagerGiftedToday: Set<String> = emptySet(),
    val marriedTo: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Immutable
@Entity(
    tableName = "custom_goals",
    foreignKeys = [
        ForeignKey(
            entity = FarmSaveEntity::class,
            parentColumns = ["id"],
            childColumns = ["saveId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index(value = ["saveId"])],
)
data class CustomGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val saveId: Long,
    val title: String,
    val season: String,
    val category: String,
    val done: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "static_catalog_cache")
data class StaticCatalogEntity(
    @PrimaryKey val id: Int = 1,
    val version: Int,
    val payloadJson: String,
)

class MistriaTypeConverters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromStringSet(value: Set<String>): String = json.encodeToString(value.toList())

    @TypeConverter
    fun toStringSet(raw: String): Set<String> =
        if (raw.isBlank()) emptySet() else json.decodeFromString<List<String>>(raw).toSet()

    @TypeConverter
    fun fromStringIntMap(value: Map<String, Int>): String = json.encodeToString(value)

    @TypeConverter
    fun toStringIntMap(raw: String): Map<String, Int> =
        if (raw.isBlank()) emptyMap() else json.decodeFromString(raw)

    @TypeConverter
    fun fromStringStringMap(value: Map<String, String>): String = json.encodeToString(value)

    @TypeConverter
    fun toStringStringMap(raw: String): Map<String, String> =
        if (raw.isBlank()) emptyMap() else json.decodeFromString(raw)
}
