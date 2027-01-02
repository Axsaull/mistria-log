import { useDeferredValue, useMemo, useState } from 'react';
import { Check, Heart, Search, X } from 'lucide-react';
import {
  MISTRIA_QUESTS,
  MUSEUM_ITEMS,
  SEAL_GROUPS,
  VILLAGERS,
} from '../data/mistriaData';
import type { FarmSave } from '../types';
import { getMuseumVisual, getSealVisual } from '../utils/itemIcons';
import { VillagerAvatar } from './VillagerAvatar';

type SearchCategory =
  | 'villagers'
  | 'fish'
  | 'insects'
  | 'flora'
  | 'archaeology'
  | 'seals'
  | 'quests';

interface SearchViewProps {
  save: FarmSave;
  onToggleSealItem: (itemId: string) => void;
  onToggleMuseum: (itemId: string) => void;
  onToggleQuest: (questId: string) => void;
  onSetHearts: (villagerId: string, hearts: number) => void;
}

const PILLS: Array<{ key: SearchCategory; label: string }> = [
  { key: 'villagers', label: 'Characters' },
  { key: 'fish', label: 'Fish' },
  { key: 'insects', label: 'Insects' },
  { key: 'flora', label: 'Flora' },
  { key: 'archaeology', label: 'Archaeology' },
  { key: 'seals', label: 'Seals' },
  { key: 'quests', label: 'Town Repairs' },
];

export function SearchView({
  save,
  onToggleSealItem,
  onToggleMuseum,
  onToggleQuest,
  onSetHearts,
}: SearchViewProps) {
  const [queryText, setQueryText] = useState('');
  const deferredQuery = useDeferredValue(queryText);
  const [activeCat, setActiveCat] = useState<SearchCategory | null>(null);

  const sealDone = useMemo(
    () => new Set(save.completedSeals),
    [save.completedSeals]
  );
  const museumDone = useMemo(
    () => new Set(save.donatedMuseum),
    [save.donatedMuseum]
  );
  const questDone = useMemo(
    () => new Set(save.completedQuests),
    [save.completedQuests]
  );

  const allSealItems = useMemo(
    () =>
      SEAL_GROUPS.flatMap((g) =>
        g.bundles.flatMap((b) =>
          b.items.map((item) => ({
            ...item,
            bundleName: b.name,
            groupName: g.name,
          }))
        )
      ),
    []
  );

  const q = deferredQuery.trim().toLowerCase();
  const showResults = q.length > 0 || activeCat !== null;

  const villagerMatches = useMemo(() => {
    if (!showResults || (activeCat && activeCat !== 'villagers')) return [];
    return VILLAGERS.filter(
      (v) =>
        !q ||
        v.name.toLowerCase().includes(q) ||
        v.role.toLowerCase().includes(q) ||
        v.easyGift.toLowerCase().includes(q) ||
        v.lovedGifts.some((g) => g.toLowerCase().includes(q))
    );
  }, [activeCat, q, showResults]);

  const museumMatches = useMemo(() => {
    if (!showResults) return [];
    if (
      activeCat &&
      activeCat !== 'fish' &&
      activeCat !== 'insects' &&
      activeCat !== 'flora' &&
      activeCat !== 'archaeology'
    ) {
      return [];
    }
    return MUSEUM_ITEMS.filter((item) => {
      if (activeCat === 'fish' && item.category !== 'Fish') return false;
      if (activeCat === 'insects' && item.category !== 'Insects') return false;
      if (activeCat === 'flora' && item.category !== 'Flora') return false;
      if (activeCat === 'archaeology' && item.category !== 'Archaeology') {
        return false;
      }
      return (
        !q ||
        item.name.toLowerCase().includes(q) ||
        item.location.toLowerCase().includes(q) ||
        item.setName.toLowerCase().includes(q) ||
        item.category.toLowerCase().includes(q)
      );
    });
  }, [activeCat, q, showResults]);

  const sealMatches = useMemo(() => {
    if (!showResults || (activeCat && activeCat !== 'seals')) return [];
    return allSealItems.filter(
      (o) =>
        !q ||
        o.name.toLowerCase().includes(q) ||
        o.bundleName.toLowerCase().includes(q) ||
        o.source.toLowerCase().includes(q)
    );
  }, [activeCat, allSealItems, q, showResults]);

  const questMatches = useMemo(() => {
    if (!showResults || (activeCat && activeCat !== 'quests')) return [];
    return MISTRIA_QUESTS.filter(
      (item) =>
        !q ||
        item.title.toLowerCase().includes(q) ||
        item.materials.toLowerCase().includes(q) ||
        item.unlocks.toLowerCase().includes(q)
    );
  }, [activeCat, q, showResults]);

  const totalMatches =
    villagerMatches.length +
    museumMatches.length +
    sealMatches.length +
    questMatches.length;

  return (
    <div className="stack-md">
      <header className="view-header">
        <h1 className="page-title">Search</h1>
        <p className="body-sm">
          Find villagers, loved gifts, fish, insects, flora, artifacts, Mine
          seals, and town repairs.
        </p>
      </header>

      <div className="search-top-bar">
        <Search size={20} className="search-leading-icon" aria-hidden="true" />
        <input
          id="mistria-search-input"
          name="q"
          type="search"
          placeholder="Search villagers, gifts, Stone Loach, seals..."
          value={queryText}
          onChange={(e) => setQueryText(e.target.value)}
          aria-label="Search Fields of Mistria villagers, museum items, Mine seals, and quests"
        />
        {(queryText || activeCat) && (
          <button
            type="button"
            className="m3-icon-btn md-interactive"
            aria-label="Clear search"
            onClick={() => {
              setQueryText('');
              setActiveCat(null);
            }}
          >
            <X size={18} />
          </button>
        )}
      </div>

      <div
        className="category-pills-wrap"
        role="group"
        aria-label="Search categories"
      >
        {PILLS.map((pill) => {
          const active = activeCat === pill.key;
          return (
            <button
              key={pill.key}
              type="button"
              className={`filter-chip md-interactive ${active ? 'selected' : ''}`}
              aria-pressed={active}
              onClick={() => setActiveCat(active ? null : pill.key)}
            >
              <span>{pill.label}</span>
            </button>
          );
        })}
      </div>

      {!showResults && (
        <div className="feed-card search-empty-card">
          <div className="stack-sm">
            <h2 className="title-md">Quick index</h2>
            <p className="body-sm tabular-nums">
              Browse {VILLAGERS.length} Mistria characters, {MUSEUM_ITEMS.length}{' '}
              museum entries, {allSealItems.length} Mine seal & set offerings,
              and {MISTRIA_QUESTS.length} town repair quests by typing above or
              selecting a category.
            </p>
          </div>
        </div>
      )}

      {showResults && (
        <div className="stack-lg">
          {totalMatches === 0 && (
            <div className="feed-card search-empty-card">
              <p className="body-sm">
                No matches found for “{deferredQuery}”. Try another villager,
                gift, or mine biome.
              </p>
            </div>
          )}

          {villagerMatches.length > 0 && (
            <section className="feed-section">
              <div className="section-header-row">
                <h2 className="section-heading">Characters</h2>
                <span className="section-count tabular-nums">
                  {villagerMatches.length}
                </span>
              </div>
              <div className="villagers-grid">
                {villagerMatches.map((v) => {
                  const hearts = save.villagerHearts[v.id] ?? 0;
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
                              {v.romanceable ? (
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
                          className="filter-chip md-interactive tabular-nums"
                          aria-label={`Increase hearts for ${v.name}, currently ${hearts} of 10`}
                          onClick={() => onSetHearts(v.id, (hearts + 1) % 11)}
                        >
                          <Heart
                            size={14}
                            fill={hearts > 0 ? 'var(--heart-filled)' : 'none'}
                            color="var(--heart-filled)"
                          />
                          <span>{hearts}/10</span>
                        </button>
                      </div>
                      <div className="body-sm villager-card-gifts">
                        <strong className="highlight-text">Easy:</strong>{' '}
                        {v.easyGift} · <strong>Loves:</strong>{' '}
                        {v.lovedGifts.join(', ')}
                      </div>
                    </div>
                  );
                })}
              </div>
            </section>
          )}

          {museumMatches.length > 0 && (
            <section className="stack-sm virtual-list">
              <h2 className="title-md tabular-nums">
                {activeCat === 'fish'
                  ? 'Fish'
                  : activeCat === 'insects'
                    ? 'Insects'
                    : activeCat === 'flora'
                      ? 'Flora'
                      : activeCat === 'archaeology'
                        ? 'Archaeology'
                        : 'Museum'}{' '}
                ({museumMatches.length})
              </h2>
              {museumMatches.map((item) => {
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
                        {item.setName} · {item.location} ·{' '}
                        {(item.seasons as string[]).join('/')}
                      </span>
                    </div>
                    <span className="check-circle" aria-hidden="true">
                      {done && <Check size={14} strokeWidth={3} />}
                    </span>
                  </button>
                );
              })}
            </section>
          )}

          {sealMatches.length > 0 && (
            <section className="stack-sm virtual-list">
              <h2 className="title-md tabular-nums">
                Mines seals & sets ({sealMatches.length})
              </h2>
              {sealMatches.map((item) => {
                const done = sealDone.has(item.id);
                const visual = getSealVisual(item.id);
                return (
                  <button
                    key={item.id}
                    type="button"
                    className={`check-row md-interactive ${done ? 'done' : ''}`}
                    aria-pressed={done}
                    onClick={() => onToggleSealItem(item.id)}
                  >
                    <span className="item-medallion" aria-hidden="true">
                      {visual.emoji}
                    </span>
                    <div className="stack-sm" style={{ gap: 2, flex: 1 }}>
                      <span className="title-sm check-title">{item.name}</span>
                      <span className="body-sm">
                        {item.bundleName} · {item.source}
                      </span>
                    </div>
                    <span className="check-circle" aria-hidden="true">
                      {done && <Check size={14} strokeWidth={3} />}
                    </span>
                  </button>
                );
              })}
            </section>
          )}

          {questMatches.length > 0 && (
            <section className="stack-sm virtual-list">
              <h2 className="title-md tabular-nums">
                Town repairs & quests ({questMatches.length})
              </h2>
              {questMatches.map((quest) => {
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
                      <span className="title-sm check-title">
                        {quest.title}
                      </span>
                      <span className="body-sm">
                        {quest.materials} · Unlocks: {quest.unlocks}
                      </span>
                    </div>
                    <span className="check-circle" aria-hidden="true">
                      {done && <Check size={14} strokeWidth={3} />}
                    </span>
                  </button>
                );
              })}
            </section>
          )}
        </div>
      )}
    </div>
  );
}
