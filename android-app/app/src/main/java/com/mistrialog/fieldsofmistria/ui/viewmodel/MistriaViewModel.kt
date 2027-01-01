package com.mistrialog.fieldsofmistria.ui.viewmodel

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mistrialog.fieldsofmistria.data.local.CustomGoalEntity
import com.mistrialog.fieldsofmistria.data.local.FarmSaveEntity
import com.mistrialog.fieldsofmistria.data.model.MistriaConstants
import com.mistrialog.fieldsofmistria.data.model.MistriaStaticCatalog
import com.mistrialog.fieldsofmistria.data.remote.CaldarusChatClient
import com.mistrialog.fieldsofmistria.data.remote.ChatStreamEvent
import com.mistrialog.fieldsofmistria.data.remote.PreparedChatImage
import com.mistrialog.fieldsofmistria.data.repository.MistriaRepository
import com.mistrialog.fieldsofmistria.data.repository.TownRankBreakdown
import com.mistrialog.fieldsofmistria.ui.theme.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val actions: List<String> = emptyList(),
    val imagePreview: Bitmap? = null,
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
)

data class CaldarusChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isStreaming: Boolean = false,
    val previousInteractionId: String? = null,
)

@Immutable
data class MistriaUiState(
    val isReady: Boolean = false,
    val catalog: MistriaStaticCatalog = MistriaStaticCatalog(),
    val saves: List<FarmSaveEntity> = emptyList(),
    val activeSave: FarmSaveEntity = FarmSaveEntity(),
    val goals: List<CustomGoalEntity> = emptyList(),
    val townRank: TownRankBreakdown = TownRankBreakdown(
        rankName = "Wood",
        rankShort = "W",
        rankLevel = 0,
        repairsPercent = 0,
        museumPercent = 0,
        minesPercent = 0,
        masteryPercent = 0,
        nextRankLabel = "Next: Stone Star (10)",
    ),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MistriaViewModel(
    private val repository: MistriaRepository,
) : ViewModel() {

    private val catalogFlow = MutableStateFlow(MistriaStaticCatalog())
    private val readyFlow = MutableStateFlow(false)

    private val activeSaveFlow = combine(
        repository.allSaves,
        repository.activeSaveId,
    ) { saves, preferredId ->
        saves.firstOrNull { it.id == preferredId } ?: saves.firstOrNull() ?: FarmSaveEntity()
    }

    private val goalsFlow = activeSaveFlow.flatMapLatest { save ->
        if (save.id > 0L) repository.observeGoals(save.id) else flowOf(emptyList())
    }

    val uiState: StateFlow<MistriaUiState> = combine(
        readyFlow,
        catalogFlow,
        repository.allSaves,
        activeSaveFlow,
        goalsFlow,
        repository.themeMode,
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val isReady = args[0] as Boolean
        val catalog = args[1] as MistriaStaticCatalog
        @Suppress("UNCHECKED_CAST")
        val saves = args[2] as List<FarmSaveEntity>
        val activeSave = args[3] as FarmSaveEntity
        @Suppress("UNCHECKED_CAST")
        val goals = args[4] as List<CustomGoalEntity>
        val themeMode = args[5] as ThemeMode
        MistriaUiState(
            isReady = isReady,
            catalog = catalog,
            saves = saves,
            activeSave = activeSave,
            goals = goals,
            townRank = MistriaRepository.calculateTownRank(activeSave, catalog),
            themeMode = themeMode,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MistriaUiState(),
    )

    init {
        viewModelScope.launch {
            val catalog = repository.loadAndSeedCatalog()
            catalogFlow.value = catalog
            repository.ensureDefaultSaveExists()
            readyFlow.value = true
        }
    }

    private val saveMutationMutex = Mutex()

    private fun mutateActiveSave(transform: (FarmSaveEntity) -> FarmSaveEntity) {
        val targetId = uiState.value.activeSave.id
        if (targetId <= 0L) return
        viewModelScope.launch {
            saveMutationMutex.withLock {
                val fresh = repository.getSaveById(targetId) ?: return@withLock
                val updated = transform(fresh)
                repository.updateSave(updated)
            }
        }
    }

    fun stepDay(delta: Int) {
        mutateActiveSave { cur ->
            var nextDay = cur.day + delta
            var seasonIdx = MistriaConstants.SEASONS.indexOf(cur.season).coerceAtLeast(0)
            var nextYear = cur.year

            if (nextDay > 28) {
                nextDay = 1
                seasonIdx += 1
                if (seasonIdx >= MistriaConstants.SEASONS.size) {
                    seasonIdx = 0
                    nextYear = (nextYear + 1).coerceAtMost(99)
                }
            } else if (nextDay < 1) {
                nextDay = 28
                seasonIdx -= 1
                if (seasonIdx < 0) {
                    if (nextYear > 1) {
                        seasonIdx = MistriaConstants.SEASONS.lastIndex
                        nextYear -= 1
                    } else {
                        seasonIdx = 0
                        nextDay = 1
                    }
                }
            }

            cur.copy(
                year = nextYear,
                season = MistriaConstants.SEASONS[seasonIdx],
                day = nextDay,
                villagerGiftedToday = emptySet(),
            )
        }
    }

    fun updateDate(year: Int, season: String, day: Int) {
        mutateActiveSave { cur ->
            cur.copy(
                year = year.coerceIn(1, 99),
                season = if (season in MistriaConstants.SEASONS) season else cur.season,
                day = day.coerceIn(1, 28),
                villagerGiftedToday = emptySet(),
            )
        }
    }

    fun toggleSealItem(itemId: String) {
        mutateActiveSave { cur ->
            val next = if (itemId in cur.completedSeals) {
                cur.completedSeals - itemId
            } else {
                cur.completedSeals + itemId
            }
            cur.copy(completedSeals = next)
        }
    }

    fun toggleMuseumItem(itemId: String) {
        mutateActiveSave { cur ->
            val next = if (itemId in cur.donatedMuseum) {
                cur.donatedMuseum - itemId
            } else {
                cur.donatedMuseum + itemId
            }
            cur.copy(donatedMuseum = next)
        }
    }

    fun toggleQuest(questId: String) {
        mutateActiveSave { cur ->
            val next = if (questId in cur.completedQuests) {
                cur.completedQuests - questId
            } else {
                cur.completedQuests + questId
            }
            cur.copy(completedQuests = next)
        }
    }

    fun toggleSpell(spellId: String) {
        mutateActiveSave { cur ->
            val next = if (spellId in cur.unlockedSpells) {
                cur.unlockedSpells - spellId
            } else {
                cur.unlockedSpells + spellId
            }
            cur.copy(unlockedSpells = next)
        }
    }

    fun updateMineFloor(biomeKey: String, floor: Int) {
        mutateActiveSave { cur ->
            cur.copy(
                mineFloors = cur.mineFloors + (biomeKey to floor.coerceIn(0, 100))
            )
        }
    }

    fun updateToolTier(toolKey: String, tier: String) {
        if (tier !in MistriaConstants.TOOL_TIERS) return
        mutateActiveSave { cur ->
            cur.copy(toolTiers = cur.toolTiers + (toolKey to tier))
        }
    }

    fun setVillagerHearts(villagerId: String, hearts: Int) {
        mutateActiveSave { cur ->
            cur.copy(
                villagerHearts = cur.villagerHearts + (villagerId to hearts.coerceIn(0, 10))
            )
        }
    }

    fun toggleDailyGift(villagerId: String) {
        mutateActiveSave { cur ->
            val next = if (villagerId in cur.villagerGiftedToday) {
                cur.villagerGiftedToday - villagerId
            } else {
                cur.villagerGiftedToday + villagerId
            }
            cur.copy(villagerGiftedToday = next)
        }
    }

    fun resetDailyGifts() {
        mutateActiveSave { cur -> cur.copy(villagerGiftedToday = emptySet()) }
    }

    fun setSpouse(villagerId: String) {
        mutateActiveSave { cur -> cur.copy(marriedTo = villagerId.take(40)) }
    }

    fun addGoal(title: String, season: String, category: String, notes: String) {
        val saveId = uiState.value.activeSave.id
        if (saveId <= 0L || title.isBlank()) return
        viewModelScope.launch {
            repository.addGoal(saveId, title, season, category, notes)
        }
    }

    fun toggleGoal(goal: CustomGoalEntity) {
        viewModelScope.launch {
            repository.toggleGoalDone(goal.id, !goal.done)
        }
    }

    fun deleteGoal(goalId: Long) {
        viewModelScope.launch {
            repository.deleteGoal(goalId)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    fun selectSave(saveId: Long) {
        viewModelScope.launch {
            repository.selectSave(saveId)
        }
    }

    fun createSave(farmName: String, farmerName: String) {
        viewModelScope.launch {
            repository.createSave(farmName, farmerName)
        }
    }

    fun renameActiveSave(farmName: String, farmerName: String) {
        mutateActiveSave { cur ->
            cur.copy(
                farmName = farmName.trim().take(60).ifEmpty { cur.farmName },
                farmerName = farmerName.trim().take(40).ifEmpty { cur.farmerName },
            )
        }
    }

    fun deleteSave(saveId: Long) {
        viewModelScope.launch {
            repository.deleteSave(saveId)
        }
    }

    val geminiApiKey: StateFlow<String> = repository.geminiApiKey.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = "",
    )

    fun saveGeminiApiKey(apiKey: String) {
        viewModelScope.launch {
            repository.setGeminiApiKey(apiKey)
        }
    }

    private val _chatState = MutableStateFlow(CaldarusChatUiState())
    val chatState: StateFlow<CaldarusChatUiState> = _chatState.asStateFlow()
    private var nextChatMsgId = 1L

    fun clearCaldarusChat() {
        _chatState.value = CaldarusChatUiState()
    }

    fun sendCaldarusMessage(
        prompt: String,
        image: PreparedChatImage? = null,
    ) {
        val trimmed = prompt.trim()
        if (_chatState.value.isStreaming || (trimmed.isEmpty() && image == null)) return

        val snapshot = uiState.value
        val saveContext = CaldarusChatClient.buildSaveContext(
            save = snapshot.activeSave,
            catalog = snapshot.catalog,
            rank = snapshot.townRank,
            goals = snapshot.goals,
        )

        val userMsgId = nextChatMsgId++
        val assistantMsgId = nextChatMsgId++
        val prevId = _chatState.value.previousInteractionId
        val activeApiKey = geminiApiKey.value

        val displayUserText = trimmed.ifEmpty { "Scan this screen photo against my save" }
        _chatState.update { state ->
            state.copy(
                isStreaming = true,
                messages = state.messages +
                    ChatMessage(
                        id = userMsgId,
                        isUser = true,
                        text = displayUserText,
                        imagePreview = image?.previewBitmap,
                    ) +
                    ChatMessage(
                        id = assistantMsgId,
                        isUser = false,
                        text = "",
                        isStreaming = true,
                    ),
            )
        }

        viewModelScope.launch {
            CaldarusChatClient.streamChat(
                message = trimmed,
                imageBase64 = image?.base64Jpeg,
                previousInteractionId = prevId,
                saveContext = saveContext,
                apiKey = activeApiKey,
            ).collect { event ->
                when (event) {
                    is ChatStreamEvent.TextDelta -> {
                        _chatState.update { state ->
                            state.copy(
                                messages = state.messages.map { m ->
                                    if (m.id == assistantMsgId) m.copy(text = m.text + event.delta) else m
                                }
                            )
                        }
                    }

                    is ChatStreamEvent.ToolAction -> {
                        applyCaldarusAction(event)
                        _chatState.update { state ->
                            state.copy(
                                messages = state.messages.map { m ->
                                    if (m.id == assistantMsgId) {
                                        m.copy(actions = m.actions + event.label)
                                    } else m
                                }
                            )
                        }
                    }

                    is ChatStreamEvent.Done -> {
                        _chatState.update { state ->
                            state.copy(
                                isStreaming = false,
                                previousInteractionId = event.interactionId ?: state.previousInteractionId,
                                messages = state.messages.map { m ->
                                    if (m.id == assistantMsgId) {
                                        m.copy(
                                            isStreaming = false,
                                            text = m.text.ifBlank {
                                                if (m.actions.isNotEmpty()) "Done — I updated your Mistria Log save." else "Done."
                                            },
                                        )
                                    } else m
                                },
                            )
                        }
                    }

                    is ChatStreamEvent.Error -> {
                        _chatState.update { state ->
                            state.copy(
                                isStreaming = false,
                                messages = state.messages.map { m ->
                                    if (m.id == assistantMsgId) {
                                        m.copy(
                                            isStreaming = false,
                                            isError = true,
                                            text = event.message,
                                        )
                                    } else m
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    private fun applyCaldarusAction(action: ChatStreamEvent.ToolAction) {
        val params = action.params
        when (action.type) {
            "add_goal" -> {
                val title = params["title"]?.jsonPrimitive?.content.orEmpty()
                val season = params["season"]?.jsonPrimitive?.content ?: uiState.value.activeSave.season
                val category = params["category"]?.jsonPrimitive?.content ?: "Farming"
                val notes = params["notes"]?.jsonPrimitive?.content.orEmpty()
                addGoal(title, season, category, notes)
            }

            "complete_goal" -> {
                val query = params["goalTitle"]?.jsonPrimitive?.content.orEmpty().trim().lowercase()
                val done = params["done"]?.jsonPrimitive?.booleanOrNull ?: true
                val match = uiState.value.goals.firstOrNull { g ->
                    val t = g.title.lowercase()
                    t == query || t.contains(query) || query.contains(t)
                }
                if (match != null) {
                    viewModelScope.launch {
                        repository.toggleGoalDone(match.id, done)
                    }
                }
            }

            "delete_goal" -> {
                val query = params["goalTitle"]?.jsonPrimitive?.content.orEmpty().trim().lowercase()
                val match = uiState.value.goals.firstOrNull { g ->
                    val t = g.title.lowercase()
                    t == query || t.contains(query) || query.contains(t)
                }
                if (match != null) {
                    deleteGoal(match.id)
                }
            }

            "set_museum_item" -> {
                val itemId = params["itemId"]?.jsonPrimitive?.content.orEmpty()
                val donated = params["donated"]?.jsonPrimitive?.booleanOrNull ?: true
                if (itemId.isNotEmpty()) {
                    mutateActiveSave { cur ->
                        val next = if (donated) cur.donatedMuseum + itemId else cur.donatedMuseum - itemId
                        cur.copy(donatedMuseum = next)
                    }
                }
            }

            "set_seal_item" -> {
                val itemId = params["itemId"]?.jsonPrimitive?.content.orEmpty()
                val completed = params["completed"]?.jsonPrimitive?.booleanOrNull ?: true
                if (itemId.isNotEmpty()) {
                    mutateActiveSave { cur ->
                        val next = if (completed) cur.completedSeals + itemId else cur.completedSeals - itemId
                        cur.copy(completedSeals = next)
                    }
                }
            }

            "set_quest" -> {
                val questId = params["questId"]?.jsonPrimitive?.content.orEmpty()
                val completed = params["completed"]?.jsonPrimitive?.booleanOrNull ?: true
                if (questId.isNotEmpty()) {
                    mutateActiveSave { cur ->
                        val next = if (completed) cur.completedQuests + questId else cur.completedQuests - questId
                        cur.copy(completedQuests = next)
                    }
                }
            }

            "set_villager_hearts" -> {
                val villagerId = params["villagerId"]?.jsonPrimitive?.content.orEmpty()
                val hearts = params["hearts"]?.jsonPrimitive?.intOrNull ?: return
                if (villagerId.isNotEmpty()) {
                    setVillagerHearts(villagerId, hearts)
                }
            }

            "set_daily_gift" -> {
                val villagerId = params["villagerId"]?.jsonPrimitive?.content.orEmpty()
                val gifted = params["gifted"]?.jsonPrimitive?.booleanOrNull ?: true
                if (villagerId.isNotEmpty()) {
                    mutateActiveSave { cur ->
                        val next = if (gifted) cur.villagerGiftedToday + villagerId else cur.villagerGiftedToday - villagerId
                        cur.copy(villagerGiftedToday = next)
                    }
                }
            }

            "update_mine_floor" -> {
                val biomeKey = params["biomeKey"]?.jsonPrimitive?.content.orEmpty()
                val floor = params["floor"]?.jsonPrimitive?.intOrNull ?: return
                if (biomeKey.isNotEmpty()) {
                    updateMineFloor(biomeKey, floor)
                }
            }
        }
    }

    companion object {
        fun factory(repository: MistriaRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MistriaViewModel(repository) as T
                }
            }
    }
}
