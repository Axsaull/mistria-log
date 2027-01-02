package com.mistrialog.fieldsofmistria.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mistrialog.fieldsofmistria.data.model.CropData
import com.mistrialog.fieldsofmistria.data.model.MistriaConstants
import com.mistrialog.fieldsofmistria.data.model.MistriaQuestData
import com.mistrialog.fieldsofmistria.data.model.MuseumItemData
import com.mistrialog.fieldsofmistria.data.model.SealItemData
import com.mistrialog.fieldsofmistria.data.model.VillagerData
import com.mistrialog.fieldsofmistria.data.model.cleanGrowthSummary
import com.mistrialog.fieldsofmistria.data.model.cleanNote
import com.mistrialog.fieldsofmistria.data.model.formattedProfit
import com.mistrialog.fieldsofmistria.ui.components.CheckableGlassRow
import com.mistrialog.fieldsofmistria.ui.components.GlassCard
import com.mistrialog.fieldsofmistria.ui.components.SectionHeader
import com.mistrialog.fieldsofmistria.ui.components.SpringHeartsRow
import com.mistrialog.fieldsofmistria.ui.components.VillagerAvatarBadge
import com.mistrialog.fieldsofmistria.ui.theme.LocalMistriaGlass
import com.mistrialog.fieldsofmistria.ui.viewmodel.MistriaUiState

private enum class SearchCategory(val label: String) {
    ALL("All"),
    CHARACTERS("Characters"),
    FISH("Fish"),
    INSECTS("Insects"),
    FLORA("Flora"),
    ARCHAEOLOGY("Archaeology"),
    SEALS("Seals"),
    REPAIRS("Town Repairs"),
    CROPS("Crops"),
}

private sealed interface SearchHit {
    val stableKey: String

    data class VillagerHit(val data: VillagerData) : SearchHit {
        override val stableKey = "v_${data.id}"
    }

    data class MuseumHit(val data: MuseumItemData) : SearchHit {
        override val stableKey = "m_${data.id}"
    }

    data class SealHit(val bundleName: String, val data: SealItemData) : SearchHit {
        override val stableKey = "s_${data.id}"
    }

    data class QuestHit(val data: MistriaQuestData) : SearchHit {
        override val stableKey = "q_${data.id}"
    }

    data class CropHit(val data: CropData) : SearchHit {
        override val stableKey = "c_${data.id}"
    }
}

@Composable
fun SearchScreen(
    uiState: MistriaUiState,
    listState: LazyListState,
    bottomPadding: Dp,
    onToggleSealItem: (String) -> Unit,
    onToggleMuseumItem: (String) -> Unit,
    onToggleQuest: (String) -> Unit,
    onSetHearts: (String, Int) -> Unit,
) {
    val catalog = uiState.catalog
    val save = uiState.activeSave
    val scheme = MaterialTheme.colorScheme
    val glass = LocalMistriaGlass.current

    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategoryName by rememberSaveable { mutableStateOf(SearchCategory.ALL.name) }
    val selectedCategory = remember(selectedCategoryName) {
        SearchCategory.entries.firstOrNull { it.name == selectedCategoryName } ?: SearchCategory.ALL
    }
    var expandedVillagerId by rememberSaveable { mutableStateOf<String?>(null) }

    val allSealHits = remember(catalog.sealGroups) {
        catalog.sealGroups.flatMap { group ->
            group.bundles.flatMap { bundle ->
                bundle.items.map { SearchHit.SealHit(bundle.name, it) }
            }
        }
    }

    val filteredHits by remember(query, selectedCategory, catalog, allSealHits) {
        derivedStateOf {
            val q = query.trim().lowercase()
            val results = mutableListOf<SearchHit>()

            if (selectedCategory == SearchCategory.ALL || selectedCategory == SearchCategory.CHARACTERS) {
                catalog.villagers.forEach { v ->
                    if (q.isEmpty() ||
                        q in v.name.lowercase() ||
                        q in v.role.lowercase() ||
                        q in v.easyGift.lowercase() ||
                        v.lovedGifts.any { q in it.lowercase() } ||
                        q in v.birthdaySeason.lowercase()
                    ) {
                        results.add(SearchHit.VillagerHit(v))
                    }
                }
            }

            if (selectedCategory in listOf(
                    SearchCategory.ALL,
                    SearchCategory.FISH,
                    SearchCategory.INSECTS,
                    SearchCategory.FLORA,
                    SearchCategory.ARCHAEOLOGY,
                )
            ) {
                catalog.museumItems.forEach { m ->
                    val catMatch = when (selectedCategory) {
                        SearchCategory.FISH -> m.category == "Fish"
                        SearchCategory.INSECTS -> m.category == "Insects"
                        SearchCategory.FLORA -> m.category == "Flora"
                        SearchCategory.ARCHAEOLOGY -> m.category == "Archaeology"
                        else -> true
                    }
                    if (catMatch && (q.isEmpty() ||
                            q in m.name.lowercase() ||
                            q in m.setName.lowercase() ||
                            q in m.location.lowercase() ||
                            m.seasons.any { q in it.lowercase() }
                        )
                    ) {
                        results.add(SearchHit.MuseumHit(m))
                    }
                }
            }

            if (selectedCategory == SearchCategory.ALL || selectedCategory == SearchCategory.SEALS) {
                allSealHits.forEach { hit ->
                    if (q.isEmpty() ||
                        q in hit.data.name.lowercase() ||
                        q in hit.bundleName.lowercase() ||
                        q in hit.data.source.lowercase()
                    ) {
                        results.add(hit)
                    }
                }
            }

            if (selectedCategory == SearchCategory.ALL || selectedCategory == SearchCategory.REPAIRS) {
                catalog.quests.forEach { quest ->
                    if (q.isEmpty() ||
                        q in quest.title.lowercase() ||
                        q in quest.materials.lowercase() ||
                        q in quest.unlocks.lowercase()
                    ) {
                        results.add(SearchHit.QuestHit(quest))
                    }
                }
            }

            if (selectedCategory == SearchCategory.ALL || selectedCategory == SearchCategory.CROPS) {
                catalog.crops.forEach { crop ->
                    if (q.isEmpty() ||
                        q in crop.name.lowercase() ||
                        q in crop.season.lowercase() ||
                        q in crop.note.lowercase()
                    ) {
                        results.add(SearchHit.CropHit(crop))
                    }
                }
            }

            results
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        // Pinned frosted search header + tinted category chips
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionHeader(
                title = "Mistria Index",
                trailing = "${filteredHits.size} results",
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                placeholder = {
                    Text("Search villagers, loved gifts, fish, seals, crops…")
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = glass.glassSurfaceElevated,
                    unfocusedContainerColor = glass.glassSurface,
                    focusedBorderColor = scheme.primary,
                    unfocusedBorderColor = glass.glassBorder,
                ),
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 10.dp),
        ) {
            items(
                items = SearchCategory.entries,
                key = { it.name },
            ) { cat ->
                val selected = cat == selectedCategory
                val (tintBg, tintFg) = categoryTint(cat)
                val bg by animateColorAsState(
                    targetValue = if (selected) tintBg else glass.glassSurface,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "chip_${cat.name}",
                )
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { selectedCategoryName = cat.name },
                    shape = CircleShape,
                    color = bg,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) tintFg.copy(alpha = 0.5f) else glass.glassBorder,
                    ),
                ) {
                    Text(
                        text = cat.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) tintFg else scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }

        // Instant filtered LazyColumn
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = bottomPadding + 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (filteredHits.isEmpty()) {
                item(key = "search_empty") {
                    GlassCard {
                        Text(
                            text = "No matches for \"$query\" in ${selectedCategory.label}. Try searching a loved gift like \"Ruby\" or \"Strawberry\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(
                    items = filteredHits,
                    key = { it.stableKey },
                    contentType = { it::class.simpleName },
                ) { hit ->
                    when (hit) {
                        is SearchHit.VillagerHit -> {
                            val v = hit.data
                            val expanded = expandedVillagerId == v.id
                            val hearts = save.villagerHearts[v.id] ?: 0
                            ExpandableVillagerCard(
                                villager = v,
                                hearts = hearts,
                                expanded = expanded,
                                onToggleExpand = {
                                    expandedVillagerId = if (expanded) null else v.id
                                },
                                onSetHearts = { onSetHearts(v.id, it) },
                            )
                        }

                        is SearchHit.MuseumHit -> {
                            val m = hit.data
                            CheckableGlassRow(
                                title = m.name,
                                subtitle = "${m.category} (${m.setName}) • ${m.seasons.joinToString("/")} • ${m.location}",
                                accentLine = "${m.weather} • ${m.rarity}",
                                leadingEmoji = MistriaConstants.museumEmoji(m.category, m.name),
                                checked = m.id in save.donatedMuseum,
                                onToggle = { onToggleMuseumItem(m.id) },
                            )
                        }

                        is SearchHit.SealHit -> {
                            val s = hit.data
                            CheckableGlassRow(
                                title = s.name + (s.qty?.let { " ×$it" } ?: ""),
                                subtitle = "${hit.bundleName} • ${s.source}",
                                accentLine = "Seasons: ${s.seasons.joinToString(", ")}",
                                leadingEmoji = s.emoji,
                                checked = s.id in save.completedSeals,
                                onToggle = { onToggleSealItem(s.id) },
                            )
                        }

                        is SearchHit.QuestHit -> {
                            val q = hit.data
                            CheckableGlassRow(
                                title = q.title,
                                subtitle = "${q.category} • ${q.materials}",
                                accentLine = "Unlocks: ${q.unlocks}",
                                leadingEmoji = "🔨",
                                checked = q.id in save.completedQuests,
                                onToggle = { onToggleQuest(q.id) },
                            )
                        }

                        is SearchHit.CropHit -> {
                            val c = hit.data
                            val profitText = c.formattedProfit()
                            GlassCard(cornerRadius = 16.dp) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "${c.name} (${c.season})",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = scheme.onSurface,
                                            )
                                            Text(
                                                text = profitText,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = scheme.primary,
                                            )
                                        }
                                        Text(
                                            text = "Seed ${c.seedCost}t → Sell ${c.sellPrice}t · ${c.cleanGrowthSummary()}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = c.cleanNote(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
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
}

@Composable
private fun ExpandableVillagerCard(
    villager: VillagerData,
    hearts: Int,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onSetHearts: (Int) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val glass = LocalMistriaGlass.current
    GlassCard(
        cornerRadius = 18.dp,
        onClick = onToggleExpand,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                VillagerAvatarBadge(
                    name = villager.name,
                    accentHex = villager.accentColor,
                    size = 46.dp,
                    villagerId = villager.id,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = villager.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = scheme.onSurface,
                        )
                        if (villager.romanceable) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = "Romanceable",
                                tint = glass.heartFilled,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                    Text(
                        text = "${villager.role} • 🎂 ${villager.birthdaySeason} ${villager.birthdayDay} • $hearts❤",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Easy gift: ${villager.easyGift}",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = scheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Loved Gifts: ${villager.lovedGifts.joinToString(" • ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = "Schedule: ${villager.schedule}",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                    SpringHeartsRow(hearts = hearts, onSetHearts = onSetHearts)
                }
            }
        }
    }
}

@Composable
private fun categoryTint(cat: SearchCategory): Pair<Color, Color> {
    val glass = LocalMistriaGlass.current
    val scheme = MaterialTheme.colorScheme
    return when (cat) {
        SearchCategory.ALL -> scheme.primaryContainer to scheme.onPrimaryContainer
        SearchCategory.CHARACTERS -> glass.catVillagersBg to glass.catVillagersFg
        SearchCategory.FISH -> glass.catFishBg to glass.catFishFg
        SearchCategory.INSECTS -> glass.catInsectsBg to glass.catInsectsFg
        SearchCategory.FLORA -> glass.catFloraBg to glass.catFloraFg
        SearchCategory.ARCHAEOLOGY -> glass.catArchBg to glass.catArchFg
        SearchCategory.SEALS -> glass.catSealsBg to glass.catSealsFg
        SearchCategory.REPAIRS -> glass.catQuestsBg to glass.catQuestsFg
        SearchCategory.CROPS -> glass.catInsectsBg to glass.catInsectsFg
    }
}
