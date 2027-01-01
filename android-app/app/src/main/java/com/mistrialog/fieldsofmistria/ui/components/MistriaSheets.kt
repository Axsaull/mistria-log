package com.mistrialog.fieldsofmistria.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mistrialog.fieldsofmistria.data.local.FarmSaveEntity
import com.mistrialog.fieldsofmistria.data.model.MistriaConstants
import com.mistrialog.fieldsofmistria.data.model.MistriaStaticCatalog
import com.mistrialog.fieldsofmistria.data.repository.MistriaRepository

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickGoalBottomSheet(
    currentSeason: String,
    onDismiss: () -> Unit,
    onCreateGoal: (title: String, season: String, category: String, notes: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var season by remember { mutableStateOf(currentSeason) }
    var category by remember { mutableStateOf("Farming") }
    var notes by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "New goal",
                style = MaterialTheme.typography.headlineSmall,
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(120) },
                label = { Text("Goal title") },
                placeholder = { Text("e.g. Save spare Stone Loach for Water Seal") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = "Season",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                (listOf("All") + MistriaConstants.SEASONS).forEach { s ->
                    FilterChip(
                        selected = season == s,
                        onClick = { season = s },
                        label = { Text(if (s == "All") "Any" else s) },
                    )
                }
            }

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MistriaConstants.GOAL_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) },
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Notes (optional)") },
                placeholder = { Text("Weather, mine floor, or gift details") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onCreateGoal(title.trim(), season, category, notes.trim())
                            onDismiss()
                        }
                    },
                    enabled = title.isNotBlank(),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Text("Add goal")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveManagerBottomSheet(
    saves: List<FarmSaveEntity>,
    activeSave: FarmSaveEntity,
    catalog: MistriaStaticCatalog,
    onDismiss: () -> Unit,
    onSelectSave: (Long) -> Unit,
    onRenameSave: (String, String) -> Unit,
    onCreateSave: (String, String) -> Unit,
    onDeleteSave: (Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editFarm by remember(activeSave.id) { mutableStateOf(activeSave.farmName) }
    var editFarmer by remember(activeSave.id) { mutableStateOf(activeSave.farmerName) }
    var newFarm by remember { mutableStateOf("") }
    var newFarmer by remember { mutableStateOf("") }
    var confirmDeleteId by remember { mutableStateOf<Long?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Farm saves",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "All saves are stored locally offline with instant 0ms updates.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = "Active farm",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = editFarm,
                    onValueChange = { editFarm = it.take(60) },
                    label = { Text("Farm name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = editFarmer,
                    onValueChange = { editFarmer = it.take(40) },
                    label = { Text("Farmer") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(
                    onClick = {
                        if (editFarm.isNotBlank() && editFarmer.isNotBlank()) {
                            onRenameSave(editFarm, editFarmer)
                            onDismiss()
                        }
                    },
                ) {
                    Text("Save changes")
                }
            }

            if (saves.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Your saves (${saves.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                saves.forEach { save ->
                    val rank = remember(save, catalog) {
                        MistriaRepository.calculateTownRank(save, catalog)
                    }
                    val isActive = save.id == activeSave.id
                    GlassCard(
                        completed = isActive,
                        cornerRadius = 14.dp,
                        onClick = {
                            onSelectSave(save.id)
                            onDismiss()
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${save.farmName} (${save.farmerName})",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "Year ${save.year}, ${save.season} ${save.day} · ${rank.rankName} Star (${rank.rankLevel}/100)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (saves.size > 1) {
                                if (confirmDeleteId == save.id) {
                                    Row {
                                        TextButton(onClick = { confirmDeleteId = null }) {
                                            Text("Keep")
                                        }
                                        TextButton(
                                            onClick = {
                                                onDeleteSave(save.id)
                                                confirmDeleteId = null
                                            }
                                        ) {
                                            Text("Delete", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                } else {
                                    IconButton(onClick = { confirmDeleteId = save.id }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete ${save.farmName}",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()
            Text(
                text = "New farm save",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = newFarm,
                    onValueChange = { newFarm = it.take(60) },
                    label = { Text("New farm") },
                    placeholder = { Text("Moonstone Meadow") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = newFarmer,
                    onValueChange = { newFarmer = it.take(40) },
                    label = { Text("Farmer") },
                    placeholder = { Text("Ari") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                OutlinedButton(
                    onClick = {
                        if (newFarm.isNotBlank() && newFarmer.isNotBlank()) {
                            onCreateSave(newFarm, newFarmer)
                            newFarm = ""
                            newFarmer = ""
                            onDismiss()
                        }
                    },
                    enabled = newFarm.isNotBlank() && newFarmer.isNotBlank(),
                ) {
                    Text("Create save")
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
