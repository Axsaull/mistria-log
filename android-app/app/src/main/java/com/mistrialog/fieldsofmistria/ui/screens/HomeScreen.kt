package com.mistrialog.fieldsofmistria.ui.screens

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.mistrialog.fieldsofmistria.data.local.CustomGoalEntity
import com.mistrialog.fieldsofmistria.data.model.FestivalData
import com.mistrialog.fieldsofmistria.data.model.MistriaConstants
import com.mistrialog.fieldsofmistria.data.model.SealItemData
import com.mistrialog.fieldsofmistria.data.model.VillagerData
import com.mistrialog.fieldsofmistria.data.model.cleanGrowthSummary
import com.mistrialog.fieldsofmistria.data.model.cleanNote
import com.mistrialog.fieldsofmistria.data.model.formattedProfit
import com.mistrialog.fieldsofmistria.data.model.seasonNetProfit
import com.mistrialog.fieldsofmistria.ui.components.CheckableGlassRow
import com.mistrialog.fieldsofmistria.ui.components.GlassCard
import com.mistrialog.fieldsofmistria.ui.components.SectionHeader
import com.mistrialog.fieldsofmistria.ui.components.SpringHeartsRow
import com.mistrialog.fieldsofmistria.ui.components.VillagerAvatarBadge
import com.mistrialog.fieldsofmistria.ui.theme.LocalMistriaGlass
import com.mistrialog.fieldsofmistria.ui.viewmodel.MistriaUiState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private const val DAYS_PER_SEASON = 28
private const val DAYS_PER_YEAR = DAYS_PER_SEASON * 4
private const val MAX_YEAR = 99
private const val TOTAL_CALENDAR_DAYS = MAX_YEAR * DAYS_PER_YEAR

private fun toDayIndex(year: Int, season: String, day: Int): Int {
    val seasonIdx = MistriaConstants.SEASONS.indexOf(season).coerceAtLeast(0)
    val clampedYear = year.coerceIn(1, MAX_YEAR)
    val clampedDay = day.coerceIn(1, DAYS_PER_SEASON)
    return ((clampedYear - 1) * DAYS_PER_YEAR + seasonIdx * DAYS_PER_SEASON + (clampedDay - 1))
        .coerceIn(0, TOTAL_CALENDAR_DAYS - 1)
}

private fun fromDayIndex(index: Int): Triple<Int, String, Int> {
    val clamped = index.coerceIn(0, TOTAL_CALENDAR_DAYS - 1)
    val year = (clamped / DAYS_PER_YEAR) + 1
    val rem = clamped % DAYS_PER_YEAR
    val seasonIdx = rem / DAYS_PER_SEASON
    val day = (rem % DAYS_PER_SEASON) + 1
    return Triple(year, MistriaConstants.SEASONS[seasonIdx], day)
}

private fun performSubtleDayHaptic(view: View) {
    val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
    } else {
        HapticFeedbackConstants.CLOCK_TICK
    }
    view.performHapticFeedback(constant)
}

private data class WeeklyEventItem(
    val id: String,
    val icon: ImageVector,
    val title: String,
    val detail: String,
    val badge: String?,
)

private data class SeasonalSealEntry(
    val bundleName: String,
    val item: SealItemData,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: MistriaUiState,
    @Suppress("UNUSED_PARAMETER") listState: LazyListState,
    bottomPadding: Dp,
    @Suppress("UNUSED_PARAMETER") onStepDay: (Int) -> Unit,
    onUpdateDate: (Int, String, Int) -> Unit,
    onOpenSaveManager: () -> Unit,
    onOpenNewGoal: () -> Unit,
    onOpenCaldarusChat: () -> Unit,
    onToggleSealItem: (String) -> Unit,
    onToggleGoal: (CustomGoalEntity) -> Unit,
    onSetHearts: (String, Int) -> Unit,
    onToggleDailyGift: (String) -> Unit,
) {
    val save = uiState.activeSave
    val catalog = uiState.catalog
    val scheme = MaterialTheme.colorScheme
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var showCalendarDialog by rememberSaveable { mutableStateOf(false) }
    var selectedVillagerId by rememberSaveable { mutableStateOf<String?>(null) }

    val saveDayIndex = remember(save.year, save.season, save.day) {
        toDayIndex(save.year, save.season, save.day)
    }
    val latestSaveDayIndex by rememberUpdatedState(saveDayIndex)
    val latestOnUpdateDate by rememberUpdatedState(onUpdateDate)

    val pagerState = rememberPagerState(
        initialPage = saveDayIndex,
        pageCount = { TOTAL_CALENDAR_DAYS },
    )

    // Keep pager aligned when loading from Room, switching farm saves, or picking a date in Calendar
    LaunchedEffect(save.id, saveDayIndex) {
        if (pagerState.settledPage != saveDayIndex && !pagerState.isScrollInProgress) {
            pagerState.scrollToPage(saveDayIndex)
        }
    }

    // Subtle crisp haptic tick right as a swipe or button animation crosses into the new day
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .drop(1)
            .collect {
                if (pagerState.isScrollInProgress) {
                    performSubtleDayHaptic(view)
                }
            }
    }

    // Persist settled day back to Room SQLite
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                if (settled != latestSaveDayIndex) {
                    val (year, season, day) = fromDayIndex(settled)
                    latestOnUpdateDate(year, season, day)
                }
            }
    }

    val bouncySpring = remember {
        spring<Float>(
            dampingRatio = 0.66f,
            stiffness = Spring.StiffnessMediumLow,
        )
    }

    val flingBehavior = PagerDefaults.flingBehavior(
        state = pagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(1),
        snapPositionalThreshold = 0.28f,
        snapAnimationSpec = bouncySpring,
    )

    fun animateToOffset(delta: Int) {
        val target = (pagerState.currentPage + delta).coerceIn(0, TOTAL_CALENDAR_DAYS - 1)
        if (target == pagerState.currentPage) return
        scope.launch {
            pagerState.animateScrollToPage(
                page = target,
                animationSpec = bouncySpring,
            )
        }
    }

    HorizontalPager(
        state = pagerState,
        beyondViewportPageCount = 1,
        flingBehavior = flingBehavior,
        key = { it },
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) { page ->
        val (pageYear, pageSeason, pageDay) = remember(page) { fromDayIndex(page) }
        val pageListState = rememberLazyListState()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val pageOffset =
                        (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1f)
                    val scale = lerp(1f, 0.955f, absOffset)
                    scaleX = scale
                    scaleY = scale
                    alpha = lerp(1f, 0.78f, absOffset)
                    translationX = pageOffset * size.width * 0.04f
                },
        ) {
            HomeDayPage(
                uiState = uiState,
                pageYear = pageYear,
                pageSeason = pageSeason,
                pageDay = pageDay,
                isCurrentSavedDay = page == saveDayIndex,
                listState = pageListState,
                bottomPadding = bottomPadding,
                onPrevDay = { animateToOffset(-1) },
                onNextDay = { animateToOffset(1) },
                onOpenCalendar = { showCalendarDialog = true },
                onOpenSaveManager = onOpenSaveManager,
                onOpenNewGoal = onOpenNewGoal,
                onOpenCaldarusChat = onOpenCaldarusChat,
                onSelectVillager = { selectedVillagerId = it },
                onToggleSealItem = onToggleSealItem,
                onToggleGoal = onToggleGoal,
                onToggleDailyGift = onToggleDailyGift,
            )
        }
    }

    // Interactive 28-Day Season Calendar Dialog
    if (showCalendarDialog) {
        val (curYear, curSeason, curDay) = remember(pagerState.currentPage) {
            fromDayIndex(pagerState.currentPage)
        }
        MistriaCalendarDialog(
            initialYear = curYear,
            initialSeason = curSeason,
            selectedDay = curDay,
            villagers = catalog.villagers,
            festivals = catalog.festivals,
            onDismiss = { showCalendarDialog = false },
            onSelectDate = { year, season, day ->
                val targetIndex = toDayIndex(year, season, day)
                performSubtleDayHaptic(view)
                onUpdateDate(year, season, day)
                scope.launch {
                    if ((targetIndex - pagerState.currentPage).absoluteValue <= 2) {
                        pagerState.animateScrollToPage(targetIndex, animationSpec = bouncySpring)
                    } else {
                        pagerState.scrollToPage(targetIndex)
                    }
                }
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
private fun HomeDayPage(
    uiState: MistriaUiState,
    pageYear: Int,
    pageSeason: String,
    pageDay: Int,
    isCurrentSavedDay: Boolean,
    listState: LazyListState,
    bottomPadding: Dp,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSaveManager: () -> Unit,
    onOpenNewGoal: () -> Unit,
    onOpenCaldarusChat: () -> Unit,
    onSelectVillager: (String) -> Unit,
    onToggleSealItem: (String) -> Unit,
    onToggleGoal: (CustomGoalEntity) -> Unit,
    onToggleDailyGift: (String) -> Unit,
) {
    val save = uiState.activeSave
    val catalog = uiState.catalog
    val scheme = MaterialTheme.colorScheme
    val glass = LocalMistriaGlass.current

    val weekday = remember(pageDay) { MistriaConstants.dayOfWeek(pageDay) }

    val todaysBirthdays by remember(catalog.villagers, pageSeason, pageDay) {
        derivedStateOf {
            catalog.villagers.filter {
                it.birthdaySeason == pageSeason && it.birthdayDay == pageDay
            }
        }
    }

    val upcomingBirthdays by remember(catalog.villagers, pageSeason, pageDay) {
        derivedStateOf {
            catalog.villagers
                .filter { it.birthdaySeason == pageSeason && it.birthdayDay in (pageDay + 1)..(pageDay + 7) }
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
                            icon = Icons.Rounded.LocalBar,
                            title = "Friday Night at the Inn",
                            detail = "Townsfolk gather from 5:00 PM at Sleeping Dragon Inn for stories and easy multi-gifting.",
                            badge = "Tonight",
                        )
                    )
                    "Saturday" -> {
                        add(
                            WeeklyEventItem(
                                id = "evt-sat-market",
                                icon = Icons.Rounded.Storefront,
                                title = "Saturday Market",
                                detail = "Balor, Louis, Vera, Merri, and Darcy run weekend stalls in Mistria Square.",
                                badge = "All Day",
                            )
                        )
                        add(
                            WeeklyEventItem(
                                id = "evt-weekend-date",
                                icon = Icons.Rounded.Favorite,
                                title = "Weekend Date Window",
                                detail = "Invite any 8+ heart romance candidate to the Bathhouse, Beach, Inn, or Narrows.",
                                badge = "Sat & Sun",
                            )
                        )
                    }
                    "Sunday" -> add(
                        WeeklyEventItem(
                            id = "evt-weekend-date-sun",
                            icon = Icons.Rounded.Favorite,
                            title = "Weekend Date Window",
                            detail = "Last day of the week for romantic date invitations and bonus relationship scenes.",
                            badge = "Today",
                        )
                    )
                    else -> add(
                        WeeklyEventItem(
                            id = "evt-daily-prep",
                            icon = Icons.Rounded.WbSunny,
                            title = "Calm Mistria Day",
                            detail = "Tend crops, gift 1 favorite item per villager, and check Balor's Wagon before heading into the Mines.",
                            badge = null,
                        )
                    )
                }
            }
        }
    }

    val seasonFestivals by remember(catalog.festivals, pageSeason, pageDay) {
        derivedStateOf {
            catalog.festivals.filter { it.season == pageSeason }.sortedBy { it.day }
        }
    }

    val activeGoals by remember(uiState.goals, pageSeason) {
        derivedStateOf {
            uiState.goals
                .filter { !it.done && (it.season == pageSeason || it.season == "Any") }
                .take(5)
        }
    }

    val seasonalCrops by remember(catalog.crops, pageSeason) {
        derivedStateOf {
            catalog.crops
                .filter { it.season == pageSeason }
                .sortedByDescending { it.seasonNetProfit() }
                .take(4)
        }
    }

    val seasonalSealItems by remember(catalog.sealGroups, pageSeason, save.completedSeals) {
        derivedStateOf {
            catalog.sealGroups
                .flatMap { group ->
                    group.bundles.flatMap { bundle ->
                        bundle.items.map { SeasonalSealEntry(bundle.name, it) }
                    }
                }
                .filter { entry ->
                    (pageSeason in entry.item.seasons || "Any" in entry.item.seasons) &&
                        entry.item.id !in save.completedSeals
                }
                .take(6)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding + 84.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Daily Header Card (Unclipped Farm Name + Inline Goal & Caldarus Controls)
        item(key = "home_daily_header", contentType = "daily_header") {
            GlassCard(
                elevated = true,
                cornerRadius = 18.dp,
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
                        // Clean Emerald Rank Crest (Taps to Manage Farm Saves)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(scheme.primaryContainer)
                                .border(1.dp, glass.glassCompleteBorder, RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenSaveManager),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = uiState.townRank.rankShort,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onPrimaryContainer,
                            )
                        }

                        // Date Title
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenCalendar)
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "$pageSeason $pageDay, Year $pageYear",
                                style = MaterialTheme.typography.titleLarge,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$weekday · ${save.farmName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // Prev / Next day segmented control (zero M3 IconButton overlap)
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = glass.medallionBg,
                            border = BorderStroke(1.dp, glass.glassBorder),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 38.dp, height = 36.dp)
                                        .clickable(role = Role.Button, onClick = onPrevDay),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronLeft,
                                        contentDescription = "Previous day",
                                        tint = scheme.onSurface,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(20.dp)
                                        .background(glass.glassBorder),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(width = 38.dp, height = 36.dp)
                                        .clickable(role = Role.Button, onClick = onNextDay),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "Next day",
                                        tint = scheme.onSurface,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Clean Action Strip: Rank pill + Calendar + Goal + Ask Caldarus
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = glass.medallionBg,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onOpenCalendar),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = "Open calendar",
                                        tint = scheme.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Calendar",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = scheme.onSurface,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = glass.medallionBg,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onOpenNewGoal),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add new goal",
                                        tint = scheme.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Goal",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = scheme.onSurface,
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = scheme.primaryContainer,
                            border = BorderStroke(1.dp, glass.glassCompleteBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenCaldarusChat),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "Ask Caldarus",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Birthdays section
        item(key = "home_birthdays_header", contentType = "section_header") {
            SectionHeader(
                title = "Birthdays",
                trailing = if (todaysBirthdays.isNotEmpty()) "Today" else "${upcomingBirthdays.size} upcoming",
            )
        }

        if (todaysBirthdays.isNotEmpty()) {
            items(
                items = todaysBirthdays,
                key = { "bday_today_${it.id}" },
                contentType = { "birthday_today" },
            ) { villager ->
                val gifted = isCurrentSavedDay && (villager.id in save.villagerGiftedToday)
                val hearts = save.villagerHearts[villager.id] ?: 0
                GlassCard(
                    elevated = true,
                    completed = gifted,
                    onClick = { onSelectVillager(villager.id) },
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
                            villagerId = villager.id,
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
                                    text = villager.name,
                                    style = MaterialTheme.typography.titleMedium,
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
                                text = "Easy gift: ${villager.easyGift} · $hearts/10 hearts",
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
                                text = if (gifted) "Gifted" else "Gift",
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
                            val daysAway = villager.birthdayDay - pageDay
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectVillager(villager.id) }
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                VillagerAvatarBadge(
                                    name = villager.name,
                                    accentHex = villager.accentColor,
                                    size = 40.dp,
                                    villagerId = villager.id,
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
                                    color = glass.medallionBg,
                                ) {
                                    Text(
                                        text = "${villager.birthdaySeason.take(3)} ${villager.birthdayDay} (+${daysAway}d)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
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
                        text = "No more birthdays left in $pageSeason. Open the calendar to prep gifts for next season.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }

        // Weekly Mistria Events (Clean dark-compatible vector icon box, no repeated weekday badge)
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
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(glass.medallionBg)
                            .border(1.dp, glass.glassBorder, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = evt.icon,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = evt.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = scheme.onSurface,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (evt.badge != null) {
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
                SectionHeader(title = "$pageSeason Festival", trailing = "Annual Event")
            }
            items(
                items = seasonFestivals,
                key = { "fest_${it.id}" },
                contentType = { "festival" },
            ) { fest ->
                val isToday = fest.day == pageDay
                val isPrep = fest.prepStartDay != null && pageDay in fest.prepStartDay until fest.day
                val statusLabel = when {
                    isToday -> "Today"
                    isPrep -> "Prep Window"
                    fest.day > pageDay -> "In ${fest.day - pageDay}d"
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Event,
                                    contentDescription = null,
                                    tint = scheme.tertiary,
                                    modifier = Modifier.size(17.dp),
                                )
                                Text(
                                    text = fest.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = if (isToday) scheme.primary else scheme.tertiaryContainer,
                            ) {
                                Text(
                                    text = "${fest.season.take(3)} ${fest.day} · $statusLabel",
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
                        append("${goal.category} · ${goal.season}")
                        if (goal.notes.isNotBlank()) append(" — ${goal.notes}")
                    },
                    checked = goal.done,
                    onToggle = { onToggleGoal(goal) },
                )
            }
        }

        // Seasonal Crops Quick Guide (Accurate Season Net Profit — Zero +-105t / Duplicate Copy)
        if (seasonalCrops.isNotEmpty()) {
            item(key = "home_crops_header", contentType = "section_header") {
                SectionHeader(title = "Top $pageSeason Crops", trailing = "Season Net")
            }
            item(key = "home_crops_card", contentType = "crops_card") {
                GlassCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        seasonalCrops.forEach { crop ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = crop.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = scheme.onSurface,
                                    )
                                    Text(
                                        text = "${crop.cleanGrowthSummary()} · ${crop.cleanNote()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = crop.formattedProfit(),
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
                SectionHeader(title = "Seals & Sets Needed", trailing = pageSeason)
            }
            items(
                items = seasonalSealItems,
                key = { "home_seal_${it.item.id}" },
                contentType = { "seal_row" },
            ) { entry ->
                CheckableGlassRow(
                    title = entry.item.name + (entry.item.qty?.let { " ×$it" } ?: ""),
                    subtitle = "${entry.bundleName} · ${entry.item.source}",
                    checked = entry.item.id in save.completedSeals,
                    leadingEmoji = entry.item.emoji,
                    onToggle = { onToggleSealItem(entry.item.id) },
                )
            }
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
                size = 60.dp,
                villagerId = villager.id,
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
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = scheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, scheme.outlineVariant),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clickable(
                                    enabled = year > 1,
                                    role = Role.Button,
                                    onClick = { if (year > 1) year -= 1 },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous year",
                                tint = if (year > 1) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = "Y$year",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onSurface,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clickable(
                                    enabled = year < 99,
                                    role = Role.Button,
                                    onClick = { if (year < 99) year += 1 },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Next year",
                                tint = if (year < 99) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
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
