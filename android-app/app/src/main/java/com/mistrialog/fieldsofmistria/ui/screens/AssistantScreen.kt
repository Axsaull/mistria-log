package com.mistrialog.fieldsofmistria.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mistrialog.fieldsofmistria.ui.components.AnimatedGradientProgressBar
import com.mistrialog.fieldsofmistria.ui.components.GlassCard
import com.mistrialog.fieldsofmistria.ui.components.SectionHeader
import com.mistrialog.fieldsofmistria.ui.components.VillagerAvatarBadge
import com.mistrialog.fieldsofmistria.ui.theme.LocalMistriaGlass
import com.mistrialog.fieldsofmistria.ui.theme.ThemeMode
import com.mistrialog.fieldsofmistria.ui.viewmodel.MistriaUiState

@Composable
fun AssistantScreen(
    uiState: MistriaUiState,
    listState: LazyListState,
    bottomPadding: Dp,
    hasGeminiKey: Boolean,
    onSetThemeMode: (ThemeMode) -> Unit,
    onOpenSaveManager: () -> Unit,
    onOpenCaldarusChat: () -> Unit,
    onSaveGeminiKey: (String) -> Unit,
) {
    val save = uiState.activeSave
    val rank = uiState.townRank
    val scheme = MaterialTheme.colorScheme
    val glass = LocalMistriaGlass.current
    var showKeyDialog by androidx.compose.runtime.saveable.rememberSaveable {
        androidx.compose.runtime.mutableStateOf(false)
    }
    var keyDraft by androidx.compose.runtime.saveable.rememberSaveable {
        androidx.compose.runtime.mutableStateOf("")
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "asst_header", contentType = "header") {
            SectionHeader(title = "Mistria Assistant", trailing = "Native v2.3.0")
        }

        // Ask Caldarus (Gemini AI) Hero Card
        item(key = "asst_caldarus_ai", contentType = "caldarus_ai") {
            GlassCard(
                elevated = true,
                cornerRadius = 24.dp,
                onClick = onOpenCaldarusChat,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        VillagerAvatarBadge(
                            name = "Caldarus",
                            villagerId = "caldarus",
                            accentHex = "#2ea86f",
                            size = 54.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "✨ Ask Caldarus",
                                style = MaterialTheme.typography.titleLarge,
                                color = scheme.onSurface,
                            )
                            Text(
                                text = "Save-aware Gemini chat, hands-free checklist logging, gift matching & screen scanning.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (hasGeminiKey) glass.glassCompleteBg else scheme.tertiaryContainer,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable { showKeyDialog = true },
                        ) {
                            Text(
                                text = if (hasGeminiKey) "🔑 Key saved on device ✓" else "🔑 Tap to add Gemini API Key",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (hasGeminiKey) glass.glassCompleteFg else scheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                        FilledTonalButton(onClick = onOpenCaldarusChat) {
                            Text("Chat")
                        }
                    }
                }
            }
        }

        // Elevated Town Rank Card
        item(key = "asst_town_rank", contentType = "town_rank") {
            GlassCard(elevated = true, cornerRadius = 24.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(scheme.primary, scheme.secondary)
                                    )
                                )
                                .border(2.dp, glass.glassHighlightTop, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = rank.rankShort,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = scheme.onPrimary,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${rank.rankName} Star Town",
                                style = MaterialTheme.typography.headlineSmall,
                                color = scheme.onSurface,
                            )
                            Text(
                                text = "Renown Index ${rank.rankLevel}/100 • ${rank.nextRankLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }

                    RankPillarRow(label = "Town Repairs & Quests", percent = rank.repairsPercent)
                    RankPillarRow(label = "Museum Wing Donations", percent = rank.museumPercent)
                    RankPillarRow(label = "Mines Depth & Seals", percent = rank.minesPercent)
                    RankPillarRow(label = "Tools, Spells & Hearts", percent = rank.masteryPercent)
                }
            }
        }

        // Offline Farm Saves Card
        item(key = "asst_saves", contentType = "saves_card") {
            GlassCard(cornerRadius = 22.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = save.farmName,
                                style = MaterialTheme.typography.titleMedium,
                                color = scheme.onSurface,
                            )
                            Text(
                                text = "Farmer ${save.farmerName} • ${save.season} ${save.day}, Year ${save.year}",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        FilledTonalButton(onClick = onOpenSaveManager) {
                            Text("Switch (${uiState.saves.size})")
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = scheme.secondaryContainer.copy(alpha = 0.7f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OfflineBolt,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "0ms Local Room SQLite • 100% Offline Ready",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }
        }

        // Appearance Theme Mode Selector (Auto / Light / Dark)
        item(key = "asst_appearance", contentType = "appearance_card") {
            GlassCard(cornerRadius = 22.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = "Caldarus Grove (Dark) & Sunlit Mistria Meadow (Light) with edge-to-edge glass.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(scheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ThemeSegment(
                            label = "Auto",
                            icon = Icons.Rounded.PhoneAndroid,
                            selected = uiState.themeMode == ThemeMode.SYSTEM,
                            onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                            modifier = Modifier.weight(1f),
                        )
                        ThemeSegment(
                            label = "Light",
                            icon = Icons.Rounded.LightMode,
                            selected = uiState.themeMode == ThemeMode.LIGHT,
                            onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                            modifier = Modifier.weight(1f),
                        )
                        ThemeSegment(
                            label = "Dark",
                            icon = Icons.Rounded.DarkMode,
                            selected = uiState.themeMode == ThemeMode.DARK,
                            onClick = { onSetThemeMode(ThemeMode.DARK) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Native Architecture & Bundled Data Summary
        item(key = "asst_about", contentType = "about_card") {
            GlassCard(cornerRadius = 22.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storage,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Mistria Log v2.3.0 Native",
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface,
                        )
                    }
                    Text(
                        text = "Built 100% natively in Kotlin, Jetpack Compose, Material 3, Room SQLite, Jetpack DataStore, and Baseline Profiles — zero WebView.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Bundled Fields of Mistria 1.0 Almanac: ${uiState.catalog.villagers.size} villagers • " +
                            "${uiState.catalog.museumItems.size} museum items • " +
                            "${uiState.catalog.quests.size} town quests • " +
                            "${uiState.catalog.crops.size} crops • " +
                            "${uiState.catalog.mineBiomes.size} mine biomes.",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary,
                    )
                }
            }
        }
    }

    if (showKeyDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showKeyDialog = false },
            containerColor = scheme.surfaceContainerHigh,
            title = {
                Text(if (hasGeminiKey) "Update Gemini API Key" else "Add Gemini API Key")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Saved locally on your device in DataStore (never stored on Cloud Run). Create or manage your key at aistudio.google.com/apikey.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = keyDraft,
                        onValueChange = { keyDraft = it },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        shape = RoundedCornerShape(14.dp),
                        placeholder = { Text("Paste Gemini API key…") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        if (keyDraft.isNotBlank()) {
                            onSaveGeminiKey(keyDraft.trim())
                            keyDraft = ""
                            showKeyDialog = false
                        }
                    },
                    enabled = keyDraft.isNotBlank(),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (hasGeminiKey) {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                onSaveGeminiKey("")
                                keyDraft = ""
                                showKeyDialog = false
                            }
                        ) {
                            Text("Clear", color = scheme.error)
                        }
                    }
                    androidx.compose.material3.TextButton(onClick = { showKeyDialog = false }) {
                        Text("Cancel")
                    }
                }
            },
        )
    }
}

@Composable
private fun RankPillarRow(
    label: String,
    percent: Int,
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurface,
            )
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.primary,
            )
        }
        AnimatedGradientProgressBar(progress = percent / 100f, height = 6.dp)
    }
}

@Composable
private fun ThemeSegment(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val glass = LocalMistriaGlass.current
    val bg by animateColorAsState(
        targetValue = if (selected) scheme.primary else androidx.compose.ui.graphics.Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "themeSeg_$label",
    )
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = if (selected) BorderStroke(1.dp, glass.glassHighlightTop) else null,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = " $label",
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                fontSize = 13.sp,
            )
        }
    }
}
