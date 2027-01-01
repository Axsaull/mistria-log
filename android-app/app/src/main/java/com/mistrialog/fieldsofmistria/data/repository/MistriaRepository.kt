package com.mistrialog.fieldsofmistria.data.repository

import android.content.Context
import androidx.compose.runtime.Immutable
import com.mistrialog.fieldsofmistria.data.local.CustomGoalEntity
import com.mistrialog.fieldsofmistria.data.local.FarmSaveEntity
import com.mistrialog.fieldsofmistria.data.local.MistriaDatabase
import com.mistrialog.fieldsofmistria.data.local.StaticCatalogEntity
import com.mistrialog.fieldsofmistria.data.local.UserPreferencesStore
import com.mistrialog.fieldsofmistria.data.model.MistriaConstants
import com.mistrialog.fieldsofmistria.data.model.MistriaStaticCatalog
import com.mistrialog.fieldsofmistria.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

@Immutable
data class TownRankBreakdown(
    val rankName: String,
    val rankShort: String,
    val rankLevel: Int,
    val repairsPercent: Int,
    val museumPercent: Int,
    val minesPercent: Int,
    val masteryPercent: Int,
    val nextRankLabel: String,
)

class MistriaRepository(
    private val context: Context,
    private val db: MistriaDatabase,
    private val prefs: UserPreferencesStore,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val farmSaveDao = db.farmSaveDao()
    private val customGoalDao = db.customGoalDao()
    private val catalogDao = db.staticCatalogDao()

    val themeMode: Flow<ThemeMode> = prefs.themeMode
    val activeSaveId: Flow<Long?> = prefs.activeSaveId
    val geminiApiKey: Flow<String> = prefs.geminiApiKey
    val allSaves: Flow<List<FarmSaveEntity>> = farmSaveDao.observeAllSaves()

    fun observeGoals(saveId: Long): Flow<List<CustomGoalEntity>> =
        customGoalDao.observeGoalsForSave(saveId)

    suspend fun loadAndSeedCatalog(): MistriaStaticCatalog = withContext(Dispatchers.IO) {
        val assetJson = context.assets.open("mistria_data.json").bufferedReader().use { it.readText() }
        val parsed = json.decodeFromString<MistriaStaticCatalog>(assetJson)
        val cached = catalogDao.getCatalog()
        if (cached == null || cached.version < parsed.version) {
            catalogDao.upsertCatalog(
                StaticCatalogEntity(
                    id = 1,
                    version = parsed.version,
                    payloadJson = assetJson,
                )
            )
        }
        parsed
    }

    suspend fun ensureDefaultSaveExists(): Long = withContext(Dispatchers.IO) {
        val first = farmSaveDao.getFirstSave()
        if (first != null) {
            first.id
        } else {
            val newId = farmSaveDao.insertSave(FarmSaveEntity())
            prefs.setActiveSaveId(newId)
            newId
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)

    suspend fun selectSave(saveId: Long) = prefs.setActiveSaveId(saveId)

    suspend fun setGeminiApiKey(apiKey: String) = prefs.setGeminiApiKey(apiKey)

    suspend fun createSave(farmName: String, farmerName: String): Long =
        withContext(Dispatchers.IO) {
            val newId = farmSaveDao.insertSave(
                FarmSaveEntity(
                    farmName = farmName.trim().take(60).ifEmpty { "Emerald Glade Farm" },
                    farmerName = farmerName.trim().take(40).ifEmpty { "Ari" },
                )
            )
            prefs.setActiveSaveId(newId)
            newId
        }

    suspend fun getSaveById(saveId: Long): FarmSaveEntity? = withContext(Dispatchers.IO) {
        farmSaveDao.getSaveById(saveId)
    }

    suspend fun updateSave(save: FarmSaveEntity) = withContext(Dispatchers.IO) {
        farmSaveDao.updateSave(save.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteSave(saveId: Long) = withContext(Dispatchers.IO) {
        if (farmSaveDao.countSaves() <= 1) return@withContext
        farmSaveDao.deleteSaveById(saveId)
        val fallback = farmSaveDao.getFirstSave()
        if (fallback != null) {
            prefs.setActiveSaveId(fallback.id)
        }
    }

    suspend fun addGoal(
        saveId: Long,
        title: String,
        season: String,
        category: String,
        notes: String,
    ) = withContext(Dispatchers.IO) {
        customGoalDao.insertGoal(
            CustomGoalEntity(
                saveId = saveId,
                title = title.trim().take(120),
                season = season,
                category = category,
                notes = notes.trim().take(300),
            )
        )
    }

    suspend fun toggleGoalDone(goalId: Long, done: Boolean) = withContext(Dispatchers.IO) {
        customGoalDao.setGoalDone(goalId, done)
    }

    suspend fun deleteGoal(goalId: Long) = withContext(Dispatchers.IO) {
        customGoalDao.deleteGoalById(goalId)
    }

    companion object {
        private val RANK_THRESHOLDS = listOf(
            Triple(0, "Wood", "W"),
            Triple(10, "Stone", "St"),
            Triple(20, "Copper", "Cu"),
            Triple(30, "Ruby", "Ru"),
            Triple(40, "Iron", "Fe"),
            Triple(50, "Sapphire", "Sa"),
            Triple(60, "Silver", "Ag"),
            Triple(70, "Emerald", "Em"),
            Triple(80, "Gold", "Au"),
            Triple(90, "Diamond", "Di"),
            Triple(100, "Mistril", "Mi"),
        )

        fun calculateTownRank(
            save: FarmSaveEntity,
            catalog: MistriaStaticCatalog,
        ): TownRankBreakdown {
            val totalQuests = catalog.quests.size.coerceAtLeast(1)
            val repairsPct = ((save.completedQuests.size.toFloat() / totalQuests) * 100f)
                .roundToInt().coerceIn(0, 100)

            val totalMuseum = catalog.museumItems.size.coerceAtLeast(1)
            val museumPct = ((save.donatedMuseum.size.toFloat() / totalMuseum) * 100f)
                .roundToInt().coerceIn(0, 100)

            val totalSealItems = catalog.sealGroups
                .sumOf { g -> g.bundles.sumOf { it.items.size } }
                .coerceAtLeast(1)
            val sealPct = ((save.completedSeals.size.toFloat() / totalSealItems) * 100f)
                .roundToInt().coerceIn(0, 100)

            val totalFloors = catalog.mineBiomes.sumOf { it.maxFloor - it.minFloor + 1 }.coerceAtLeast(1)
            val reachedFloors = catalog.mineBiomes.sumOf { b ->
                val v = save.mineFloors[b.key] ?: 0
                if (v < b.minFloor) 0 else (v - b.minFloor + 1).coerceAtMost(b.maxFloor - b.minFloor + 1)
            }
            val floorPct = ((reachedFloors.toFloat() / totalFloors) * 100f).roundToInt().coerceIn(0, 100)
            val minesPct = (floorPct * 0.55f + sealPct * 0.45f).roundToInt().coerceIn(0, 100)

            val maxToolPts = (MistriaConstants.TOOL_DEFS.size * (MistriaConstants.TOOL_TIERS.size - 1))
                .coerceAtLeast(1)
            val toolPts = MistriaConstants.TOOL_DEFS.sumOf { (key, _, _) ->
                MistriaConstants.TOOL_TIERS.indexOf(save.toolTiers[key] ?: "Worn").coerceAtLeast(0)
            }
            val toolPct = ((toolPts.toFloat() / maxToolPts) * 100f).roundToInt().coerceIn(0, 100)
            val spellPct = ((save.unlockedSpells.size.toFloat() / catalog.dragonSpells.size.coerceAtLeast(1)) * 100f)
                .roundToInt().coerceIn(0, 100)
            val masteryPct = (toolPct * 0.55f + spellPct * 0.45f).roundToInt().coerceIn(0, 100)

            val overall = (repairsPct * 0.30f + museumPct * 0.30f + minesPct * 0.25f + masteryPct * 0.15f)
                .roundToInt().coerceIn(0, 100)

            var current = RANK_THRESHOLDS.first()
            var next: Triple<Int, String, String>? = RANK_THRESHOLDS[1]
            for (i in RANK_THRESHOLDS.indices) {
                if (overall >= RANK_THRESHOLDS[i].first) {
                    current = RANK_THRESHOLDS[i]
                    next = RANK_THRESHOLDS.getOrNull(i + 1)
                }
            }

            return TownRankBreakdown(
                rankName = current.second,
                rankShort = current.third,
                rankLevel = overall,
                repairsPercent = repairsPct,
                museumPercent = museumPct,
                minesPercent = minesPct,
                masteryPercent = masteryPct,
                nextRankLabel = next?.let { "Next: ${it.second} Star (${it.first})" }
                    ?: "Mistril Star Rank Achieved!",
            )
        }
    }
}
