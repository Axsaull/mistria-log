package com.mistrialog.fieldsofmistria.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mistrialog.fieldsofmistria.data.model.SealBundleData
import com.mistrialog.fieldsofmistria.ui.components.AnimatedGradientProgressBar
import com.mistrialog.fieldsofmistria.ui.components.CheckableGlassRow
import com.mistrialog.fieldsofmistria.ui.components.GlassCard
import com.mistrialog.fieldsofmistria.ui.components.SectionHeader
import com.mistrialog.fieldsofmistria.ui.theme.LocalMistriaGlass
import com.mistrialog.fieldsofmistria.ui.viewmodel.MistriaUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SealsScreen(
    uiState: MistriaUiState,
    listState: LazyListState,
    bottomPadding: Dp,
    onToggleSealItem: (String) -> Unit,
) {
    val catalog = uiState.catalog
    val completed = uiState.activeSave.completedSeals
    val scheme = MaterialTheme.colorScheme
    val glass = LocalMistriaGlass.current

    var activeBundleId by rememberSaveable { mutableStateOf<String?>(null) }

    val totalBundles by remember(catalog.sealGroups) {
        derivedStateOf { catalog.sealGroups.sumOf { it.bundles.size } }
    }
    val completedBundles by remember(catalog.sealGroups, completed) {
        derivedStateOf {
            catalog.sealGroups.sumOf { group ->
                group.bundles.count { bundle ->
                    bundle.items.count { it.id in completed } >= bundle.requiredCount
                }
            }
        }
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
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "seals_summary", contentType = "seals_header") {
            GlassCard(elevated = true, cornerRadius = 22.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SectionHeader(
                        title = "Mines Seals & Key Sets",
                        trailing = "$completedBundles / $totalBundles complete",
                    )
                    Text(
                        text = "Tap any seal or museum wing tile to check off required offerings and track biome unlocks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                    AnimatedGradientProgressBar(
                        progress = if (totalBundles > 0) completedBundles.toFloat() / totalBundles else 0f,
                        height = 8.dp,
                    )
                }
            }
        }

        catalog.sealGroups.forEach { group ->
            val groupDone = group.bundles.count { b ->
                b.items.count { it.id in completed } >= b.requiredCount
            }
            item(key = "group_hdr_${group.id}", contentType = "group_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionHeader(
                        title = group.name,
                        trailing = "$groupDone / ${group.bundles.size}",
                    )
                    Text(
                        text = "Reward: ${group.unlockReward}",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.primary,
                    )
                }
            }

            val rows = group.bundles.chunked(3)
            items(
                items = rows,
                key = { row -> "row_${group.id}_${row.first().id}" },
                contentType = { "seal_grid_row" },
            ) { rowBundles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowBundles.forEach { bundle ->
                        SealBundleTile(
                            bundle = bundle,
                            completedIds = completed,
                            onClick = { activeBundleId = bundle.id },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(3 - rowBundles.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    // Bundle Offerings Bottom Sheet
    val selectedBundle = remember(activeBundleId, catalog.sealGroups) {
        catalog.sealGroups
            .asSequence()
            .flatMap { it.bundles.asSequence() }
            .firstOrNull { it.id == activeBundleId }
    }
    if (selectedBundle != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val doneCount = selectedBundle.items.count { it.id in completed }
        val isDone = doneCount >= selectedBundle.requiredCount

        ModalBottomSheet(
            onDismissRequest = { activeBundleId = null },
            sheetState = sheetState,
            containerColor = scheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedBundle.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = scheme.onSurface,
                        )
                        Text(
                            text = "Unlocks: ${selectedBundle.reward}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.primary,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isDone) glass.glassCompleteBg else scheme.secondaryContainer,
                    ) {
                        Text(
                            text = "$doneCount / ${selectedBundle.requiredCount}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isDone) glass.glassCompleteFg else scheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                AnimatedGradientProgressBar(
                    progress = if (selectedBundle.requiredCount > 0) {
                        doneCount.toFloat() / selectedBundle.requiredCount
                    } else 0f,
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    selectedBundle.items.forEach { item ->
                        CheckableGlassRow(
                            title = item.name + (item.qty?.let { " ×$it" } ?: ""),
                            subtitle = item.source,
                            accentLine = "Season: ${item.seasons.joinToString(", ")}",
                            leadingEmoji = item.emoji,
                            checked = item.id in completed,
                            onToggle = { onToggleSealItem(item.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SealBundleTile(
    bundle: SealBundleData,
    completedIds: Set<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMistriaGlass.current
    val scheme = MaterialTheme.colorScheme
    val doneCount = bundle.items.count { it.id in completedIds }
    val isComplete = doneCount >= bundle.requiredCount
    val remaining = (bundle.requiredCount - doneCount).coerceAtLeast(0)
    val leadEmoji = bundle.items.firstOrNull()?.emoji ?: "✨"

    val bg by animateColorAsState(
        targetValue = if (isComplete) glass.glassCompleteBg else glass.glassSurface,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "sealTileBg_${bundle.id}",
    )
    val border by animateColorAsState(
        targetValue = if (isComplete) glass.glassCompleteBorder else glass.glassBorder,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "sealTileBorder_${bundle.id}",
    )

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(glass.medallionBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = leadEmoji, fontSize = 22.sp)
                }
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (isComplete) scheme.primary else scheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isComplete) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Completed",
                            tint = scheme.onPrimary,
                            modifier = Modifier.size(12.dp),
                        )
                    } else {
                        Text(
                            text = "$remaining",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSecondaryContainer,
                        )
                    }
                }
            }

            Text(
                text = bundle.name,
                style = MaterialTheme.typography.labelMedium,
                color = if (isComplete) glass.glassCompleteFg else scheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = "$doneCount/${bundle.requiredCount}",
                style = MaterialTheme.typography.labelSmall,
                color = if (isComplete) glass.glassCompleteFg.copy(alpha = 0.85f) else scheme.onSurfaceVariant,
            )
        }
    }
}
