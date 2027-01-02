import { useEffect, useMemo, useRef, useState, type CSSProperties } from 'react';
import {
  ArrowLeft,
  Bug,
  Check,
  CheckSquare,
  Fish,
  Flower2,
  Gift,
  Hammer,
  Heart,
  Landmark,
  Pickaxe,
  Plus,
  RotateCcw,
  Sparkles,
  Trash2,
  Users,
  Wrench,
} from 'lucide-react';
import {
  DRAGON_SPELLS,
  MINE_BIOMES,
  MISTRIA_QUESTS,
  MUSEUM_ITEMS,
  TOOL_KEYS,
  TOOL_TIERS,
  VILLAGERS,
} from '../data/mistriaData';
import type {
  FarmSave,
  MineFloorsProgress,
  SeasonalTask,
  ToolTier,
  ToolTiersProgress,
} from '../types';
import { getMuseumVisual } from '../utils/itemIcons';
import { VillagerAvatar } from './VillagerAvatar';

type ChecklistDetailKey =
  | 'fish'
  | 'villagers'
  | 'insects'
  | 'flora'
  | 'archaeology'
  | 'mines'
  | 'quests'
  | 'tools'
  | 'spells'
  | 'goals';

interface ChecklistsViewProps {
  save: FarmSave;
  tasks: SeasonalTask[];
  onToggleMuseum: (itemId: string) => void;
  onToggleQuest: (questId: string) => void;
  onToggleSpell: (spellId: string) => void;
  onUpdateMineFloor: (biome: keyof MineFloorsProgress, value: number) => void;
  onUpdateToolTier: (tool: keyof ToolTiersProgress, tier: ToolTier) => void;
  onSetHearts: (villagerId: string, hearts: number) => void;
  onToggleDailyGift: (villagerId: string) => void;
  onResetDailyGifts: () => void;
  onSetSpouse: (villagerId: string) => void;
  onToggleTask: (task: SeasonalTask) => void;
  onDeleteTask: (taskId: string) => void;
  onOpenNewGoal: () => void;
}

const TOOL_LABELS: Array<{ key: keyof ToolTiersProgress; label: string; note: string }> = [
  { key: 'sword', label: 'Sword', note: 'Blacksmith forge or March’s shop' },
  { key: 'pickaxe', label: 'Pickaxe', note: 'Breaks deeper biome ores & rocks' },
  { key: 'axe', label: 'Axe', note: 'Chops Hardwood & large stumps' },
  { key: 'wateringCan', label: 'Watering can', note: 'Charges wider crop patterns' },
  { key: 'shovel', label: 'Shovel', note: 'Digs artifact spots & farm soil' },
  { key: 'hoe', label: 'Hoe', note: 'Tills wider crop plots per swing' },
  { key: 'fishingRod', label: 'Fishing rod', note: 'Upgrades via Terithia’s Tackle Shop' },
  { key: 'bugNet', label: 'Bug net', note: 'Wider sweep for rare & legendary bugs' },
];

export function ChecklistsView({
  save,
  tasks,
  onToggleMuseum,
  onToggleQuest,
  onToggleSpell,
  onUpdateMineFloor,
  onUpdateToolTier,
  onSetHearts,
  onToggleDailyGift,
  onResetDailyGifts,
  onSetSpouse,
  onToggleTask,
  onDeleteTask,
  onOpenNewGoal,
}: ChecklistsViewProps) {
  const [activeDetail, setActiveDetail] = useState<ChecklistDetailKey | null>(
    null
  );
  const [onlyMissing, setOnlyMissing] = useState(false);
  const [romanceOnly, setRomanceOnly] = useState(false);
  const gridScrollYRef = useRef(0);

  useEffect(() => {
    if (activeDetail) {
      window.scrollTo({ top: 0, behavior: 'instant' as ScrollBehavior });
    } else if (gridScrollYRef.current > 0) {
      const targetY = gridScrollYRef.current;
      gridScrollYRef.current = 0;
      window.scrollTo({ top: targetY, behavior: 'instant' as ScrollBehavior });
    }
  }, [activeDetail]);

  const museumDone = useMemo(
    () => new Set(save.donatedMuseum),
    [save.donatedMuseum]
  );
  const questDone = useMemo(
    () => new Set(save.completedQuests),
    [save.completedQuests]
  );
  const spellDone = useMemo(
    () => new Set(save.unlockedSpells),
    [save.unlockedSpells]
  );
  const giftedSet = useMemo(
    () => new Set(save.villagerGiftedToday),
    [save.villagerGiftedToday]
  );

  const fishItems = useMemo(
    () => MUSEUM_ITEMS.filter((i) => i.category === 'Fish'),
    []
  );
  const insectItems = useMemo(
    () => MUSEUM_ITEMS.filter((i) => i.category === 'Insects'),
    []
  );
  const floraItems = useMemo(
    () => MUSEUM_ITEMS.filter((i) => i.category === 'Flora'),
    []
  );
  const archItems = useMemo(
    () => MUSEUM_ITEMS.filter((i) => i.category === 'Archaeology'),
    []
  );

  const fishCount = fishItems.filter((i) => museumDone.has(i.id)).length;
  const insectCount = insectItems.filter((i) => museumDone.has(i.id)).length;
  const floraCount = floraItems.filter((i) => museumDone.has(i.id)).length;
  const archCount = archItems.filter((i) => museumDone.has(i.id)).length;

  const closeFriendsCount = Object.values(save.villagerHearts).filter(
    (h) => h >= 8
  ).length;

  const biomesCleared = MINE_BIOMES.filter(
    (b) => (save.mineFloors[b.key] ?? 0) >= b.maxFloor
  ).length;

  const toolPoints = TOOL_KEYS.reduce(
    (sum, k) => sum + Math.max(0, TOOL_TIERS.indexOf(save.toolTiers[k])),
    0
  );
  const toolPct = Math.round(
    (toolPoints / (TOOL_KEYS.length * (TOOL_TIERS.length - 1))) * 100
  );
  const goalsDone = tasks.filter((t) => t.done).length;

  const summaryCards: Array<{
    key: ChecklistDetailKey;
    title: string;
    subtitle: string;
    pct: number;
    icon: typeof Fish;
    complete: boolean;
  }> = [
    {
      key: 'fish',
      title: 'Fish wing',
      subtitle: `${fishCount} / ${fishItems.length} donated`,
      pct: Math.round((fishCount / Math.max(1, fishItems.length)) * 100),
      icon: Fish,
      complete: fishCount === fishItems.length,
    },
    {
      key: 'villagers',
      title: 'Characters',
      subtitle: `${closeFriendsCount} / ${VILLAGERS.length} at 8+ hearts`,
      pct: Math.round((closeFriendsCount / Math.max(1, VILLAGERS.length)) * 100),
      icon: Users,
      complete: closeFriendsCount === VILLAGERS.length,
    },
    {
      key: 'insects',
      title: 'Insects wing',
      subtitle: `${insectCount} / ${insectItems.length} donated`,
      pct: Math.round((insectCount / Math.max(1, insectItems.length)) * 100),
      icon: Bug,
      complete: insectCount === insectItems.length,
    },
    {
      key: 'flora',
      title: 'Flora wing',
      subtitle: `${floraCount} / ${floraItems.length} donated`,
      pct: Math.round((floraCount / Math.max(1, floraItems.length)) * 100),
      icon: Flower2,
      complete: floraCount === floraItems.length,
    },
    {
      key: 'archaeology',
      title: 'Archaeology',
      subtitle: `${archCount} / ${archItems.length} donated`,
      pct: Math.round((archCount / Math.max(1, archItems.length)) * 100),
      icon: Landmark,
      complete: archCount === archItems.length,
    },
    {
      key: 'mines',
      title: 'The Mines',
      subtitle: `${biomesCleared} / 5 biomes cleared`,
      pct: Math.round((biomesCleared / 5) * 100),
      icon: Pickaxe,
      complete: biomesCleared >= 5,
    },
    {
      key: 'quests',
      title: 'Town repairs',
      subtitle: `${save.completedQuests.length} / ${MISTRIA_QUESTS.length} completed`,
      pct: Math.round(
        (save.completedQuests.length / Math.max(1, MISTRIA_QUESTS.length)) * 100
      ),
      icon: Hammer,
      complete: save.completedQuests.length >= MISTRIA_QUESTS.length,
    },
    {
      key: 'tools',
      title: 'Tools & forge',
      subtitle: `${save.toolTiers.pickaxe} pickaxe · ${toolPct}%`,
      pct: toolPct,
      icon: Wrench,
      complete: TOOL_KEYS.every((k) => save.toolTiers[k] === 'Mistril'),
    },
    {
      key: 'spells',
      title: 'Dragon magic',
      subtitle: `${save.unlockedSpells.length} / ${DRAGON_SPELLS.length} spells`,
      pct: Math.round(
        (save.unlockedSpells.length / Math.max(1, DRAGON_SPELLS.length)) * 100
      ),
      icon: Sparkles,
      complete: save.unlockedSpells.length >= DRAGON_SPELLS.length,
    },
    {
      key: 'goals',
      title: 'My goals',
      subtitle: `${goalsDone} / ${tasks.length} completed`,
      pct: tasks.length > 0 ? Math.round((goalsDone / tasks.length) * 100) : 0,
      icon: CheckSquare,
      complete: tasks.length > 0 && tasks.every((t) => t.done),
    },
  ];

  if (!activeDetail) {
    return (
      <div className="stack-lg">
        <header className="view-header-bar">
          <div className="view-header">
            <h1 className="page-title">Checklists</h1>
            <p className="body-sm">
              Track Museum wings, Mines depths, Town Repairs, tools, Dragon
              magic, friendships, and personal goals.
            </p>
          </div>
          <button
            type="button"
            className="m3-btn m3-btn-filled m3-btn-sm md-interactive"
            onClick={onOpenNewGoal}
          >
            <Plus size={15} strokeWidth={2.4} aria-hidden="true" />
            <span>New goal</span>
          </button>
        </header>

        <div className="checklists-grid">
          {summaryCards.map((card) => {
            const CardIcon = card.icon;
            return (
              <button
                key={card.key}
                type="button"
                className={`checklist-summary-card md-interactive ${
                  card.complete ? 'complete' : ''
                }`}
                onClick={() => {
                  gridScrollYRef.current = window.scrollY;
                  setOnlyMissing(false);
                  setRomanceOnly(false);
                  setActiveDetail(card.key);
                }}
              >
                <div className="checklist-card-top">
                  <span className="event-icon-box" aria-hidden="true">
                    <CardIcon size={18} />
                  </span>
                  <span className="status-pill tabular-nums">{card.pct}%</span>
                </div>
                <div className="stack-sm" style={{ gap: 8, width: '100%' }}>
                  <div className="checklist-card-meta">
                    <div className="title-md">{card.title}</div>
                    <div className="body-sm tabular-nums">{card.subtitle}</div>
                  </div>
                  <div
                    className="progress-track progress-track--thin"
                    aria-hidden="true"
                  >
                    <div
                      className="progress-fill"
                      style={
                        {
                          '--progress': Math.min(1, Math.max(0, card.pct / 100)),
                        } as CSSProperties
                      }
                    />
                  </div>
                </div>
              </button>
            );
          })}
        </div>
      </div>
    );
  }

  const currentTitle =
    summaryCards.find((c) => c.key === activeDetail)?.title ?? 'Checklist';

  const museumListForDetail =
    activeDetail === 'fish'
      ? fishItems
      : activeDetail === 'insects'
        ? insectItems
        : activeDetail === 'flora'
          ? floraItems
          : activeDetail === 'archaeology'
            ? archItems
            : null;

  return (
    <div className="stack-md">
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: 10,
          flexWrap: 'wrap',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          <button
            type="button"
            className="m3-icon-btn tonal md-interactive"
            aria-label="Back to checklists"
            onClick={() => setActiveDetail(null)}
          >
            <ArrowLeft size={20} />
          </button>
          <h1 className="page-title">{currentTitle}</h1>
        </div>

        {(museumListForDetail ||
          activeDetail === 'quests' ||
          activeDetail === 'spells') && (
          <button
            type="button"
            className={`filter-chip md-interactive ${
              onlyMissing ? 'selected' : ''
            }`}
            aria-pressed={onlyMissing}
            onClick={() => setOnlyMissing((v) => !v)}
          >
            {onlyMissing && <Check size={13} />}
            <span>Missing only</span>
          </button>
        )}

        {activeDetail === 'villagers' && (
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <button
              type="button"
              className={`filter-chip md-interactive ${
                romanceOnly ? 'selected' : ''
              }`}
              aria-pressed={romanceOnly}
              onClick={() => setRomanceOnly((v) => !v)}
            >
              {romanceOnly && <Check size={13} />}
              <span>Romance (12)</span>
            </button>
            <button
              type="button"
              className="m3-btn m3-btn-tonal m3-btn-sm md-interactive"
              onClick={onResetDailyGifts}
            >
              <RotateCcw size={14} /> Reset gifts
            </button>
          </div>
        )}

        {activeDetail === 'goals' && (
          <button
            type="button"
            className="m3-btn m3-btn-filled m3-btn-sm md-interactive"
            onClick={onOpenNewGoal}
          >
            <Plus size={15} /> Add goal
          </button>
        )}
      </div>

      {/* Museum Wing Checklists */}
      {museumListForDetail && (
        <div className="stack-sm virtual-list">
          {museumListForDetail
            .filter((item) => !onlyMissing || !museumDone.has(item.id))
            .map((item) => {
              const done = museumDone.has(item.id);
              return (
                <button
                  key={item.id}
                  type="button"
                  className={`check-row md-interactive ${done ? 'done' : ''}`}
                  aria-pressed={done}
                  onClick={() => onToggleMuseum(item.id)}
                >
                  <span className="item-medallion" aria-hidden="true">
                    {getMuseumVisual(item.category, item.name)}
                  </span>
                  <div className="stack-sm" style={{ gap: 2, flex: 1 }}>
                    <span className="title-sm check-title">{item.name}</span>
                    <span className="body-sm">
                      {item.setName} · {(item.seasons as string[]).join('/')} ·{' '}
                      {item.location} · {item.weather}
                    </span>
                  </div>
                  <span className="check-circle" aria-hidden="true">
                    {done && <Check size={14} strokeWidth={3} />}
                  </span>
                </button>
              );
            })}
        </div>
      )}

      {/* All 34 Mistria Villagers */}
      {activeDetail === 'villagers' && (
        <div className="villagers-grid">
          {VILLAGERS.filter((v) => !romanceOnly || v.romanceable).map((v) => {
            const hearts = save.villagerHearts[v.id] ?? 0;
            const gifted = giftedSet.has(v.id);
            const isSpouse = save.marriedTo === v.id;
            return (
              <div key={v.id} className="villager-card">
                <div className="villager-card-top">
                  <div className="villager-card-identity">
                    <VillagerAvatar
                      id={v.id}
                      name={v.name}
                      size="md"
                      accentColor={v.accentColor}
                    />
                    <div className="feed-row-content">
                      <div className="title-sm">
                        {v.name}
                        {isSpouse ? (
                          <span
                            className="status-pill status-pill--accent"
                            style={{ marginLeft: 6 }}
                          >
                            Spouse
                          </span>
                        ) : v.romanceable ? (
                          <span
                            className="subtle-badge"
                            style={{ marginLeft: 6 }}
                          >
                            Romance
                          </span>
                        ) : null}
                      </div>
                      <div className="body-sm">
                        {v.role} · {v.birthdaySeason} {v.birthdayDay}
                      </div>
                    </div>
                  </div>
                  <button
                    type="button"
                    className={`filter-chip md-interactive ${
                      gifted ? 'selected' : ''
                    }`}
                    aria-pressed={gifted}
                    aria-label={`Daily gift for ${v.name}: ${gifted ? 'given' : 'not given'}`}
                    onClick={() => onToggleDailyGift(v.id)}
                  >
                    <Gift size={13} /> {gifted ? 'Gifted' : 'Gift'}
                  </button>
                </div>

                <div className="hearts-row">
                  {Array.from({ length: 10 }, (_, idx) => {
                    const target = idx + 1;
                    const filled = target <= hearts;
                    return (
                      <button
                        key={target}
                        type="button"
                        className={`heart-btn ${filled ? 'filled' : ''}`}
                        aria-label={`Set ${v.name} to ${target} hearts`}
                        onClick={() =>
                          onSetHearts(
                            v.id,
                            hearts === target ? target - 1 : target
                          )
                        }
                      >
                        <Heart
                          size={16}
                          fill={filled ? 'currentColor' : 'none'}
                        />
                      </button>
                    );
                  })}
                  {v.romanceable && (
                    <button
                      type="button"
                      className="m3-btn m3-btn-text m3-btn-sm md-interactive"
                      style={{ marginLeft: 'auto', height: 32 }}
                      onClick={() => onSetSpouse(isSpouse ? '' : v.id)}
                    >
                      {isSpouse ? 'Spouse' : 'Marry'}
                    </button>
                  )}
                </div>

                <div className="body-sm">
                  <strong className="highlight-text">Easy:</strong> {v.easyGift}{' '}
                  · <strong>Loves:</strong> {v.lovedGifts.join(', ')}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Five Mines Biomes (Floors 1–100) */}
      {activeDetail === 'mines' && (
        <div className="stack-md">
          {MINE_BIOMES.map((biome) => {
            const floor = save.mineFloors[biome.key] ?? 0;
            const cleared = floor >= biome.maxFloor;
            const sliderMin = biome.minFloor - 1;
            const displayVal = Math.max(sliderMin, Math.min(biome.maxFloor, floor));
            return (
              <div
                key={biome.key}
                className={`feed-card stack-sm ${
                  cleared ? 'feed-card--complete' : ''
                }`}
                style={{ padding: '18px' }}
              >
                <div
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    gap: 12,
                  }}
                >
                  <div>
                    <h2 className="title-md">
                      {biome.name} ({biome.ore} · {biome.gem})
                    </h2>
                    <div className="body-sm">{biome.unlockNote}</div>
                  </div>
                  <span className="highlight-text label-md tabular-nums">
                    {cleared
                      ? `${biome.sealLabel} reached`
                      : floor < biome.minFloor
                        ? `Not entered`
                        : `Floor ${floor}/${biome.maxFloor}`}
                  </span>
                </div>

                <input
                  id={`mine-slider-${biome.key}`}
                  name={`mine-${biome.key}`}
                  type="range"
                  className="m3-slider"
                  aria-label={`${biome.name} deepest floor reached`}
                  min={sliderMin}
                  max={biome.maxFloor}
                  value={displayVal}
                  onChange={(e) => {
                    const v = Number(e.target.value);
                    onUpdateMineFloor(biome.key, v <= sliderMin ? 0 : v);
                  }}
                />

                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <div style={{ display: 'flex', gap: 8 }}>
                    <button
                      type="button"
                      className="filter-chip md-interactive tabular-nums"
                      aria-label={`Decrease ${biome.name} by 5 floors`}
                      onClick={() => {
                        const next = displayVal - 5;
                        onUpdateMineFloor(
                          biome.key,
                          next <= sliderMin ? 0 : next
                        );
                      }}
                    >
                      -5
                    </button>
                    <button
                      type="button"
                      className="filter-chip md-interactive tabular-nums"
                      aria-label={`Increase ${biome.name} by 5 floors`}
                      onClick={() => {
                        const base = floor < biome.minFloor ? sliderMin : floor;
                        onUpdateMineFloor(
                          biome.key,
                          Math.min(biome.maxFloor, base + 5)
                        );
                      }}
                    >
                      +5 floors
                    </button>
                  </div>
                  {!cleared && (
                    <button
                      type="button"
                      className="m3-btn m3-btn-tonal m3-btn-sm md-interactive"
                      onClick={() =>
                        onUpdateMineFloor(biome.key, biome.maxFloor)
                      }
                    >
                      Reach F{biome.maxFloor}
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Town Repairs & Main Story Quests */}
      {activeDetail === 'quests' && (
        <div className="stack-sm virtual-list">
          {MISTRIA_QUESTS.filter(
            (q) => !onlyMissing || !questDone.has(q.id)
          ).map((quest) => {
            const done = questDone.has(quest.id);
            return (
              <button
                key={quest.id}
                type="button"
                className={`check-row md-interactive ${done ? 'done' : ''}`}
                aria-pressed={done}
                onClick={() => onToggleQuest(quest.id)}
              >
                <div className="stack-sm" style={{ gap: 2, flex: 1 }}>
                  <span className="title-sm check-title">{quest.title}</span>
                  <span className="body-sm">
                    {quest.gate} · Needs: {quest.materials}
                  </span>
                  <span className="body-sm highlight-text">
                    Unlocks: {quest.unlocks}
                  </span>
                </div>
                <span className="check-circle" aria-hidden="true">
                  {done && <Check size={14} strokeWidth={3} />}
                </span>
              </button>
            );
          })}
        </div>
      )}

      {/* Blacksmith & Tackle Tool Tiers */}
      {activeDetail === 'tools' && (
        <div className="feed-card stack-md" style={{ padding: 20 }}>
          {TOOL_LABELS.map((item) => (
            <div key={item.key} className="glass-field">
              <label
                htmlFor={`tool-tier-${item.key}`}
                className="glass-field-label"
              >
                {item.label}{' '}
                <span style={{ opacity: 0.75, fontWeight: 400 }}>
                  — {item.note}
                </span>
              </label>
              <select
                id={`tool-tier-${item.key}`}
                className="glass-field-input glass-field-select"
                value={save.toolTiers[item.key]}
                onChange={(e) =>
                  onUpdateToolTier(item.key, e.target.value as ToolTier)
                }
              >
                {TOOL_TIERS.map((tier) => (
                  <option key={tier} value={tier}>
                    {tier}
                  </option>
                ))}
              </select>
            </div>
          ))}
        </div>
      )}

      {/* Caldarus Dragon Spells & Blessings */}
      {activeDetail === 'spells' && (
        <div className="stack-sm">
          {DRAGON_SPELLS.filter(
            (sp) => !onlyMissing || !spellDone.has(sp.id)
          ).map((sp) => {
            const done = spellDone.has(sp.id);
            return (
              <button
                key={sp.id}
                type="button"
                className={`check-row md-interactive ${done ? 'done' : ''}`}
                aria-pressed={done}
                onClick={() => onToggleSpell(sp.id)}
              >
                <div className="stack-sm" style={{ gap: 2, flex: 1 }}>
                  <span className="title-sm check-title">
                    {sp.name} · {sp.manaCost}
                  </span>
                  <span className="body-sm">{sp.effect}</span>
                  <span className="body-sm highlight-text">
                    Source: {sp.source}
                  </span>
                </div>
                <span className="check-circle" aria-hidden="true">
                  {done && <Check size={14} strokeWidth={3} />}
                </span>
              </button>
            );
          })}
        </div>
      )}

      {/* Custom Goals */}
      {activeDetail === 'goals' && (
        <div className="stack-sm">
          {tasks.length === 0 ? (
            <div
              className="feed-card"
              style={{ padding: 28, textAlign: 'center' }}
            >
              <p className="body-md" style={{ marginBottom: 16 }}>
                No personal goals yet. Tap Add goal or the + button to create
                one.
              </p>
              <button
                type="button"
                className="m3-btn m3-btn-filled md-interactive"
                onClick={onOpenNewGoal}
              >
                <Plus size={16} /> Create goal
              </button>
            </div>
          ) : (
            tasks.map((task) => (
              <div
                key={task.id}
                style={{ display: 'flex', alignItems: 'center', gap: 8 }}
              >
                <button
                  type="button"
                  className={`check-row md-interactive ${
                    task.done ? 'done' : ''
                  }`}
                  aria-pressed={task.done}
                  onClick={() => onToggleTask(task)}
                >
                  <span className="check-circle" aria-hidden="true">
                    {task.done && <Check size={14} strokeWidth={3} />}
                  </span>
                  <div className="stack-sm" style={{ gap: 2, flex: 1 }}>
                    <span className="title-sm check-title">{task.title}</span>
                    <span className="body-sm">
                      {task.notes
                        ? `${task.notes} · ${task.season}`
                        : task.season}
                    </span>
                  </div>
                </button>
                <button
                  type="button"
                  className="m3-icon-btn md-interactive"
                  aria-label={`Delete ${task.title}`}
                  onClick={() => onDeleteTask(task.id)}
                >
                  <Trash2 size={17} color="var(--md-sys-color-error)" />
                </button>
              </div>
            ))
          )}
        </div>
      )}
    </div>
  );
}
