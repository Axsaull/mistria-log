import {
  useCallback,
  useEffect,
  useLayoutEffect,
  useMemo,
  useRef,
  useState,
  type CSSProperties,
  type TouchEvent,
} from 'react';
import {
  Calendar,
  CalendarDays,
  ChevronLeft,
  ChevronRight,
  Flag,
  Gift,
  Heart,
  Landmark,
  Plus,
  Shield,
  Sparkles,
  Store,
  Sun,
  Trophy,
  Wrench,
  X,
} from 'lucide-react';
import {
  FESTIVALS,
  MISTRIA_QUESTS,
  MUSEUM_ITEMS,
  SEAL_GROUPS,
  SEASONS,
  VILLAGERS,
} from '../data/mistriaData';
import type { FarmSave, Season, SeasonalTask, VillagerInfo } from '../types';
import { getDayOfWeek } from '../utils/itemIcons';
import { hapticBoundary, hapticConfirm, hapticTick } from '../utils/haptics';
import { calculateTownRank, getSeasonalHighlights } from '../utils/progress';
import { GlassDialog } from './GlassDialog';
import { VillagerAvatar } from './VillagerAvatar';

interface HomeViewProps {
  save: FarmSave;
  tasks: SeasonalTask[];
  dayDirection: 'none' | 'next' | 'prev';
  onStepDay: (delta: -1 | 1) => void;
  onUpdateDate: (patch: { year?: number; season?: Season; day?: number }) => void;
  onOpenSaveModal: () => void;
  onOpenNewGoal: () => void;
  onToggleSealItem: (itemId: string) => void;
  onToggleTask: (task: SeasonalTask) => void;
  onSetHearts: (villagerId: string, hearts: number) => void;
  onToggleDailyGift: (villagerId: string) => void;
}

function getAdjacentDate(
  year: number,
  season: Season,
  day: number,
  delta: -1 | 1
): { year: number; season: Season; day: number; clamped: boolean } {
  let nextDay = day + delta;
  let seasonIdx = SEASONS.indexOf(season);
  let nextYear = year;

  if (nextDay > 28) {
    nextDay = 1;
    seasonIdx += 1;
    if (seasonIdx >= SEASONS.length) {
      seasonIdx = 0;
      nextYear = Math.min(99, nextYear + 1);
    }
  } else if (nextDay < 1) {
    nextDay = 28;
    seasonIdx -= 1;
    if (seasonIdx < 0) {
      if (nextYear > 1) {
        seasonIdx = SEASONS.length - 1;
        nextYear -= 1;
      } else {
        return { year: 1, season: 'Spring', day: 1, clamped: true };
      }
    }
  }

  return {
    year: nextYear,
    season: SEASONS[seasonIdx],
    day: nextDay,
    clamped: false,
  };
}

export function HomeView({
  save,
  tasks,
  dayDirection,
  onStepDay,
  onUpdateDate,
  onOpenSaveModal,
  onOpenNewGoal,
  onToggleSealItem,
  onToggleTask,
  onSetHearts,
  onToggleDailyGift,
}: HomeViewProps) {
  const [showCalendar, setShowCalendar] = useState(false);
  const [calYear, setCalYear] = useState(save.year);
  const [calSeason, setCalSeason] = useState<Season>(save.season);
  const [selectedVillager, setSelectedVillager] = useState<VillagerInfo | null>(
    null
  );

  const surfaceRef = useRef<HTMLDivElement | null>(null);
  const swipeHintRef = useRef<HTMLDivElement | null>(null);
  const dragXRef = useRef(0);
  const dragRafRef = useRef<number | null>(null);
  const touchStartRef = useRef<{
    x: number;
    y: number;
    time: number;
    axis: 'x' | 'y' | null;
  } | null>(null);
  const thresholdHapticRef = useRef(false);
  const boundaryHapticRef = useRef(false);
  const pendingSlideDirRef = useRef<-1 | 0 | 1>(0);
  const prevDayKeyRef = useRef(`${save.year}-${save.season}-${save.day}`);

  const dayKey = `${save.year}-${save.season}-${save.day}`;
  const isAtFirstDay =
    save.year === 1 && save.season === 'Spring' && save.day === 1;

  const prevPreview = useMemo(
    () => getAdjacentDate(save.year, save.season, save.day, -1),
    [save.year, save.season, save.day]
  );
  const nextPreview = useMemo(
    () => getAdjacentDate(save.year, save.season, save.day, 1),
    [save.year, save.season, save.day]
  );

  const resetDragVisuals = useCallback(() => {
    if (dragRafRef.current !== null) {
      window.cancelAnimationFrame(dragRafRef.current);
      dragRafRef.current = null;
    }
    dragXRef.current = 0;
    const surface = surfaceRef.current;
    if (surface) {
      surface.classList.remove('is-swiping');
      surface.style.setProperty('--day-drag-x', '0px');
      surface.style.setProperty('--day-header-drag-x', '0px');
      surface.style.setProperty('--day-drag-opacity', '1');
    }
    const hint = swipeHintRef.current;
    if (hint) {
      hint.hidden = true;
      hint.classList.remove('left', 'right', 'ready');
    }
  }, []);

  useEffect(() => resetDragVisuals, [resetDragVisuals]);

  useLayoutEffect(() => {
    if (prevDayKeyRef.current === dayKey) return;
    prevDayKeyRef.current = dayKey;

    const dir =
      pendingSlideDirRef.current !== 0
        ? pendingSlideDirRef.current
        : dayDirection === 'next'
          ? 1
          : dayDirection === 'prev'
            ? -1
            : 0;
    pendingSlideDirRef.current = 0;

    if (dir === 0) return;
    if (
      typeof window !== 'undefined' &&
      window.matchMedia('(prefers-reduced-motion: reduce)').matches
    ) {
      return;
    }

    const root = surfaceRef.current;
    if (!root) return;

    const nodes = root.querySelectorAll<HTMLElement>('.day-slide-content');
    nodes.forEach((el) => {
      el.getAnimations().forEach((anim) => anim.cancel());
      const isDateHeader = el.classList.contains('day-slide-content--header');
      const offset = (isDateHeader ? 16 : 24) * dir;
      el.animate(
        [
          { transform: `translate3d(${offset}px, 0, 0)`, opacity: 0.35 },
          { transform: 'translate3d(0, 0, 0)', opacity: 1 },
        ],
        {
          duration: isDateHeader ? 180 : 210,
          easing: 'cubic-bezier(0.22, 1, 0.36, 1)',
        }
      );
    });
  }, [dayKey, dayDirection]);

  const stepDayNow = useCallback(
    (delta: -1 | 1, withHaptic = false) => {
      if (delta === -1 && isAtFirstDay) {
        if (withHaptic) hapticBoundary();
        resetDragVisuals();
        return;
      }
      pendingSlideDirRef.current = delta;
      resetDragVisuals();
      if (withHaptic) hapticConfirm();
      onStepDay(delta);
    },
    [isAtFirstDay, onStepDay, resetDragVisuals]
  );

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.metaKey || e.ctrlKey || e.altKey || e.shiftKey) return;
      if (showCalendar || selectedVillager) return;
      if (document.querySelector('dialog[open]')) return;
      const target = e.target as HTMLElement | null;
      const tag = target?.tagName;
      if (
        tag === 'INPUT' ||
        tag === 'TEXTAREA' ||
        tag === 'SELECT' ||
        target?.isContentEditable
      ) {
        return;
      }
      if (e.key === 'ArrowRight') {
        stepDayNow(1);
      } else if (e.key === 'ArrowLeft') {
        stepDayNow(-1);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [showCalendar, selectedVillager, stepDayNow]);

  const paintDragFrame = () => {
    dragRafRef.current = null;
    const dx = dragXRef.current;
    const surface = surfaceRef.current;
    if (!surface) return;

    const headerDragX = Math.round(dx * 0.35);
    const dragOpacity = Math.max(0.55, 1 - Math.abs(dx) / 260);
    surface.classList.add('is-swiping');
    surface.style.setProperty('--day-drag-x', `${dx}px`);
    surface.style.setProperty('--day-header-drag-x', `${headerDragX}px`);
    surface.style.setProperty('--day-drag-opacity', `${dragOpacity}`);

    const hint = swipeHintRef.current;
    if (!hint) return;
    if (Math.abs(dx) <= 14) {
      hint.hidden = true;
      return;
    }

    const dragProgress = Math.min(1, Math.abs(dx) / 52);
    const hintOffset =
      dx > 0 ? Math.min(20, dx * 0.25) : Math.max(-20, dx * 0.25);

    hint.hidden = false;
    hint.classList.toggle('left', dx > 0);
    hint.classList.toggle('right', dx <= 0);
    hint.classList.toggle('ready', dragProgress >= 1);
    hint.style.opacity = `${Math.min(1, dragProgress * 1.15)}`;
    hint.style.transform = `translate3d(${hintOffset}px, 0, 0)`;
    hint.textContent =
      dx > 0
        ? isAtFirstDay
          ? 'Start of Year 1'
          : `← ${prevPreview.season} ${prevPreview.day}`
        : `${nextPreview.season} ${nextPreview.day} →`;
  };

  const handleTouchStart = (e: TouchEvent<HTMLDivElement>) => {
    if (showCalendar || selectedVillager || e.touches.length !== 1) return;
    const t = e.touches[0];
    thresholdHapticRef.current = false;
    boundaryHapticRef.current = false;
    touchStartRef.current = {
      x: t.clientX,
      y: t.clientY,
      time: Date.now(),
      axis: null,
    };
  };

  const handleTouchMove = (e: TouchEvent<HTMLDivElement>) => {
    const start = touchStartRef.current;
    if (!start || e.touches.length !== 1) return;
    const t = e.touches[0];
    const dx = t.clientX - start.x;
    const dy = t.clientY - start.y;

    if (!start.axis) {
      if (Math.abs(dx) < 10 && Math.abs(dy) < 10) return;
      start.axis = Math.abs(dx) > Math.abs(dy) * 1.2 ? 'x' : 'y';
    }

    if (start.axis !== 'x') return;

    const damped =
      dx > 0 && isAtFirstDay
        ? dx * 0.22
        : Math.max(-130, Math.min(130, dx * 0.72));
    dragXRef.current = damped;

    if (dragRafRef.current === null) {
      dragRafRef.current = window.requestAnimationFrame(paintDragFrame);
    }

    if (dx > 0 && isAtFirstDay) {
      if (damped >= 22 && !boundaryHapticRef.current) {
        boundaryHapticRef.current = true;
        hapticBoundary();
      }
      return;
    }

    const crossed = Math.abs(damped) >= 52;
    if (crossed && !thresholdHapticRef.current) {
      thresholdHapticRef.current = true;
      hapticTick();
    } else if (!crossed && thresholdHapticRef.current) {
      thresholdHapticRef.current = false;
    }
  };

  const handleTouchEnd = () => {
    const start = touchStartRef.current;
    const finalDragX = dragXRef.current;
    touchStartRef.current = null;
    thresholdHapticRef.current = false;
    boundaryHapticRef.current = false;

    if (!start || start.axis !== 'x') {
      resetDragVisuals();
      return;
    }

    const elapsed = Math.max(1, Date.now() - start.time);
    const velocity = Math.abs(finalDragX) / elapsed;
    const shouldCommit =
      Math.abs(finalDragX) >= 52 ||
      (Math.abs(finalDragX) >= 24 && velocity >= 0.28);

    if (shouldCommit && finalDragX < 0) {
      stepDayNow(1, true);
    } else if (shouldCommit && finalDragX > 0 && !isAtFirstDay) {
      stepDayNow(-1, true);
    } else {
      resetDragVisuals();
    }
  };

  const openCalendarModal = () => {
    setCalYear(save.year);
    setCalSeason(save.season);
    setShowCalendar(true);
  };

  const handleSelectCalendarDay = (day: number) => {
    pendingSlideDirRef.current = 0;
    onUpdateDate({ year: calYear, season: calSeason, day });
    setShowCalendar(false);
  };

  const weekday = getDayOfWeek(save.day);
  const rank = useMemo(() => calculateTownRank(save), [save]);
  const giftedSet = useMemo(
    () => new Set(save.villagerGiftedToday),
    [save.villagerGiftedToday]
  );

  const totalSealItems = useMemo(
    () =>
      SEAL_GROUPS.reduce(
        (sum, group) =>
          sum + group.bundles.reduce((bSum, b) => bSum + b.items.length, 0),
        0
      ),
    []
  );

  const {
    todayBirthdays,
    tomorrowBirthdays,
    laterBirthdays,
    todayFestival,
    prepFestival,
    nextFestival,
  } = useMemo(() => {
    const nextSeason =
      SEASONS[(SEASONS.indexOf(save.season) + 1) % SEASONS.length];
    const tomorrowSeason = save.day === 28 ? nextSeason : save.season;
    const tomorrowDay = save.day === 28 ? 1 : save.day + 1;

    const today = VILLAGERS.filter(
      (v) => v.birthdaySeason === save.season && v.birthdayDay === save.day
    );
    const tomorrow = VILLAGERS.filter(
      (v) =>
        v.birthdaySeason === tomorrowSeason && v.birthdayDay === tomorrowDay
    );
    const later =
      today.length === 0 && tomorrow.length === 0
        ? VILLAGERS.filter(
            (v) => v.birthdaySeason === save.season && v.birthdayDay > save.day + 1
          )
            .sort((a, b) => a.birthdayDay - b.birthdayDay)
            .slice(0, 3)
        : [];

    const festToday = FESTIVALS.find(
      (f) => f.season === save.season && f.day === save.day
    );
    const festPrep = !festToday
      ? FESTIVALS.find(
          (f) =>
            f.season === save.season &&
            f.prepStartDay !== undefined &&
            save.day >= f.prepStartDay &&
            save.day < f.day
        )
      : undefined;
    const festNext = FESTIVALS.find(
      (f) => f.season === save.season && f.day > save.day
    );

    return {
      todayBirthdays: today,
      tomorrowBirthdays: tomorrow,
      laterBirthdays: later,
      todayFestival: festToday,
      prepFestival: festPrep,
      nextFestival: festNext,
    };
  }, [save.season, save.day]);

  const isFridayInn = weekday === 'Friday';
  const isSaturdayMarket = weekday === 'Saturday';
  const isWeekendDate = weekday === 'Saturday' || weekday === 'Sunday';

  const { seasonalSealItemsNeeded } = useMemo(
    () => getSeasonalHighlights(save.season, save),
    [save]
  );

  const activeGoals = useMemo(
    () =>
      tasks.filter(
        (t) => !t.done && (t.season === 'All' || t.season === save.season)
      ),
    [tasks, save.season]
  );

  const birthdayEntries = useMemo(() => {
    if (todayBirthdays.length > 0) {
      return todayBirthdays.map((v) => ({
        villager: v,
        badge: 'Today',
        highlight: true,
      }));
    }
    if (tomorrowBirthdays.length > 0) {
      return tomorrowBirthdays.map((v) => ({
        villager: v,
        badge: 'Tomorrow',
        highlight: true,
      }));
    }
    return laterBirthdays.map((v) => ({
      villager: v,
      badge: `${v.birthdaySeason.slice(0, 3)} ${v.birthdayDay} · +${v.birthdayDay - save.day}d`,
      highlight: false,
    }));
  }, [todayBirthdays, tomorrowBirthdays, laterBirthdays, save.day]);

  const sealPct = Math.round(
    (save.completedSeals.length / Math.max(1, totalSealItems)) * 100
  );

  return (
    <>
      <div
        ref={surfaceRef}
        className="stack-lg home-swipe-surface"
        onTouchStart={handleTouchStart}
        onTouchMove={handleTouchMove}
        onTouchEnd={handleTouchEnd}
        onTouchCancel={handleTouchEnd}
      >
        {/* Top Command Header */}
        <header className="home-header">
          <div className="home-header-left">
            <button
              type="button"
              className="mobile-farm-chip md-interactive"
              aria-label={`Manage farm save: ${save.farmName}`}
              onClick={onOpenSaveModal}
            >
              <span className="mobile-farm-rank tabular-nums">
                {rank.rankShort}
              </span>
              <span className="mobile-farm-name">{save.farmName}</span>
            </button>

            <button
              type="button"
              id="open-calendar-btn"
              className="home-date-trigger md-interactive"
              onClick={openCalendarModal}
            >
              <div className="day-slide-content day-slide-content--header">
                <h1 className="home-date-title tabular-nums">
                  <span>
                    {save.season} {save.day}, Year {save.year}
                  </span>
                  <Calendar
                    size={16}
                    className="home-date-cal-icon"
                    aria-hidden="true"
                  />
                </h1>
                <span className="home-date-weekday">
                  {weekday}
                  <span className="home-date-farm-meta">
                    {' '}
                    · {save.farmName}
                  </span>{' '}
                  · {rank.rankName} Star
                </span>
                <span className="sr-only"> — Open calendar</span>
              </div>
            </button>
          </div>

          <div className="day-nav-controls">
            <div className="day-stepper-group" role="group" aria-label="Change day">
              <button
                type="button"
                className="day-step-btn md-interactive"
                aria-label="Previous day"
                disabled={isAtFirstDay}
                onClick={() => stepDayNow(-1, true)}
              >
                <ChevronLeft size={17} strokeWidth={2.2} />
              </button>
              <button
                type="button"
                className="day-step-btn day-step-btn--next md-interactive"
                aria-label="Next day"
                onClick={() => stepDayNow(1, true)}
              >
                <span>Next day</span>
                <ChevronRight size={16} strokeWidth={2.2} />
              </button>
            </div>

            <button
              type="button"
              id="home-add-goal-btn"
              className="m3-btn m3-btn-filled m3-btn-sm md-interactive"
              onClick={onOpenNewGoal}
            >
              <Plus size={15} strokeWidth={2.4} aria-hidden="true" />
              <span>New goal</span>
            </button>
          </div>
        </header>

        <div
          ref={swipeHintRef}
          className="swipe-day-hint"
          hidden
          aria-hidden="true"
        />

        {/* At-a-Glance KPI Summary Row */}
        <section className="kpi-grid" aria-label="Farm progress overview">
          <div className="kpi-card">
            <div className="kpi-card-top">
              <span className="kpi-label">Town rank</span>
              <Trophy size={16} className="kpi-icon" aria-hidden="true" />
            </div>
            <div className="kpi-value tabular-nums">{rank.rankName} Star</div>
            <div className="kpi-meta tabular-nums">
              Lvl {rank.rankLevel}/100 · {rank.nextRankLabel.replace('Next: ', '')}
            </div>
            <div className="progress-track progress-track--thin" aria-hidden="true">
              <div
                className="progress-fill"
                style={{ '--progress': rank.overallPercent / 100 } as CSSProperties}
              />
            </div>
          </div>

          <div className="kpi-card">
            <div className="kpi-card-top">
              <span className="kpi-label">Seals & sets</span>
              <Shield size={16} className="kpi-icon" aria-hidden="true" />
            </div>
            <div className="kpi-value tabular-nums">
              {save.completedSeals.length} / {totalSealItems}
            </div>
            <div className="kpi-meta tabular-nums">
              {seasonalSealItemsNeeded.length} open in {save.season}
            </div>
            <div className="progress-track progress-track--thin" aria-hidden="true">
              <div
                className="progress-fill"
                style={{ '--progress': sealPct / 100 } as CSSProperties}
              />
            </div>
          </div>

          <div className="kpi-card">
            <div className="kpi-card-top">
              <span className="kpi-label">Museum wings</span>
              <Landmark size={16} className="kpi-icon" aria-hidden="true" />
            </div>
            <div className="kpi-value tabular-nums">
              {save.donatedMuseum.length} / {MUSEUM_ITEMS.length}
            </div>
            <div className="kpi-meta tabular-nums">
              {rank.museumPercent}% across 4 wings
            </div>
            <div className="progress-track progress-track--thin" aria-hidden="true">
              <div
                className="progress-fill"
                style={{ '--progress': rank.museumPercent / 100 } as CSSProperties}
              />
            </div>
          </div>

          <div className="kpi-card">
            <div className="kpi-card-top">
              <span className="kpi-label">Town repairs</span>
              <Wrench size={16} className="kpi-icon" aria-hidden="true" />
            </div>
            <div className="kpi-value tabular-nums">
              {save.completedQuests.length} / {MISTRIA_QUESTS.length}
            </div>
            <div className="kpi-meta tabular-nums">
              {activeGoals.length} {activeGoals.length === 1 ? 'goal' : 'goals'} in {save.season}
            </div>
            <div className="progress-track progress-track--thin" aria-hidden="true">
              <div
                className="progress-fill"
                style={{ '--progress': rank.repairsPercent / 100 } as CSSProperties}
              />
            </div>
          </div>
        </section>

        {/* Main 2-Column Dashboard Content */}
        <div className="dashboard-columns home-feed-track">
          {/* Primary Column: Seasonal Seals & Active Goals */}
          <div className="dashboard-col-main">
            {/* Seasonal Seals & Sets */}
            <section className="feed-section" aria-label="Seals and Seasonal Sets">
              <div className="section-header-row">
                <h2 className="section-heading day-slide-content day-slide-content--heading">
                  {save.season} seals & sets
                </h2>
                <span className="section-count tabular-nums">
                  {seasonalSealItemsNeeded.length} remaining
                </span>
              </div>
              <div className="feed-card">
                <div className="day-slide-content">
                  {seasonalSealItemsNeeded.length > 0 ? (
                    seasonalSealItemsNeeded.slice(0, 6).map((item) => (
                      <button
                        key={item.id}
                        type="button"
                        className="feed-row md-interactive"
                        onClick={() => onToggleSealItem(item.id)}
                      >
                        <span className="check-circle" aria-hidden="true" />
                        <div className="feed-row-content">
                          <div className="feed-row-title-line">
                            <span className="title-sm">{item.name}</span>
                            <span className="subtle-badge">{item.bundleName}</span>
                          </div>
                          <span className="body-sm">{item.source}</span>
                        </div>
                      </button>
                    ))
                  ) : (
                    <div className="feed-row">
                      <span className="body-sm">
                        All {save.season} seal and seasonal set items are complete.
                      </span>
                    </div>
                  )}
                </div>
              </div>
            </section>

            {/* Active Goals */}
            <section className="feed-section" aria-label="Active Goals">
              <div className="section-header-row">
                <h2 className="section-heading day-slide-content day-slide-content--heading">
                  Active goals
                </h2>
                <button
                  type="button"
                  className="inline-action-link"
                  onClick={onOpenNewGoal}
                >
                  <Plus size={14} aria-hidden="true" />
                  <span>Add goal</span>
                </button>
              </div>
              <div className="feed-card">
                <div className="day-slide-content">
                  {activeGoals.length > 0 ? (
                    activeGoals.slice(0, 5).map((task) => (
                      <button
                        key={task.id}
                        type="button"
                        className="feed-row md-interactive"
                        onClick={() => onToggleTask(task)}
                      >
                        <span className="check-circle" aria-hidden="true" />
                        <div className="feed-row-content">
                          <div className="feed-row-title-line">
                            <span className="title-sm">{task.title}</span>
                            <span className="subtle-badge">{task.category}</span>
                          </div>
                          {task.notes && (
                            <span className="body-sm">{task.notes}</span>
                          )}
                        </div>
                      </button>
                    ))
                  ) : (
                    <div className="feed-row">
                      <span className="body-sm">
                        No open goals for {save.season}. Add a reminder to track crops, gifts, or mine runs.
                      </span>
                    </div>
                  )}
                </div>
              </div>
            </section>
          </div>

          {/* Secondary Column: Birthdays, Daily Schedule & Festivals */}
          <div className="dashboard-col-side">
            {/* Birthdays */}
            <section className="feed-section" aria-label="Birthdays">
              <div className="section-header-row">
                <h2 className="section-heading day-slide-content day-slide-content--heading">
                  Birthdays
                </h2>
                <span className="section-count tabular-nums">
                  {todayBirthdays.length > 0
                    ? 'Today'
                    : tomorrowBirthdays.length > 0
                      ? 'Tomorrow'
                      : `${birthdayEntries.length} upcoming`}
                </span>
              </div>
              <div className="feed-card">
                <div className="day-slide-content">
                  {birthdayEntries.length > 0 ? (
                    birthdayEntries.map(({ villager, badge, highlight }) => (
                      <button
                        key={villager.id}
                        type="button"
                        className="feed-row md-interactive"
                        onClick={() => setSelectedVillager(villager)}
                      >
                        <VillagerAvatar
                          id={villager.id}
                          name={villager.name}
                          size="md"
                          accentColor={villager.accentColor}
                        />
                        <div className="feed-row-content">
                          <span className="title-sm">{villager.name}</span>
                          <span className="body-sm">
                            Easy gift: {villager.easyGift}
                          </span>
                        </div>
                        <span
                          className={`status-pill tabular-nums ${
                            highlight ? 'status-pill--accent' : ''
                          }`}
                        >
                          {badge}
                        </span>
                      </button>
                    ))
                  ) : (
                    <div className="feed-row">
                      <span className="body-sm">
                        No more birthdays left in {save.season}.
                      </span>
                    </div>
                  )}
                </div>
              </div>
            </section>

            {/* Daily Town Schedule & Festivals */}
            <section className="feed-section" aria-label="Today in Mistria">
              <div className="section-header-row">
                <h2 className="section-heading day-slide-content day-slide-content--heading">
                  Schedule & festivals
                </h2>
                <span className="section-count">{weekday}</span>
              </div>
              <div className="feed-card">
                <div className="day-slide-content">
                  {isFridayInn && (
                    <div className="feed-row feed-row--top">
                      <span className="event-icon-box" aria-hidden="true">
                        <Sparkles size={17} />
                      </span>
                      <div className="feed-row-content">
                        <div className="feed-row-title-line">
                          <span className="title-sm">Friday Night at the Inn</span>
                          <span className="status-pill status-pill--accent">
                            Tonight
                          </span>
                        </div>
                        <span className="body-sm">
                          Sleeping Dragon Inn (5pm–midnight) · Group storylines & multi-gifting.
                        </span>
                      </div>
                    </div>
                  )}

                  {isSaturdayMarket && (
                    <div className="feed-row feed-row--top">
                      <span className="event-icon-box" aria-hidden="true">
                        <Store size={17} />
                      </span>
                      <div className="feed-row-content">
                        <div className="feed-row-title-line">
                          <span className="title-sm">Saturday Market</span>
                          <span className="status-pill status-pill--accent">
                            All day
                          </span>
                        </div>
                        <span className="body-sm">
                          Mistria Town Square · Darcy, Merri, Louis, Vera & unlockable stalls.
                        </span>
                      </div>
                    </div>
                  )}

                  {isWeekendDate && (
                    <div className="feed-row feed-row--top">
                      <span className="event-icon-box" aria-hidden="true">
                        <Heart size={17} />
                      </span>
                      <div className="feed-row-content">
                        <div className="feed-row-title-line">
                          <span className="title-sm">Weekend Date Window</span>
                          <span className="status-pill">Sat & Sun</span>
                        </div>
                        <span className="body-sm">
                          Invite 8+ heart romance candidates on scheduled dates for bonus hearts.
                        </span>
                      </div>
                    </div>
                  )}

                  {!isFridayInn && !isSaturdayMarket && !isWeekendDate && (
                    <div className="feed-row feed-row--top">
                      <span className="event-icon-box" aria-hidden="true">
                        <Sun size={17} />
                      </span>
                      <div className="feed-row-content">
                        <span className="title-sm">Calm Mistria Day</span>
                        <span className="body-sm">
                          Tend crops, gift favorite items, and check Balor’s Wagon before heading into the Mines.
                        </span>
                      </div>
                    </div>
                  )}

                  {(todayFestival || prepFestival || nextFestival) && (() => {
                    const fest = todayFestival ?? prepFestival ?? nextFestival!;
                    const badgeLabel = todayFestival
                      ? 'Today'
                      : prepFestival
                        ? `${fest.season.slice(0, 3)} ${fest.day} · Prep`
                        : `${fest.season.slice(0, 3)} ${fest.day} · +${fest.day - save.day}d`;
                    return (
                      <div className="feed-row feed-row--top">
                        <span className="event-icon-box" aria-hidden="true">
                          <CalendarDays size={17} />
                        </span>
                        <div className="feed-row-content">
                          <div className="feed-row-title-line">
                            <span className="title-sm">{fest.name}</span>
                            <span
                              className={`status-pill tabular-nums ${
                                todayFestival || prepFestival
                                  ? 'status-pill--warn'
                                  : ''
                              }`}
                            >
                              {badgeLabel}
                            </span>
                          </div>
                          <span className="body-sm">
                            {fest.location} ·{' '}
                            {prepFestival?.prepNote ?? fest.tip}
                          </span>
                        </div>
                      </div>
                    );
                  })()}
                </div>
              </div>
            </section>
          </div>
        </div>
      </div>

      {/* Interactive 28-Day Selectable Calendar Dialog */}
      <GlassDialog
        open={showCalendar}
        onClose={() => setShowCalendar(false)}
        ariaLabel="Select Fields of Mistria date"
        variant="calendar"
      >
        <div className="calendar-modal-body">
          <div className="calendar-year-row">
            <button
              type="button"
              className="m3-icon-btn md-interactive"
              aria-label="Previous year"
              disabled={calYear <= 1}
              onClick={() => setCalYear((y) => Math.max(1, y - 1))}
            >
              <ChevronLeft size={18} />
            </button>
            <span className="calendar-year-label tabular-nums">
              Year {calYear}
            </span>
            <button
              type="button"
              className="m3-icon-btn md-interactive"
              aria-label="Next year"
              disabled={calYear >= 99}
              onClick={() => setCalYear((y) => Math.min(99, y + 1))}
            >
              <ChevronRight size={18} />
            </button>
            <button
              type="button"
              className="m3-icon-btn md-interactive calendar-close-btn"
              aria-label="Close calendar"
              onClick={() => setShowCalendar(false)}
            >
              <X size={18} />
            </button>
          </div>

          <div
            className="calendar-seasons"
            role="tablist"
            aria-label="Select season"
          >
            {SEASONS.map((s) => {
              const active = calSeason === s;
              return (
                <button
                  key={s}
                  type="button"
                  role="tab"
                  aria-selected={active}
                  className={`calendar-season-btn md-interactive ${
                    active ? 'active' : ''
                  }`}
                  onClick={() => setCalSeason(s)}
                >
                  {s}
                </button>
              );
            })}
          </div>

          <div
            key={`${calYear}-${calSeason}`}
            className="calendar-grid"
            role="grid"
            aria-label={`${calSeason} calendar days`}
          >
            {Array.from({ length: 28 }, (_, i) => {
              const dayNum = i + 1;
              const isSelected =
                calYear === save.year &&
                calSeason === save.season &&
                dayNum === save.day;
              const bdays = VILLAGERS.filter(
                (v) =>
                  v.birthdaySeason === calSeason && v.birthdayDay === dayNum
              );
              const fest = FESTIVALS.find(
                (f) => f.season === calSeason && f.day === dayNum
              );
              const tooltipParts: string[] = [`${calSeason} ${dayNum}`];
              if (fest) tooltipParts.push(`Festival: ${fest.name}`);
              if (bdays.length > 0) {
                tooltipParts.push(
                  `Birthday: ${bdays.map((b) => b.name).join(', ')}`
                );
              }

              return (
                <button
                  key={dayNum}
                  type="button"
                  className={`calendar-day-cell md-interactive ${
                    isSelected ? 'selected' : ''
                  }`}
                  aria-label={tooltipParts.join(', ')}
                  title={tooltipParts.join(', ')}
                  aria-pressed={isSelected}
                  onClick={() => handleSelectCalendarDay(dayNum)}
                >
                  <span className="calendar-day-num tabular-nums">{dayNum}</span>
                  <span className="calendar-day-markers" aria-hidden="true">
                    {fest && (
                      <span className="calendar-fest-badge">
                        <Flag size={13} fill="currentColor" />
                      </span>
                    )}
                    {bdays.slice(0, 1).map((b) => (
                      <span
                        key={b.id}
                        className="calendar-bday-badge"
                        style={{ background: b.accentColor }}
                      >
                        {b.name.charAt(0)}
                      </span>
                    ))}
                  </span>
                </button>
              );
            })}
          </div>
        </div>
      </GlassDialog>

      {/* Villager Quick Detail Sheet */}
      <GlassDialog
        open={Boolean(selectedVillager)}
        onClose={() => setSelectedVillager(null)}
        ariaLabelledBy="villager-sheet-title"
        variant="sheet"
      >
        {selectedVillager && (
          <div className="stack-md">
            <div className="sheet-handle" aria-hidden="true" />
            <div className="dialog-header-row">
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <VillagerAvatar
                  id={selectedVillager.id}
                  name={selectedVillager.name}
                  size="lg"
                  accentColor={selectedVillager.accentColor}
                />
                <div>
                  <h2 id="villager-sheet-title" className="section-heading">
                    {selectedVillager.name}
                  </h2>
                  <p className="body-sm">
                    {selectedVillager.role} · Birthday:{' '}
                    {selectedVillager.birthdaySeason}{' '}
                    {selectedVillager.birthdayDay}
                  </p>
                </div>
              </div>
              <button
                type="button"
                className="m3-icon-btn md-interactive"
                aria-label="Close villager details"
                onClick={() => setSelectedVillager(null)}
              >
                <X size={20} />
              </button>
            </div>

            <div className="stack-sm">
              <h3 className="label-md highlight-text">Easy pick</h3>
              <p className="body-md">{selectedVillager.easyGift}</p>
            </div>

            <div className="stack-sm">
              <h3 className="label-md highlight-text">Loved gifts</h3>
              <p className="body-md">
                {selectedVillager.lovedGifts.join(' · ')}
              </p>
            </div>

            <div className="stack-sm">
              <div
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                }}
              >
                <h3 className="label-md highlight-text">Hearts</h3>
                <span className="label-md tabular-nums">
                  {save.villagerHearts[selectedVillager.id] ?? 0} / 10
                </span>
              </div>
              <div className="hearts-row">
                {Array.from({ length: 10 }, (_, idx) => {
                  const target = idx + 1;
                  const cur = save.villagerHearts[selectedVillager.id] ?? 0;
                  const filled = target <= cur;
                  return (
                    <button
                      key={target}
                      type="button"
                      className={`heart-btn ${filled ? 'filled' : ''}`}
                      aria-label={`Set ${selectedVillager.name} to ${target} hearts`}
                      onClick={() =>
                        onSetHearts(
                          selectedVillager.id,
                          cur === target ? target - 1 : target
                        )
                      }
                    >
                      <Heart
                        size={20}
                        fill={filled ? 'currentColor' : 'none'}
                      />
                    </button>
                  );
                })}
              </div>
            </div>

            <div className="dialog-actions">
              <button
                type="button"
                className={`m3-btn md-interactive ${
                  giftedSet.has(selectedVillager.id)
                    ? 'm3-btn-filled'
                    : 'm3-btn-tonal'
                }`}
                onClick={() => onToggleDailyGift(selectedVillager.id)}
              >
                <Gift size={16} />
                <span>
                  {giftedSet.has(selectedVillager.id)
                    ? 'Gifted today ✓'
                    : 'Mark daily gift given'}
                </span>
              </button>
            </div>
          </div>
        )}
      </GlassDialog>
    </>
  );
}
