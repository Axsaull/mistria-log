package com.mistrialog.fieldsofmistria.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
@Immutable
data class MistriaStaticCatalog(
    val version: Int = 1,
    val villagers: List<VillagerData> = emptyList(),
    val festivals: List<FestivalData> = emptyList(),
    val mineBiomes: List<MineBiomeData> = emptyList(),
    val dragonSpells: List<DragonSpellData> = emptyList(),
    val sealGroups: List<SealGroupData> = emptyList(),
    val quests: List<MistriaQuestData> = emptyList(),
    val museumItems: List<MuseumItemData> = emptyList(),
    val crops: List<CropData> = emptyList(),
)

@Serializable
@Immutable
data class VillagerData(
    val id: String,
    val name: String,
    val role: String,
    val group: String,
    val romanceable: Boolean,
    val birthdaySeason: String,
    val birthdayDay: Int,
    val easyGift: String,
    val lovedGifts: List<String>,
    val accentColor: String,
    val schedule: String = "Mistria Town",
)

@Serializable
@Immutable
data class FestivalData(
    val id: String,
    val name: String,
    val season: String,
    val day: Int,
    val prepStartDay: Int? = null,
    val prepNote: String? = null,
    val location: String,
    val tip: String,
)

@Serializable
@Immutable
data class MineBiomeData(
    val key: String,
    val name: String,
    val floorsLabel: String,
    val minFloor: Int,
    val maxFloor: Int,
    val ore: String,
    val gem: String,
    val sealLabel: String,
    val unlockNote: String,
)

@Serializable
@Immutable
data class DragonSpellData(
    val id: String,
    val name: String,
    val manaCost: String,
    val source: String,
    val effect: String,
)

@Serializable
@Immutable
data class SealItemData(
    val id: String,
    val name: String,
    val seasons: List<String>,
    val source: String,
    val emoji: String = "✨",
    val qty: Int? = null,
)

@Serializable
@Immutable
data class SealBundleData(
    val id: String,
    val name: String,
    val reward: String,
    val requiredCount: Int,
    val items: List<SealItemData>,
)

@Serializable
@Immutable
data class SealGroupData(
    val id: String,
    val name: String,
    val unlockReward: String,
    val accent: String,
    val bundles: List<SealBundleData>,
)

@Serializable
@Immutable
data class MistriaQuestData(
    val id: String,
    val title: String,
    val category: String,
    val gate: String,
    val materials: String,
    val unlocks: String,
)

@Serializable
@Immutable
data class MuseumItemData(
    val id: String,
    val name: String,
    val category: String,
    val setName: String,
    val seasons: List<String>,
    val weather: String,
    val location: String,
    val rarity: String,
)

@Serializable
@Immutable
data class CropData(
    val id: String,
    val name: String,
    val season: String,
    val seedCost: Int,
    val sellPrice: Int,
    val growthDays: Int,
    val regrowDays: Int,
    val note: String,
)

fun CropData.seasonHarvestCount(): Int =
    if (regrowDays > 0) 1 + ((28 - 1 - growthDays).coerceAtLeast(0) / regrowDays) else 1

fun CropData.seasonNetProfit(): Int = (sellPrice * seasonHarvestCount()) - seedCost

fun CropData.formattedProfit(): String {
    val profit = seasonNetProfit()
    return if (profit >= 0) "+${profit}t" else "${profit}t"
}

fun CropData.cleanGrowthSummary(): String =
    if (regrowDays > 0) "${seasonHarvestCount()}×/season · ${regrowDays}d regrow" else "${growthDays}d grow"

fun CropData.cleanNote(): String =
    note
        .replace(Regex("^Regrows every \\d+ days\\s*[·•-]\\s*", RegexOption.IGNORE_CASE), "")
        .trim()

object MistriaConstants {
    val SEASONS = listOf("Spring", "Summer", "Fall", "Winter")
    val WEEKDAYS = listOf(
        "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    )
    val TOOL_TIERS = listOf("Worn", "Copper", "Iron", "Silver", "Gold", "Mistril")
    val TOOL_DEFS = listOf(
        Triple("sword", "Sword", "Blacksmith forge or March’s shop"),
        Triple("pickaxe", "Pickaxe", "Breaks deeper biome ores & rocks"),
        Triple("axe", "Axe", "Chops Hardwood & large stumps"),
        Triple("wateringCan", "Watering can", "Charges wider crop patterns"),
        Triple("shovel", "Shovel", "Digs artifact spots & farm soil"),
        Triple("hoe", "Hoe", "Tills wider crop plots per swing"),
        Triple("fishingRod", "Fishing rod", "Upgrades via Terithia’s Tackle Shop"),
        Triple("bugNet", "Bug net", "Wider sweep for rare & legendary bugs"),
    )
    val GOAL_CATEGORIES = listOf(
        "Farming",
        "Mines & Seals",
        "Museum",
        "Town Repairs",
        "Villagers",
        "Ranching & Magic",
    )

    fun dayOfWeek(day: Int): String = WEEKDAYS[(day.coerceAtLeast(1) - 1) % 7]

    fun museumEmoji(category: String, name: String): String {
        val lower = name.lowercase()
        return when (category) {
            "Fish" -> when {
                "shark" in lower || "barracuda" in lower || "tuna" in lower -> "🦈"
                "eel" in lower || "loach" in lower || "catfish" in lower -> "🐡"
                "crab" in lower || "lobster" in lower || "shrimp" in lower -> "🦞"
                "squid" in lower || "octopus" in lower -> "🦑"
                "cherry" in lower || "leaf" in lower || "lightning" in lower || "snow" in lower -> "🎏"
                else -> "🐟"
            }
            "Insects" -> when {
                "bee" in lower -> "🐝"
                "butterfly" in lower || "moth" in lower -> "🦋"
                "snail" in lower -> "🐌"
                "firefly" in lower || "lightning" in lower -> "✨"
                else -> "🪲"
            }
            "Flora" -> when {
                "mushroom" in lower || "toadstool" in lower -> "🍄"
                "flower" in lower || "rose" in lower || "lily" in lower ||
                    "blossom" in lower || "hydrangea" in lower || "marigold" in lower ||
                    "daffodil" in lower || "middlemist" in lower || "anemone" in lower -> "🌸"
                "strawberry" in lower || "watermelon" in lower || "fruit" in lower -> "🍓"
                "pumpkin" in lower -> "🎃"
                else -> "🌿"
            }
            else -> when {
                "diamond" in lower || "ruby" in lower || "sapphire" in lower ||
                    "emerald" in lower || "crystal" in lower -> "💎"
                "crown" in lower || "goblet" in lower || "bracelet" in lower -> "👑"
                "dragon" in lower || "caldarus" in lower || "tablet" in lower -> "🐉"
                "sword" in lower || "mistril" in lower || "hoe" in lower -> "⚔️"
                else -> "🏺"
            }
        }
    }
}
