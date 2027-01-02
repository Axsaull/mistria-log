package com.mistrialog.fieldsofmistria.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mistrialog.fieldsofmistria.data.local.CustomGoalEntity
import com.mistrialog.fieldsofmistria.data.model.MistriaConstants
import com.mistrialog.fieldsofmistria.data.model.cleanGrowthSummary
import com.mistrialog.fieldsofmistria.data.model.cleanNote
import com.mistrialog.fieldsofmistria.data.model.formattedProfit
import com.mistrialog.fieldsofmistria.ui.components.AnimatedGradientProgressBar
import com.mistrialog.fieldsofmistria.ui.components.CheckableGlassRow
import com.mistrialog.fieldsofmistria.ui.components.GlassCard
import com.mistrialog.fieldsofmistria.ui.components.SectionHeader
import com.mistrialog.fieldsofmistria.ui.components.SpringHeartsRow
import com.mistrialog.fieldsofmistria.ui.components.VillagerAvatarBadge
import com.mistrialog.fieldsofmistria.ui.theme.LocalMistriaGlass
import com.mistrialog.fieldsofmistria.ui.viewmodel.MistriaUiState
import kotlin.math.roundToInt

private enum class ChecklistKind(
    val title: String,
    val emoji: String,
    val subtitle: String,
) {
    FISH("Fish wing", "🐟", "Museum catches"),
    CHARACTERS("Characters", "💜", "Hearts & gifts"),
    INSECTS("Insects wing", "🦋", "Bugs & weather"),
    FLORA("Flora wing", "🌸", "Forage & crops"),
    ARCHAEOLOGY("Archaeology", "🏺", "Relics & gems"),
    CROPS("Crops", "🌱", "Seasonal profit"),
    MINES("The Mines", "⛏️", "Floors 1–100"),
    REPAIRS("Town repairs", "🔨", "Story & quests"),
    TOOLS("Tools & forge", "⚒️", "Worn to Mistril"),
    SPELLS("Dragon magic", "🐉", "Caldarus spells"),
    GOALS("My goals", "📌", "Custom notes"),
}

private data class ChecklistSummaryCardData(
    val kind: ChecklistKind,
    val countLabel: String,
    val progress: Float,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChecklistsScreen(
    uiState: MistriaUiState,
    gridState: LazyGridState,
    bottomPadding: Dp,
    onToggleMuseumItem: (String) -> Unit,
    onToggleQuest: (String) -> Unit,
    onToggleSpell: (String) -> Unit,
    onUpdateMineFloor: (String, Int) -> Unit,
    onUpdateToolTier: (String, String) -> Unit,
    onSetHearts: (String, Int) -> Unit,
    onToggleDailyGift: (String) -> Unit,
    onResetDailyGifts: () -> Unit,
    onSetSpouse: (String) -> Unit,
    onToggleGoal: (CustomGoalEntity) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onOpenNewGoal: () -> Unit,
) {
    val save = uiState.activeSave
    val catalog = uiState.catalog
    val scheme = MaterialTheme.colorScheme
    val glass = LocalMistriaGlass.current

    var activeDetailName by rememberSaveable { mutableStateOf<String?>(null) }
    val activeDetail = remember(activeDetailName) {
        ChecklistKind.entries.firstOrNull { it.name == activeDetailName }
    }

    // Native predictive back returns from detail drill-down to grid
    BackHandler(enabled = activeDetail != null) {
        activeDetailName = null
    }

    val summaryCards by remember(catalog, save, uiState.goals) {
        derivedStateOf {
            fun museumProgress(category: String): Pair<String, Float> {
                val all = catalog.museumItems.filter { it.category == category }
                val done = all.count { it.id in save.donatedMuseum }
                return "$done / ${all.size}" to if (all.isNotEmpty()) done.toFloat() / all.size else 0f
            }

            val (fishLbl, fishPct) = museumProgress("Fish")
            val (bugLbl, bugPct) = museumProgress("Insects")
            val (floraLbl, floraPct) = museumProgress("Flora")
            val (archLbl, archPct) = museumProgress("Archaeology")

            val highHearts = catalog.villagers.count { (save.villagerHearts[it.id] ?: 0) >= 8 }
            val maxFloor = save.mineFloors.values.maxOrNull() ?: 0
            val doneQuests = catalog.quests.count { it.id in save.completedQuests }
            val toolSteps = MistriaConstants.TOOL_DEFS.sumOf { (key, _, _) ->
                MistriaConstants.TOOL_TIERS.indexOf(save.toolTiers[key] ?: "Worn").coerceAtLeast(0)
            }
            val maxToolSteps = MistriaConstants.TOOL_DEFS.size * (MistriaConstants.TOOL_TIERS.size - 1)
            val unlockedSpells = catalog.dragonSpells.count { it.id in save.unlockedSpells }
            val doneGoals = uiState.goals.count { it.done }

            listOf(
                ChecklistSummaryCardData(ChecklistKind.FISH, fishLbl, fishPct),
                ChecklistSummaryCardData(
                    ChecklistKind.CHARACTERS,
                    "$highHearts / ${catalog.villagers.size} at 8❤",
                    if (catalog.villagers.isNotEmpty()) highHearts.toFloat() / catalog.villagers.size else 0f,
                ),
                ChecklistSummaryCardData(ChecklistKind.INSECTS, bugLbl, bugPct),
                ChecklistSummaryCardData(ChecklistKind.FLORA, floraLbl, floraPct),
                ChecklistSummaryCardData(ChecklistKind.ARCHAEOLOGY, archLbl, archPct),
                ChecklistSummaryCardData(ChecklistKind.CROPS, "${catalog.crops.size} crops", 1f),
                ChecklistSummaryCardData(ChecklistKind.MINES, "Floor $maxFloor / 100", maxFloor / 100f),
                ChecklistSummaryCardData(
                    ChecklistKind.REPAIRS,
                    "$doneQuests / ${catalog.quests.size}",
                    if (catalog.quests.isNotEmpty()) doneQuests.toFloat() / catalog.quests.size else 0f,
                ),
                ChecklistSummaryCardData(
                    ChecklistKind.TOOLS,
                    "${((toolSteps.toFloat() / maxToolSteps.coerceAtLeast(1)) * 100).roundToInt()}% forged",
                    toolSteps.toFloat() / maxToolSteps.coerceAtLeast(1),
                ),
                ChecklistSummaryCardData(
                    ChecklistKind.SPELLS,
                    "$unlockedSpells / ${catalog.dragonSpells.size}",
                    if (catalog.dragonSpells.isNotEmpty()) unlockedSpells.toFloat() / catalog.dragonSpells.size else 0f,
                ),
                ChecklistSummaryCardData(
                    ChecklistKind.GOALS,
                    "$doneGoals / ${uiState.goals.size} done",
                    if (uiState.goals.isNotEmpty()) doneGoals.toFloat() / uiState.goals.size else 0f,
                ),
            )
        }
    }

    AnimatedContent(
        targetState = activeDetail,
        transitionSpec = { fadeIn(spring(stiffness = Spring.StiffnessMedium)) togetherWith fadeOut() },
        label = "checklistsDetailSwitch",
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) { detail ->
        if (detail == null) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = bottomPadding + 88.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(
                    key = "checklists_header",
                    span = { GridItemSpan(2) },
                ) {
                    SectionHeader(
                        title = "Checklists",
                        trailing = "${save.donatedMuseum.size}/${catalog.museumItems.size} Museum",
                    )
                }

                items(
                    items = summaryCards,
                    key = { it.kind.name },
                ) { card ->
                    GlassCard(
                        cornerRadius = 20.dp,
                        onClick = { activeDetailName = card.kind.name },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(glass.medallionBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(text = card.kind.emoji, fontSize = 18.sp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = card.kind.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = card.kind.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Text(
                                text = card.countLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.primary,
                            )
                            AnimatedGradientProgressBar(progress = card.progress, height = 6.dp)
                        }
                    }
                }
            }
        } else {
            ChecklistDetailView(
                kind = detail,
                uiState = uiState,
                bottomPadding = bottomPadding,
                onBack = { activeDetailName = null },
                onToggleMuseumItem = onToggleMuseumItem,
                onToggleQuest = onToggleQuest,
                onToggleSpell = onToggleSpell,
                onUpdateMineFloor = onUpdateMineFloor,
                onUpdateToolTier = onUpdateToolTier,
                onSetHearts = onSetHearts,
                onToggleDailyGift = onToggleDailyGift,
                onResetDailyGifts = onResetDailyGifts,
                onSetSpouse = onSetSpouse,
                onToggleGoal = onToggleGoal,
                onDeleteGoal = onDeleteGoal,
                onOpenNewGoal = onOpenNewGoal,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChecklistDetailView(
    kind: ChecklistKind,
    uiState: MistriaUiState,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onToggleMuseumItem: (String) -> Unit,
    onToggleQuest: (String) -> Unit,
    onToggleSpell: (String) -> Unit,
    onUpdateMineFloor: (String, Int) -> Unit,
    onUpdateToolTier: (String, String) -> Unit,
    onSetHearts: (String, Int) -> Unit,
    onToggleDailyGift: (String) -> Unit,
    onResetDailyGifts: () -> Unit,
    onSetSpouse: (String) -> Unit,
    onToggleGoal: (CustomGoalEntity) -> Unit,
    onDeleteGoal: (Long) -> Unit,
    onOpenNewGoal: () -> Unit,
) {
    val save = uiState.activeSave
    val catalog = uiState.catalog
    val scheme = MaterialTheme.colorScheme
    val glass = LocalMistriaGlass.current

    var missingOnly by rememberSaveable(kind) { mutableStateOf(false) }
    var romanceOnly by rememberSaveable(kind) { mutableStateOf(false) }
    var seasonFilter by rememberSaveable(kind) { mutableStateOf("All") }

    Column(modifier = Modifier.fillMaxSize()) {
        // Detail Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(glass.glassSurfaceElevated),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to checklists",
                    tint = scheme.onSurface,
                )
            }
            Text(
                text = "${kind.emoji} ${kind.title}",
                style = MaterialTheme.typography.headlineSmall,
                color = scheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (kind == ChecklistKind.CHARACTERS && save.villagerGiftedToday.isNotEmpty()) {
                FilledTonalButton(
                    onClick = onResetDailyGifts,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Reset gifts", style = MaterialTheme.typography.labelMedium)
                }
            }
            if (kind == ChecklistKind.GOALS) {
                FilledTonalButton(
                    onClick = onOpenNewGoal,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("New", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Contextual Filters
        if (kind in listOf(
                ChecklistKind.FISH,
                ChecklistKind.INSECTS,
                ChecklistKind.FLORA,
                ChecklistKind.ARCHAEOLOGY,
                ChecklistKind.REPAIRS,
                ChecklistKind.SPELLS,
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = missingOnly,
                    onClick = { missingOnly = !missingOnly },
                    label = { Text("Missing only") },
                )
                if (kind in listOf(ChecklistKind.FISH, ChecklistKind.INSECTS, ChecklistKind.FLORA)) {
                    FilterChip(
                        selected = seasonFilter == save.season,
                        onClick = {
                            seasonFilter = if (seasonFilter == save.season) "All" else save.season
                        },
                        label = { Text("In ${save.season}") },
                    )
                }
            }
        } else if (kind == ChecklistKind.CHARACTERS) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = romanceOnly,
                    onClick = { romanceOnly = !romanceOnly },
                    label = { Text("Romanceable (12)") },
                )
                FilterChip(
                    selected = missingOnly,
                    onClick = { missingOnly = !missingOnly },
                    label = { Text("Not gifted today") },
                )
            }
        } else if (kind == ChecklistKind.CROPS) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                (listOf("All") + MistriaConstants.SEASONS).forEach { s ->
                    FilterChip(
                        selected = seasonFilter == s,
                        onClick = { seasonFilter = s },
                        label = { Text(if (s == "All") "All" else s.take(3)) },
                    )
                }
            }
        }

        // Detail LazyColumn
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 6.dp,
                bottom = bottomPadding + 88.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (kind) {
                ChecklistKind.FISH,
                ChecklistKind.INSECTS,
                ChecklistKind.FLORA,
                ChecklistKind.ARCHAEOLOGY -> {
                    val category = when (kind) {
                        ChecklistKind.FISH -> "Fish"
                        ChecklistKind.INSECTS -> "Insects"
                        ChecklistKind.FLORA -> "Flora"
                        else -> "Archaeology"
                    }
                    val filtered = catalog.museumItems.filter { m ->
                        m.category == category &&
                            (!missingOnly || m.id !in save.donatedMuseum) &&
                            (seasonFilter == "All" || seasonFilter in m.seasons || "Any" in m.seasons)
                    }
                    items(items = filtered, key = { it.id }) { m ->
                        CheckableGlassRow(
                            title = m.name,
                            subtitle = "${m.setName} • ${m.seasons.joinToString("/")} • ${m.location}",
                            accentLine = "${m.weather} • ${m.rarity}",
                            leadingEmoji = MistriaConstants.museumEmoji(m.category, m.name),
                            checked = m.id in save.donatedMuseum,
                            onToggle = { onToggleMuseumItem(m.id) },
                        )
                    }
                }

                ChecklistKind.CHARACTERS -> {
                    val filtered = catalog.villagers.filter { v ->
                        (!romanceOnly || v.romanceable) &&
                            (!missingOnly || v.id !in save.villagerGiftedToday)
                    }
                    items(items = filtered, key = { it.id }) { v ->
                        val hearts = save.villagerHearts[v.id] ?: 0
                        val gifted = v.id in save.villagerGiftedToday
                        val isSpouse = save.marriedTo == v.id
                        GlassCard(completed = isSpouse, cornerRadius = 18.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    VillagerAvatarBadge(
                                        name = v.name,
                                        accentHex = v.accentColor,
                                        size = 48.dp,
                                        villagerId = v.id,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = v.name + if (isSpouse) " 💍" else "",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = scheme.onSurface,
                                            )
                                            if (v.romanceable) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Favorite,
                                                    contentDescription = "Romanceable",
                                                    tint = glass.heartFilled,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${v.role} • 🎂 ${v.birthdaySeason} ${v.birthdayDay}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = "Easy: ${v.easyGift} • Loved: ${v.lovedGifts.take(2).joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = scheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { onToggleDailyGift(v.id) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = if (gifted) "Gifted ✓" else "Gift",
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                                SpringHeartsRow(
                                    hearts = hearts,
                                    onSetHearts = { onSetHearts(v.id, it) },
                                )
                                if (v.romanceable) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isSpouse) scheme.primary else scheme.secondaryContainer,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable {
                                                    onSetSpouse(if (isSpouse) "" else v.id)
                                                },
                                        ) {
                                            Text(
                                                text = if (isSpouse) "Partnered / Spouse 💍" else "Mark as Spouse",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSpouse) scheme.onPrimary else scheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ChecklistKind.CROPS -> {
                    val filtered = catalog.crops.filter {
                        seasonFilter == "All" || it.season == seasonFilter
                    }
                    items(items = filtered, key = { it.id }) { crop ->
                        GlassCard(cornerRadius = 16.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = crop.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = scheme.onSurface,
                                    )
                                    Text(
                                        text = "${crop.season} · ${crop.formattedProfit()}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = scheme.primary,
                                    )
                                }
                                Text(
                                    text = "Seed ${crop.seedCost}t → Sell ${crop.sellPrice}t · ${crop.cleanGrowthSummary()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                                Text(
                                    text = crop.cleanNote(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                ChecklistKind.MINES -> {
                    items(items = catalog.mineBiomes, key = { it.key }) { biome ->
                        val currentFloor = save.mineFloors[biome.key] ?: 0
                        val reachedMax = currentFloor >= biome.maxFloor
                        GlassCard(completed = reachedMax, cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "⛏️ ${biome.name}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = scheme.onSurface,
                                        )
                                        Text(
                                            text = "${biome.floorsLabel} • Ore: ${biome.ore} • Gem: ${biome.gem}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = scheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = "F$currentFloor / ${biome.maxFloor}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = scheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }

                                Slider(
                                    value = currentFloor.coerceIn(0, biome.maxFloor).toFloat(),
                                    onValueChange = { onUpdateMineFloor(biome.key, it.roundToInt()) },
                                    valueRange = 0f..biome.maxFloor.toFloat(),
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    FilledTonalButton(
                                        onClick = { onUpdateMineFloor(biome.key, (currentFloor - 5).coerceAtLeast(0)) },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 4.dp),
                                    ) {
                                        Text("-5")
                                    }
                                    FilledTonalButton(
                                        onClick = { onUpdateMineFloor(biome.key, (currentFloor + 5).coerceAtMost(biome.maxFloor)) },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(vertical = 4.dp),
                                    ) {
                                        Text("+5")
                                    }
                                    Button(
                                        onClick = { onUpdateMineFloor(biome.key, biome.maxFloor) },
                                        modifier = Modifier.weight(1.4f),
                                        contentPadding = PaddingValues(vertical = 4.dp),
                                    ) {
                                        Text("Reach F${biome.maxFloor}")
                                    }
                                }

                                Text(
                                    text = "${biome.sealLabel}: ${biome.unlockNote}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.primary,
                                )
                            }
                        }
                    }
                }

                ChecklistKind.REPAIRS -> {
                    val filtered = catalog.quests.filter { !missingOnly || it.id !in save.completedQuests }
                    items(items = filtered, key = { it.id }) { q ->
                        CheckableGlassRow(
                            title = q.title,
                            subtitle = "${q.category} • ${q.gate} • ${q.materials}",
                            accentLine = "Unlocks: ${q.unlocks}",
                            leadingEmoji = "🔨",
                            checked = q.id in save.completedQuests,
                            onToggle = { onToggleQuest(q.id) },
                        )
                    }
                }

                ChecklistKind.TOOLS -> {
                    items(items = MistriaConstants.TOOL_DEFS, key = { it.first }) { (key, label, hint) ->
                        val currentTier = save.toolTiers[key] ?: "Worn"
                        val isMax = currentTier == MistriaConstants.TOOL_TIERS.last()
                        GlassCard(completed = isMax, cornerRadius = 18.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column {
                                        Text(
                                            text = "⚒️ $label",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = scheme.onSurface,
                                        )
                                        Text(
                                            text = hint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        text = currentTier,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = scheme.primary,
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    MistriaConstants.TOOL_TIERS.forEach { tier ->
                                        val selected = tier == currentTier
                                        Surface(
                                            shape = CircleShape,
                                            color = if (selected) scheme.primary else scheme.surfaceVariant.copy(alpha = 0.65f),
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) scheme.primary else glass.glassBorder,
                                            ),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { onUpdateToolTier(key, tier) },
                                        ) {
                                            Text(
                                                text = tier,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) scheme.onPrimary else scheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ChecklistKind.SPELLS -> {
                    val filtered = catalog.dragonSpells.filter { !missingOnly || it.id !in save.unlockedSpells }
                    items(items = filtered, key = { it.id }) { spell ->
                        CheckableGlassRow(
                            title = spell.name,
                            subtitle = "${spell.manaCost} • ${spell.source}",
                            accentLine = spell.effect,
                            leadingEmoji = "🐉",
                            checked = spell.id in save.unlockedSpells,
                            onToggle = { onToggleSpell(spell.id) },
                        )
                    }
                }

                ChecklistKind.GOALS -> {
                    if (uiState.goals.isEmpty()) {
                        item(key = "goals_empty") {
                            GlassCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "No custom farm goals yet.",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = scheme.onSurface,
                                    )
                                    Text(
                                        text = "Pin seasonal reminders like planting strawberries, saving hardwood, or gifting Caldarus.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                    )
                                    Button(onClick = onOpenNewGoal) {
                                        Text("Add your first goal")
                                    }
                                }
                            }
                        }
                    } else {
                        items(items = uiState.goals, key = { "goal_${it.id}" }) { goal ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                CheckableGlassRow(
                                    title = goal.title,
                                    subtitle = buildString {
                                        append("${goal.category} • ${goal.season}")
                                        if (goal.notes.isNotBlank()) append(" — ${goal.notes}")
                                    },
                                    checked = goal.done,
                                    leadingEmoji = "📌",
                                    onToggle = { onToggleGoal(goal) },
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onDeleteGoal(goal.id) },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(glass.glassSurface),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete goal",
                                        tint = scheme.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
