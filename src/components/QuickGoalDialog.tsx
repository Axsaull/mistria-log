import { useEffect, useState, type FormEvent } from 'react';
import { Plus, X } from 'lucide-react';
import { SEASONS } from '../data/mistriaData';
import type { Season, TaskCategory, TaskSeason } from '../types';
import { GlassDialog } from './GlassDialog';

interface QuickGoalDialogProps {
  open: boolean;
  currentSeason: Season;
  isSignedIn: boolean;
  onClose: () => void;
  onCreateTask: (input: {
    title: string;
    season: TaskSeason;
    category: TaskCategory;
    notes: string;
  }) => Promise<void>;
}

const TASK_CATEGORIES: TaskCategory[] = [
  'Farming',
  'Mines & Seals',
  'Museum',
  'Town Repairs',
  'Villagers',
  'Ranching & Magic',
];

export function QuickGoalDialog({
  open,
  currentSeason,
  isSignedIn,
  onClose,
  onCreateTask,
}: QuickGoalDialogProps) {
  const [title, setTitle] = useState('');
  const [season, setSeason] = useState<TaskSeason>(currentSeason);
  const [category, setCategory] = useState<TaskCategory>('Farming');
  const [notes, setNotes] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (open) {
      setSeason(currentSeason);
    }
  }, [open, currentSeason]);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    const clean = title.trim();
    if (!clean) return;
    setSaving(true);
    try {
      await onCreateTask({
        title: clean.slice(0, 120),
        season,
        category,
        notes: notes.trim().slice(0, 300),
      });
      setTitle('');
      setNotes('');
      onClose();
    } finally {
      setSaving(false);
    }
  }

  return (
    <GlassDialog
      open={open}
      onClose={onClose}
      ariaLabelledBy="quick-goal-title"
      variant="sheet"
    >
      <div className="stack-md">
        <div className="sheet-handle" aria-hidden="true" />
        <div className="dialog-header-row">
          <div>
            <h2 id="quick-goal-title" className="section-heading">
              New goal
            </h2>
            <p className="body-sm" style={{ marginTop: 2 }}>
              Add a Fields of Mistria reminder to your synced checklist.
            </p>
          </div>
          <button
            type="button"
            className="m3-icon-btn md-interactive"
            aria-label="Close dialog"
            onClick={onClose}
          >
            <X size={20} />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="stack-md">
          <div className="glass-field">
            <label htmlFor="fab-goal-title" className="glass-field-label">
              Goal title
            </label>
            <input
              id="fab-goal-title"
              className="glass-field-input"
              type="text"
              maxLength={120}
              required
              autoFocus
              placeholder="e.g. Save spare Stone Loach for Water Seal"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
            />
          </div>

          <div className="grid-2">
            <div className="glass-field">
              <label htmlFor="fab-goal-season" className="glass-field-label">
                Season
              </label>
              <select
                id="fab-goal-season"
                className="glass-field-input glass-field-select"
                value={season}
                onChange={(e) => setSeason(e.target.value as TaskSeason)}
              >
                <option value="All">Any season</option>
                {SEASONS.map((s) => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </select>
            </div>

            <div className="glass-field">
              <label htmlFor="fab-goal-category" className="glass-field-label">
                Category
              </label>
              <select
                id="fab-goal-category"
                className="glass-field-input glass-field-select"
                value={category}
                onChange={(e) => setCategory(e.target.value as TaskCategory)}
              >
                {TASK_CATEGORIES.map((c) => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="glass-field">
            <label htmlFor="fab-goal-notes" className="glass-field-label">
              Notes (optional)
            </label>
            <input
              id="fab-goal-notes"
              className="glass-field-input"
              type="text"
              maxLength={300}
              placeholder="Weather, mine floor, or gift details"
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
            />
          </div>

          <div className="dialog-actions">
            <button
              type="button"
              className="m3-btn m3-btn-text md-interactive"
              onClick={onClose}
            >
              Cancel
            </button>
            <button
              type="submit"
              className="m3-btn m3-btn-filled md-interactive"
              disabled={saving}
            >
              <Plus size={16} />
              <span>
                {saving
                  ? 'Saving...'
                  : isSignedIn
                    ? 'Add goal'
                    : 'Sign in & add'}
              </span>
            </button>
          </div>
        </form>
      </div>
    </GlassDialog>
  );
}
