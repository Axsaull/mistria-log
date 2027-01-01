package com.mistrialog.fieldsofmistria.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mistrialog.fieldsofmistria.data.local.CustomGoalEntity
import com.mistrialog.fieldsofmistria.data.model.FestivalData
import com.mistrialog.fieldsofmistria.data.model.MistriaConstants
import com.mistrialog.fieldsofmistria.data.model.SealItemData
import com.mistrialog.fieldsofmistria.data.model.VillagerData
import com.mistrialog.fieldsofmistria.ui.components.CheckableGlassRow
import com.mistrialog.fieldsofmistria.ui.components.GlassCard
import com.mistrialog.fieldsofmistria.ui.components.SectionHeader
import com.mistrialog.fieldsofmistria.ui.components.SpringHeartsRow
import com.mistrialog.fieldsofmistria.ui.components.VillagerAvatarBadge
import com.mistrialog.fieldsofmistria.ui.theme.LocalMistriaGlass
import com.mistrialog.fieldsofmistria.ui.viewmodel.MistriaUiState

private data class WeeklyEventItem(
    val id: String,
    val emoji: String,
    val title: String,
    val detail: String,
    val badge: String,
)

private data class SeasonalSealEntry(
    val bundleName: String,
    val item: SealItemData,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: MistriaUiState,
    listState: LazyListState,
    bottomPadding: Dp,
    onStepDay: (Int) -> Unit,
    onUpdateDate: (Int, String, Int) -> Unit,
    onOpenSaveManager: () -> Unit,
    onToggleSealItem: (String) -> Unit,
    onToggleGoal: (CustomGoalEntity) -> Unit,
    onSetHearts: (String, Int) -> Unit,
    onToggleDailyGift: (String) -> Unit,
) {
    val save = uiState.activeSave
    val catalog = uiState.catalog
    val scheme = MaterialTheme.colorScheme
    val glass = LocalMistriaGlass.current

    var showCalendarDialog by rememberSaveable { mutableStateOf(false) }
    var selectedVillagerId by rememberSaveable { mutableStateOf<String?>(null) }

    val weekday = remember(save.day) { MistriaConstants.dayOfWeek(save.day) }

    val todaysBirthdays by remember(catalog.villagers, save.season, save.day) {
        derivedStateOf {
            catalog.villagers.filter {
                it.birthdaySeason == save.season && it.birthdayDay == save.day
            }
        }
    }

    val upcomingBirthdays by remember(catalog.villagers, save.season, save.day) {
        derivedStateOf {
            catalog.villagers
                .filter { it.birthdaySeason == save.season && it.birthdayDay in (save.day + 1)..(save.day + 7) }
                .sortedBy { it.birthdayDay }
        }
    }

    val weeklyEvents by remember(weekday) {
        derivedStateOf {
            buildList {
                when (weekday) {
                    "Friday" -> add(
                        WeeklyEventItem(
                            id = "evt-friday-inn",
                            emoji = "🍻",
                            title = "Friday Night at the Sleeping Dragon Inn",
                            detail = "Townsfolk gather from 5:00 PM for D&D campaigns, stories, and easy multi-gifting.",
                            badge = "Tonight",
                        )
                    )
                    "Saturday" -> {
                        add(
                            WeeklyEventItem(
                                id = "evt-sat-market",
                                emoji = "⛺",
                                title = "Saturday Market in Mistria Square",
                                detail = "Balor, Louis, Vera, Merri, and Darcy run weekend stalls for exclusive recipes, clothes & decor.",
                                badge = "All Day",
                            )
                        )
                        add(
                            WeeklyEventItem(
                                id = "evt-weekend-date",
                                emoji = "💐",
                                title = "Weekend Date Window",
                                detail = "Invite any 8+ heart romanceable villager to the Bathhouse, Beach, Inn, or Narrows.",
                                badge = "Sat & Sun",
                            )
                        )
                    }
                    "Sunday" -> add(
                        WeeklyEventItem(
                            id = "evt-weekend-date-sun",
                            emoji = "💐",
                            title = "Weekend Date Window",
                            detail = "Last day of the week for romantic date invitations and bonus relationship scenes.",
                            badge = "Today",
                        )
                    )
                    else -> add(
                        WeeklyEventItem(
                            id = "evt-daily-prep",
                            emoji = "🐉",
                            title = "Calm Mistria Day",
                            detail = "Tend crops, gift 1 favorite item per villager, and check Balor's Wagon before heading into the Mines.",
                            badge = weekday,
                        )
                    )
                }
            }
        }
    }

    val seasonFestivals by remember(catalog.festivals, save.season, save.day) {
        derivedStateOf {
            catalog.festivals.filter { it.season == save.season }.sortedBy { it.day }
        }
    }

    val activeGoals by remember(uiState.goals, save.season) {
        derivedStateOf {
            uiState.goals
                .filter { !it.done && (it.season == save.season || it.season == "Any") }
                .take(5)
        }
    }

    val seasonalCrops by remember(catalog.crops, save.season) {
        derivedStateOf {
            catalog.crops
                .filter { it.season == save.season }
                .sortedByDescending { it.sellPrice - it.seedCost }
                .take(4)
        }
    }

    val seasonalSealItems by remember(catalog.sealGroups, save.season, save.completedSeals) {
        derivedStateOf {
            catalog.sealGroups
                .flatMap { group ->
                    group.bundles.flatMap { bundle ->
                        bundle.items.map { SeasonalSealEntry(bundle.name, it) }
                    }
                }
                .filter { entry ->
                    (save.season in entry.item.seasons || "Any" in entry.item.seasons) &&
                        entry.item.id !in save.completedSeals
                }
                .take(6)
        }
    }

    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding + 88.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Floating Daily Header Card with swipe day navigation
        item(key = "home_daily_header", contentType = "daily_header") {
            GlassCard(
                elevated = true,
                cornerRadius = 24.dp,
                modifier = Modifier.pointerInput(save.day, save.season, save.year) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccumulated = 0f },
                        onHorizontalDrag = { _, dragAmount -> dragAccumulated += dragAmount },
                        onDragEnd = {
                            if (dragAccumulated > 90f) {
                                onStepDay(-1)
                            } else if (dragAccumulated < -90f) {
                                onStepDay(1)
                            }
                            dragAccumulated = 0f
                        },
                    )
                },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Dragon Save Trigger Avatar
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(scheme.primaryContainer)
                                .border(1.5.dp, scheme.primary.copy(alpha = 0.6f), CircleShape)
                                .clickable(onClick = onOpenSaveManager),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(text = "🐉", fontSize = 22.sp)
                        }

                        // Tappable Date / Season / Farm / Rank center pill
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showCalendarDialog = true }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            AnimatedContent(
                                targetState = "${save.season} ${save.day}, Year ${save.year}",
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "dateTitle",
                            ) { dateLabel ->
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "$weekday • ${save.farmName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = scheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = "${uiState.townRank.rankName} ★",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }

                        // Prev / Next day buttons
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = { onStepDay(-1) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(scheme.surfaceVariant.copy(alpha = 0.6f)),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = "Previous day",
                                    tint = scheme.onSurface,
                                )
                            }
                            IconButton(
                                onClick = { onStepDay(1) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(scheme.surfaceVariant.copy(alpha = 0.6f)),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Next day",
                                    tint = scheme.onSurface,
                                )
                            }
                        }
                    }

                    // Subtle swipe & calendar hint row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Swipe header to step days • Tap date for 28-day calendar",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant.copy(alpha = 0.85f),
                        )
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "Open calendar",
                            tint = scheme.primary,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { showCalendarDialog = true },
                        )
                    }
                }
            }
        }

        // Birthdays section
        item(key = "home_birthdays_header", contentType = "section_header") {
            SectionHeader(
                title = "Birthdays",
                trailing = if (todaysBirthdays.isNotEmpty()) "Today!" else "${upcomingBirthdays.size} upcoming",
            )
        }

        if (todaysBirthdays.isNotEmpty()) {
            items(
                items = todaysBirthdays,
                key = { "bday_today_${it.id}" },
                contentType = { "birthday_today" },
            ) { villager ->
                val gifted = villager.id in save.villagerGiftedToday
                val hearts = save.villagerHearts[villager.id] ?: 0
                GlassCard(
                    elevated = true,
                    completed = gifted,
                    onClick = { selectedVillagerId = villager.id },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        VillagerAvatarBadge(
                            name = villager.name,
                            accentHex = villager.accentColor,
                            size = 44.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "🎂 ${villager.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = scheme.onSurface,
                                )
                                if (villager.romanceable) {
                                    Icon(
                                        imageVector = Icons.Rounded.Favorite,
                                        contentDescription = "Romanceable",
                                        tint = glass.heartFilled,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                            Text(
                                text = "Easy gift: ${villager.easyGift} • $hearts❤",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        FilledTonalButton(
                            onClick = { onToggleDailyGift(villager.id) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (gifted) "Gifted ✓" else "Gift",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        } else if (upcomingBirthdays.isNotEmpty()) {
            item(key = "home_birthdays_upcoming", contentType = "birthdays_upcoming") {
                GlassCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        upcomingBirthdays.take(4).forEach { villager ->
                            val daysAway = villager.birthdayDay - save.day
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedVillagerId = villager.id }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                VillagerAvatarBadge(
                                    name = villager.name,
                                    accentHex = villager.accentColor,
                                    size = 34.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = villager.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = scheme.onSurface,
                                    )
                                    Text(
                                        text = "Easy gift: ${villager.easyGift}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = scheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = "${villager.birthdaySeason.take(3)} ${villager.birthdayDay} (+${daysAway}d)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "home_no_birthdays", contentType = "empty_card") {
                GlassCard {
                    Text(
                        text = "No more birthdays left in ${save.season}. Check the calendar to prep gifts for next season!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }

        // Weekly Mistria Events
        item(key = "home_weekly_header", contentType = "section_header") {
            SectionHeader(title = "Today in Mistria", trailing = weekday)
        }
        items(
            items = weeklyEvents,
            key = { it.id },
            contentType = { "weekly_event" },
        ) { evt ->
            GlassCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(glass.medallionBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = evt.emoji, fontSize = 20.sp)
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = evt.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = scheme.onSurface,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Surface(
                                shape = CircleShape,
                                color = scheme.primaryContainer,
                            ) {
                                Text(
                                    text = evt.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = evt.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Festivals & Prep Window
        if (seasonFestivals.isNotEmpty()) {
            item(key = "home_festivals_header", contentType = "section_header") {
                SectionHeader(title = "${save.season} Festival", trailing = "Annual Event")
            }
            items(
                items = seasonFestivals,
                key = { "fest_${it.id}" },
                contentType = { "festival" },
            ) { fest ->
                val isToday = fest.day == save.day
                val isPrep = fest.prepStartDay != null && save.day in fest.prepStartDay until fest.day
                val statusLabel = when {
                    isToday -> "Festival Today!"
                    isPrep -> "Prep Window"
                    fest.day > save.day -> "In ${fest.day - save.day} days"
                    else -> "Passed"
                }
                GlassCard(elevated = isToday || isPrep) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "🏮 ${fest.name}",
                                style = MaterialTheme.typography.titleMedium,
                                color = scheme.onSurface,
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (isToday) scheme.primary else scheme.tertiaryContainer,
                            ) {
                                Text(
                                    text = "${fest.season.take(3)} ${fest.day} • $statusLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isToday) scheme.onPrimary else scheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Text(
                            text = "${fest.location} — ${fest.tip}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                        if (isPrep && !fest.prepNote.isNullOrBlank()) {
                            Text(
                                text = "Prep tip: ${fest.prepNote}",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.tertiary,
                            )
                        }
                    }
                }
            }
        }

        // Active Goals
        if (activeGoals.isNotEmpty()) {
            item(key = "home_goals_header", contentType = "section_header") {
                SectionHeader(title = "Active Goals", trailing = "${activeGoals.size} open")
            }
            items(
                items = activeGoals,
                key = { "home_goal_${it.id}" },
                contentType = { "goal_row" },
            ) { goal ->
                CheckableGlassRow(
                    title = goal.title,
                    subtitle = buildString {
                        append("${goal.category} • ${goal.season}")
                        if (goal.notes.isNotBlank()) append(" — ${goal.notes}")
                    },
                    checked = goal.done,
                    leadingEmoji = "📌",
                    onToggle = { onToggleGoal(goal) },
                )
            }
        }

        // Seasonal Crops Quick Guide
        if (seasonalCrops.isNotEmpty()) {
            item(key = "home_crops_header", contentType = "section_header") {
                SectionHeader(title = "Top ${save.season} Crops", trailing = "Tessera Profit")
            }
            item(key = "home_crops_card", contentType = "crops_card") {
                GlassCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        seasonalCrops.forEach { crop ->
                            val profit = crop.sellPrice - crop.seedCost
                            val regrowText = if (crop.regrowDays > 0) "Regrows ${crop.regrowDays}d" else "${crop.growthDays}d grow"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "🌱 ${crop.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = scheme.onSurface,
                                    )
                                    Text(
                                        text = "$regrowText • ${crop.note}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "+${profit}t",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = scheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Seasonal Seals & Sets to grab now
        if (seasonalSealItems.isNotEmpty()) {
            item(key = "home_seals_header", contentType = "section_header") {
                SectionHeader(title = "Seals & Sets Needed", trailing = save.season)
            }
            items(
                items = seasonalSealItems,
                key = { "home_seal_${it.item.id}" },
                contentType = { "seal_row" },
            ) { entry ->
                CheckableGlassRow(
                    title = entry.item.name + (entry.item.qty?.let { " ×$it" } ?: ""),
                    subtitle = "${entry.bundleName} • ${entry.item.source}",
                    checked = entry.item.id in save.completedSeals,
                    leadingEmoji = entry.item.emoji,
                    onToggle = { onToggleSealItem(entry.item.id) },
                )
            }
        }
    }

    // Interactive 28-Day Season Calendar Dialog
    if (showCalendarDialog) {
        MistriaCalendarDialog(
            initialYear = save.year,
            initialSeason = save.season,
            selectedDay = save.day,
            villagers = catalog.villagers,
            festivals = catalog.festivals,
            onDismiss = { showCalendarDialog = false },
            onSelectDate = { year, season, day ->
                onUpdateDate(year, season, day)
                showCalendarDialog = false
            },
        )
    }

    // Villager Detail Bottom Sheet
    val selectedVillager = remember(selectedVillagerId, catalog.villagers) {
        catalog.villagers.firstOrNull { it.id == selectedVillagerId }
    }
    if (selectedVillager != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val hearts = save.villagerHearts[selectedVillager.id] ?: 0
        val gifted = selectedVillager.id in save.villagerGiftedToday
        ModalBottomSheet(
            onDismissRequest = { selectedVillagerId = null },
            sheetState = sheetState,
            containerColor = scheme.surfaceContainerHigh,
        ) {
            VillagerQuickDetailSheet(
                villager = selectedVillager,
                hearts = hearts,
                giftedToday = gifted,
                onSetHearts = { onSetHearts(selectedVillager.id, it) },
                onToggleGift = { onToggleDailyGift(selectedVillager.id) },
            )
        }
    }
}

@Composable
private fun VillagerQuickDetailSheet(
    villager: VillagerData,
    hearts: Int,
    giftedToday: Boolean,
    onSetHearts: (Int) -> Unit,
    onToggleGift: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val glass = LocalMistriaGlass.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            VillagerAvatarBadge(
                name = villager.name,
                accentHex = villager.accentColor,
                size = 52.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = villager.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = scheme.onSurface,
                )
                Text(
                    text = "${villager.role} • 🎂 ${villager.birthdaySeason} ${villager.birthdayDay}",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            if (villager.romanceable) {
                Surface(
                    shape = CircleShape,
                    color = glass.heartFilled.copy(alpha = 0.2f),
                ) {
                    Text(
                        text = "Romanceable",
                        style = MaterialTheme.typography.labelSmall,
                        color = glass.heartFilled,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Hearts ($hearts / 10)",
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurfaceVariant,
            )
            SpringHeartsRow(hearts = hearts, onSetHearts = onSetHearts)
        }

        GlassCard(cornerRadius = 16.dp) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Easy Gift: ${villager.easyGift}",
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.primary,
                    )
                }
                Text(
                    text = "Loved Gifts: ${villager.lovedGifts.joinToString(" • ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurface,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = scheme.secondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = villager.schedule,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }

        Button(
            onClick = onToggleGift,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (giftedToday) "Gifted Today ✓ (Tap to undo)" else "Mark Daily Gift Given")
        }
    }
}

@Composable
private fun MistriaCalendarDialog(
    initialYear: Int,
    initialSeason: String,
    selectedDay: Int,
    villagers: List<VillagerData>,
    festivals: List<FestivalData>,
    onDismiss: () -> Unit,
    onSelectDate: (Int, String, Int) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var year by rememberSaveable { mutableIntStateOf(initialYear) }
    var season by rememberSaveable { mutableStateOf(initialSeason) }

    val birthdaysByDay = remember(villagers, season) {
        villagers.filter { it.birthdaySeason == season }.groupBy { it.birthdayDay }
    }
    val festivalByDay = remember(festivals, season) {
        festivals.filter { it.season == season }.associateBy { it.day }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = scheme.surfaceContainerHigh,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$season • Year $year",
                    style = MaterialTheme.typography.titleLarge,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (year > 1) year -= 1 },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous year")
                    }
                    Text(text = "Y$year", style = MaterialTheme.typography.labelLarge)
                    IconButton(
                        onClick = { if (year < 99) year += 1 },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next year")
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Season selector pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MistriaConstants.SEASONS.forEach { s ->
                        val active = s == season
                        val bg by animateColorAsState(
                            targetValue = if (active) scheme.primary else scheme.surfaceVariant,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "calSeason_$s",
                        )
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable { season = s },
                            shape = CircleShape,
                            color = bg,
                        ) {
                            Text(
                                text = s.take(3),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) scheme.onPrimary else scheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 6.dp),
                            )
                        }
                    }
                }

                // Weekday headers
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // 4 weeks x 7 days = 28 days
                for (week in 0 until 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        for (col in 1..7) {
                            val dayNum = week * 7 + col
                            val isSelected = season == initialSeason && dayNum == selectedDay && year == initialYear
                            val hasBirthday = birthdaysByDay.containsKey(dayNum)
                            val hasFestival = festivalByDay.containsKey(dayNum)

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectDate(year, season, dayNum) },
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isSelected -> scheme.primary
                                    hasFestival -> scheme.tertiaryContainer
                                    hasBirthday -> scheme.secondaryContainer
                                    else -> scheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                border = if (isSelected) BorderStroke(1.5.dp, scheme.onPrimary) else null,
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = "$dayNum",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (isSelected) scheme.onPrimary else scheme.onSurface,
                                    )
                                    if (hasFestival || hasBirthday) {
                                        Text(
                                            text = if (hasFestival) "🏮" else "🎂",
                                            fontSize = 9.sp,
                                            lineHeight = 10.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    text = "🎂 Villager Birthday   •   🏮 Festival Day",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}
