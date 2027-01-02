import { useMemo, useState, type CSSProperties } from 'react';
import { Award, Check, X } from 'lucide-react';
import { SEAL_GROUPS } from '../data/mistriaData';
import type { FarmSave, SealBundle } from '../types';
import { getSealVisual } from '../utils/itemIcons';
import { GlassDialog } from './GlassDialog';

interface SealsViewProps {
  save: FarmSave;
  onToggleSealItem: (itemId: string) => void;
}

export function SealsView({ save, onToggleSealItem }: SealsViewProps) {
  const [openBundle, setOpenBundle] = useState<{
    groupName: string;
    bundle: SealBundle;
  } | null>(null);

  const completedSet = useMemo(
    () => new Set(save.completedSeals),
    [save.completedSeals]
  );

  const totalBundles = useMemo(
    () => SEAL_GROUPS.reduce((sum, g) => sum + g.bundles.length, 0),
    []
  );
  const completedBundles = useMemo(
    () =>
      SEAL_GROUPS.reduce(
        (sum, g) =>
          sum +
          g.bundles.filter(
            (b) =>
              b.items.filter((i) => completedSet.has(i.id)).length >=
              b.requiredCount
          ).length,
        0
      ),
    [completedSet]
  );

  return (
    <div className="stack-lg">
      <header className="view-header-bar">
        <div className="view-header">
          <h1 className="page-title">Seals & key sets</h1>
          <p className="body-sm">
            Select any Mines seal or seasonal collection to track offerings and
            biome unlocks.
          </p>
        </div>
        <div className="header-progress-pill">
          <span className="tabular-nums label-md">
            {completedBundles} / {totalBundles} complete
          </span>
          <div className="progress-track progress-track--thin" aria-hidden="true">
            <div
              className="progress-fill"
              style={
                {
                  '--progress':
                    totalBundles > 0 ? completedBundles / totalBundles : 0,
                } as CSSProperties
              }
            />
          </div>
        </div>
      </header>

      {SEAL_GROUPS.map((group) => {
        const doneBundles = group.bundles.filter(
          (b) =>
            b.items.filter((i) => completedSet.has(i.id)).length >=
            b.requiredCount
        ).length;

        return (
          <section key={group.id} className="feed-section">
            <div className="section-header-row">
              <h2 className="section-heading">{group.name}</h2>
              <span className="section-count tabular-nums">
                {doneBundles} / {group.bundles.length}
              </span>
            </div>

            <div className="bundles-grid">
              {group.bundles.map((bundle) => {
                const offeredCount = bundle.items.filter((i) =>
                  completedSet.has(i.id)
                ).length;
                const remaining = Math.max(
                  0,
                  bundle.requiredCount - offeredCount
                );
                const isComplete = remaining === 0;
                const previewItems = bundle.items.slice(0, 3);

                return (
                  <button
                    key={bundle.id}
                    type="button"
                    className={`bundle-tile md-interactive ${
                      isComplete ? 'complete' : ''
                    }`}
                    onClick={() =>
                      setOpenBundle({ groupName: group.name, bundle })
                    }
                  >
                    <span
                      className="bundle-corner-badge tabular-nums"
                      aria-hidden="true"
                    >
                      {isComplete ? (
                        <Check size={14} strokeWidth={3} />
                      ) : (
                        remaining
                      )}
                    </span>

                    <span className="bundle-tile-title">
                      {bundle.name}
                      <span className="sr-only">
                        {isComplete
                          ? ', completed'
                          : `, ${remaining} item${remaining === 1 ? '' : 's'} remaining`}
                      </span>
                    </span>

                    <div className="bundle-medallions" aria-hidden="true">
                      {previewItems.map((item) => {
                        const visual = getSealVisual(item.id);
                        const itemDone = completedSet.has(item.id);
                        return (
                          <span
                            key={item.id}
                            className={`item-medallion ${
                              itemDone ? 'checked-dot' : ''
                            }`}
                          >
                            <span>{visual.emoji}</span>
                            {(item.qty ?? visual.qty) && (
                              <span className="medallion-pip">
                                {item.qty ?? visual.qty}
                              </span>
                            )}
                          </span>
                        );
                      })}
                    </div>
                  </button>
                );
              })}
            </div>
          </section>
        );
      })}

      <GlassDialog
        open={Boolean(openBundle)}
        onClose={() => setOpenBundle(null)}
        ariaLabelledBy="seal-sheet-title"
        variant="sheet"
      >
        {openBundle && (
          <div className="stack-md">
            <div className="sheet-handle" aria-hidden="true" />
            <div className="dialog-header-row">
              <div>
                <h2 id="seal-sheet-title" className="section-heading">
                  {openBundle.bundle.name}
                </h2>
                <p className="body-sm" style={{ marginTop: 4 }}>
                  <Award
                    size={13}
                    style={{ verticalAlign: -2, marginRight: 4 }}
                    aria-hidden="true"
                  />
                  Unlocks: {openBundle.bundle.reward}
                </p>
              </div>
              <button
                type="button"
                className="m3-icon-btn md-interactive"
                aria-label="Close seal sheet"
                onClick={() => setOpenBundle(null)}
              >
                <X size={20} />
              </button>
            </div>

            <div className="stack-sm">
              {openBundle.bundle.items.map((item) => {
                const done = completedSet.has(item.id);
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
                        {(item.seasons as string[]).join(' / ')} · {item.source}
                      </span>
                    </div>
                    <span className="check-circle" aria-hidden="true">
                      {done && <Check size={14} strokeWidth={3} />}
                    </span>
                  </button>
                );
              })}
            </div>
          </div>
        )}
      </GlassDialog>
    </div>
  );
}
