package com.mistrialog.fieldsofmistria.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mistrialog.fieldsofmistria.ui.components.CaldarusChatSheet
import com.mistrialog.fieldsofmistria.ui.components.MistriaBackdrop
import com.mistrialog.fieldsofmistria.ui.components.QuickGoalBottomSheet
import com.mistrialog.fieldsofmistria.ui.components.SaveManagerBottomSheet
import com.mistrialog.fieldsofmistria.ui.components.VillagerAvatarBadge
import com.mistrialog.fieldsofmistria.ui.screens.AssistantScreen
import com.mistrialog.fieldsofmistria.ui.screens.ChecklistsScreen
import com.mistrialog.fieldsofmistria.ui.screens.HomeScreen
import com.mistrialog.fieldsofmistria.ui.screens.SealsScreen
import com.mistrialog.fieldsofmistria.ui.screens.SearchScreen
import com.mistrialog.fieldsofmistria.ui.theme.LocalMistriaGlass
import com.mistrialog.fieldsofmistria.ui.viewmodel.MistriaUiState
import com.mistrialog.fieldsofmistria.ui.viewmodel.MistriaViewModel

enum class MistriaTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME("home", "Home", Icons.Rounded.Home),
    SEARCH("search", "Search", Icons.Rounded.Search),
    SEALS("seals", "Seals", Icons.Rounded.Shield),
    CHECKLISTS("checklists", "Checklists", Icons.Rounded.Checklist),
    ASSISTANT("assistant", "Assistant", Icons.Rounded.Settings),
}

@Composable
fun MistriaAppShell(
    uiState: MistriaUiState,
    viewModel: MistriaViewModel,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: MistriaTab.HOME.route
    val chatState by viewModel.chatState.collectAsStateWithLifecycle()
    val geminiApiKey by viewModel.geminiApiKey.collectAsStateWithLifecycle()
    val hasGeminiKey = geminiApiKey.isNotBlank()

    // Hoisted scroll states so switching tabs is instant & preserves exact scroll position
    val homeListState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val sealsListState = rememberLazyListState()
    val checklistsGridState = rememberLazyGridState()
    val assistantListState = rememberLazyListState()

    var showGoalSheet by rememberSaveable { mutableStateOf(false) }
    var showSaveSheet by rememberSaveable { mutableStateOf(false) }
    var showChatSheet by rememberSaveable { mutableStateOf(false) }
    var autoStartVoiceChat by rememberSaveable { mutableStateOf(false) }

    val showGoalFab = currentRoute == MistriaTab.HOME.route || currentRoute == MistriaTab.CHECKLISTS.route

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed true edge-to-edge Caldarus atmospheric backdrop behind status & nav bars
        MistriaBackdrop(season = uiState.activeSave.season)

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            floatingActionButton = {
                val glass = LocalMistriaGlass.current
                val scheme = MaterialTheme.colorScheme
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (showGoalFab) {
                        SmallFloatingActionButton(
                            onClick = { showGoalSheet = true },
                            containerColor = glass.glassSurfaceElevated,
                            contentColor = scheme.onSurface,
                            shape = CircleShape,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add new goal",
                            )
                        }
                    }

                    // Global Ask Caldarus + Voice Mic pill visible on every tab
                    Surface(
                        shape = CircleShape,
                        color = glass.glassSurfaceElevated,
                        border = BorderStroke(1.dp, scheme.primary.copy(alpha = 0.5f)),
                        shadowElevation = 8.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        autoStartVoiceChat = false
                                        showChatSheet = true
                                    }
                                    .padding(2.dp),
                            ) {
                                VillagerAvatarBadge(
                                    name = "Caldarus",
                                    villagerId = "caldarus",
                                    accentHex = "#2ea86f",
                                    size = 36.dp,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(scheme.primary)
                                    .clickable {
                                        autoStartVoiceChat = true
                                        showChatSheet = true
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Speak to Caldarus",
                                    tint = scheme.onPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {
                FloatingGlassBottomBar(
                    currentRoute = currentRoute,
                    onSelectTab = { tab ->
                        if (currentRoute != tab.route) {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                )
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = MistriaTab.HOME.route,
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(MistriaTab.HOME.route) {
                    HomeScreen(
                        uiState = uiState,
                        listState = homeListState,
                        bottomPadding = innerPadding.calculateBottomPadding(),
                        onStepDay = viewModel::stepDay,
                        onUpdateDate = viewModel::updateDate,
                        onOpenSaveManager = { showSaveSheet = true },
                        onOpenCaldarusChat = {
                            autoStartVoiceChat = false
                            showChatSheet = true
                        },
                        onToggleSealItem = viewModel::toggleSealItem,
                        onToggleGoal = viewModel::toggleGoal,
                        onSetHearts = viewModel::setVillagerHearts,
                        onToggleDailyGift = viewModel::toggleDailyGift,
                    )
                }
                composable(MistriaTab.SEARCH.route) {
                    SearchScreen(
                        uiState = uiState,
                        listState = searchListState,
                        bottomPadding = innerPadding.calculateBottomPadding(),
                        onToggleSealItem = viewModel::toggleSealItem,
                        onToggleMuseumItem = viewModel::toggleMuseumItem,
                        onToggleQuest = viewModel::toggleQuest,
                        onSetHearts = viewModel::setVillagerHearts,
                    )
                }
                composable(MistriaTab.SEALS.route) {
                    SealsScreen(
                        uiState = uiState,
                        listState = sealsListState,
                        bottomPadding = innerPadding.calculateBottomPadding(),
                        onToggleSealItem = viewModel::toggleSealItem,
                    )
                }
                composable(MistriaTab.CHECKLISTS.route) {
                    ChecklistsScreen(
                        uiState = uiState,
                        gridState = checklistsGridState,
                        bottomPadding = innerPadding.calculateBottomPadding(),
                        onToggleMuseumItem = viewModel::toggleMuseumItem,
                        onToggleQuest = viewModel::toggleQuest,
                        onToggleSpell = viewModel::toggleSpell,
                        onUpdateMineFloor = viewModel::updateMineFloor,
                        onUpdateToolTier = viewModel::updateToolTier,
                        onSetHearts = viewModel::setVillagerHearts,
                        onToggleDailyGift = viewModel::toggleDailyGift,
                        onResetDailyGifts = viewModel::resetDailyGifts,
                        onSetSpouse = viewModel::setSpouse,
                        onToggleGoal = viewModel::toggleGoal,
                        onDeleteGoal = viewModel::deleteGoal,
                        onOpenNewGoal = { showGoalSheet = true },
                    )
                }
                composable(MistriaTab.ASSISTANT.route) {
                    AssistantScreen(
                        uiState = uiState,
                        listState = assistantListState,
                        bottomPadding = innerPadding.calculateBottomPadding(),
                        hasGeminiKey = hasGeminiKey,
                        onSetThemeMode = viewModel::setThemeMode,
                        onOpenSaveManager = { showSaveSheet = true },
                        onOpenCaldarusChat = {
                            autoStartVoiceChat = false
                            showChatSheet = true
                        },
                        onSaveGeminiKey = viewModel::saveGeminiApiKey,
                    )
                }
            }
        }

        if (showGoalSheet) {
            QuickGoalBottomSheet(
                currentSeason = uiState.activeSave.season,
                onDismiss = { showGoalSheet = false },
                onCreateGoal = viewModel::addGoal,
            )
        }

        if (showSaveSheet) {
            SaveManagerBottomSheet(
                saves = uiState.saves,
                activeSave = uiState.activeSave,
                catalog = uiState.catalog,
                onDismiss = { showSaveSheet = false },
                onSelectSave = viewModel::selectSave,
                onRenameSave = viewModel::renameActiveSave,
                onCreateSave = viewModel::createSave,
                onDeleteSave = viewModel::deleteSave,
            )
        }

        if (showChatSheet) {
            CaldarusChatSheet(
                farmName = uiState.activeSave.farmName,
                dateLabel = "${uiState.activeSave.season} ${uiState.activeSave.day}, Year ${uiState.activeSave.year}",
                chatState = chatState,
                hasApiKey = hasGeminiKey,
                autoStartVoice = autoStartVoiceChat,
                onVoiceAutoStarted = { autoStartVoiceChat = false },
                onSaveApiKey = viewModel::saveGeminiApiKey,
                onDismiss = {
                    autoStartVoiceChat = false
                    showChatSheet = false
                },
                onSendMessage = viewModel::sendCaldarusMessage,
                onClearChat = viewModel::clearCaldarusChat,
            )
        }
    }
}

@Composable
private fun FloatingGlassBottomBar(
    currentRoute: String,
    onSelectTab: (MistriaTab) -> Unit,
) {
    val glass = LocalMistriaGlass.current
    val scheme = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = glass.glassSurfaceElevated,
            border = BorderStroke(1.dp, glass.glassBorder),
            shadowElevation = 10.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MistriaTab.entries.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) scheme.secondaryContainer else Color.Transparent,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "navPill_${tab.route}",
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) scheme.primary else scheme.onSurfaceVariant,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "navTint_${tab.route}",
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelectTab(tab) },
                            )
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(30.dp)
                                .clip(CircleShape)
                                .background(pillColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = iconTint,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
