import { useEffect, useState, type FormEvent } from 'react';
import { FolderPlus, Trash2, X } from 'lucide-react';
import type { FarmSave } from '../types';
import { calculateTownRank } from '../utils/progress';
import { GlassDialog } from './GlassDialog';

interface SaveManagerModalProps {
  open: boolean;
  saves: FarmSave[];
  activeSave: FarmSave;
  isSignedIn: boolean;
  onClose: () => void;
  onSelectSave: (saveId: string) => void;
  onCreateSave: (farmName: string, farmerName: string) => Promise<void>;
  onRenameSave: (farmName: string, farmerName: string) => Promise<void>;
  onDeleteSave: (saveId: string) => Promise<void>;
}

export function SaveManagerModal({
  open,
  saves,
  activeSave,
  isSignedIn,
  onClose,
  onSelectSave,
  onCreateSave,
  onRenameSave,
  onDeleteSave,
}: SaveManagerModalProps) {
  const [editFarmName, setEditFarmName] = useState(activeSave.farmName);
  const [editFarmerName, setEditFarmerName] = useState(activeSave.farmerName);
  const [newFarmName, setNewFarmName] = useState('');
  const [newFarmerName, setNewFarmerName] = useState('');
  const [busy, setBusy] = useState(false);
  const [confirmDeleteId, setConfirmDeleteId] = useState<string | null>(null);

  useEffect(() => {
    if (open) {
      setEditFarmName(activeSave.farmName);
      setEditFarmerName(activeSave.farmerName);
      setConfirmDeleteId(null);
    }
  }, [open, activeSave.farmName, activeSave.farmerName]);

  async function handleRename(e: FormEvent) {
    e.preventDefault();
    if (!editFarmName.trim() || !editFarmerName.trim()) return;
    setBusy(true);
    try {
      await onRenameSave(
        editFarmName.trim().slice(0, 60),
        editFarmerName.trim().slice(0, 40)
      );
      onClose();
    } finally {
      setBusy(false);
    }
  }

  async function handleCreate(e: FormEvent) {
    e.preventDefault();
    if (!newFarmName.trim() || !newFarmerName.trim()) return;
    setBusy(true);
    try {
      await onCreateSave(
        newFarmName.trim().slice(0, 60),
        newFarmerName.trim().slice(0, 40)
      );
      setNewFarmName('');
      setNewFarmerName('');
      onClose();
    } finally {
      setBusy(false);
    }
  }

  return (
    <GlassDialog
      open={open}
      onClose={onClose}
      ariaLabelledBy="save-modal-title"
      variant="sheet"
    >
      <div className="stack-md">
        <div className="sheet-handle" aria-hidden="true" />
        <div className="dialog-header-row">
          <div>
            <h2 id="save-modal-title" className="section-heading">
              Farm saves
            </h2>
            <p className="body-sm" style={{ marginTop: 2 }}>
              Switch between or create synced Fields of Mistria farm profiles.
            </p>
          </div>
          <button
            type="button"
            className="m3-icon-btn md-interactive"
            aria-label="Close modal"
            onClick={onClose}
          >
            <X size={20} />
          </button>
        </div>

        <form onSubmit={handleRename} className="stack-sm">
          <h3 className="label-md highlight-text">Active farm</h3>
          <div className="grid-2">
            <div className="glass-field">
              <label htmlFor="edit-farm-name" className="glass-field-label">
                Farm name
              </label>
              <input
                id="edit-farm-name"
                className="glass-field-input"
                type="text"
                maxLength={60}
                required
                value={editFarmName}
                onChange={(e) => setEditFarmName(e.target.value)}
              />
            </div>
            <div className="glass-field">
              <label htmlFor="edit-farmer-name" className="glass-field-label">
                Farmer name
              </label>
              <input
                id="edit-farmer-name"
                className="glass-field-input"
                type="text"
                maxLength={40}
                required
                value={editFarmerName}
                onChange={(e) => setEditFarmerName(e.target.value)}
              />
            </div>
          </div>
          <div className="dialog-actions">
            <button
              type="submit"
              className="m3-btn m3-btn-filled m3-btn-sm md-interactive"
              disabled={busy}
            >
              {isSignedIn ? 'Save changes' : 'Sign in & save'}
            </button>
          </div>
        </form>

        {saves.length > 0 && (
          <div className="stack-sm dialog-section-divider">
            <h3 className="label-md highlight-text">
              Your saves ({saves.length})
            </h3>
            {saves.map((s) => {
              const rank = calculateTownRank(s);
              const isActive = s.id === activeSave.id;
              const isConfirming = confirmDeleteId === s.id;
              return (
                <div
                  key={s.id}
                  className={`save-profile-row ${isActive ? 'active' : ''}`}
                >
                  <button
                    type="button"
                    className="save-profile-select"
                    onClick={() => {
                      onSelectSave(s.id);
                      onClose();
                    }}
                  >
                    <div className="title-sm">
                      {s.farmName} ({s.farmerName})
                    </div>
                    <div className="body-sm tabular-nums">
                      Year {s.year}, {s.season} {s.day} · {rank.rankName} Star (
                      {rank.rankLevel}/100)
                    </div>
                  </button>

                  {saves.length > 1 &&
                    (isConfirming ? (
                      <div style={{ display: 'flex', gap: 6, flexShrink: 0 }}>
                        <button
                          type="button"
                          autoFocus
                          className="m3-btn m3-btn-text m3-btn-sm md-interactive"
                          aria-label={`Keep ${s.farmName}`}
                          onClick={() => setConfirmDeleteId(null)}
                        >
                          Keep
                        </button>
                        <button
                          type="button"
                          className="m3-btn m3-btn-danger m3-btn-sm md-interactive"
                          aria-label={`Delete ${s.farmName}`}
                          disabled={busy}
                          onClick={async () => {
                            setBusy(true);
                            try {
                              await onDeleteSave(s.id);
                              setConfirmDeleteId(null);
                            } finally {
                              setBusy(false);
                            }
                          }}
                        >
                          Delete
                        </button>
                      </div>
                    ) : (
                      <button
                        type="button"
                        className="m3-icon-btn md-interactive"
                        aria-label={`Delete ${s.farmName}`}
                        onClick={() => setConfirmDeleteId(s.id)}
                      >
                        <Trash2 size={17} color="var(--md-sys-color-error)" />
                      </button>
                    ))}
                </div>
              );
            })}
          </div>
        )}

        <form
          onSubmit={handleCreate}
          className="stack-sm dialog-section-divider"
        >
          <h3 className="label-md highlight-text">New farm save</h3>
          <div className="grid-2">
            <div className="glass-field">
              <label htmlFor="new-farm-name" className="glass-field-label">
                New farm name
              </label>
              <input
                id="new-farm-name"
                className="glass-field-input"
                type="text"
                maxLength={60}
                required
                placeholder="e.g. Moonstone Meadow"
                value={newFarmName}
                onChange={(e) => setNewFarmName(e.target.value)}
              />
            </div>
            <div className="glass-field">
              <label htmlFor="new-farmer-name" className="glass-field-label">
                Farmer name
              </label>
              <input
                id="new-farmer-name"
                className="glass-field-input"
                type="text"
                maxLength={40}
                required
                placeholder="e.g. Ari"
                value={newFarmerName}
                onChange={(e) => setNewFarmerName(e.target.value)}
              />
            </div>
          </div>
          <div className="dialog-actions">
            <button
              type="submit"
              className="m3-btn m3-btn-tonal m3-btn-sm md-interactive"
              disabled={busy}
            >
              <FolderPlus size={15} /> Create save
            </button>
          </div>
        </form>
      </div>
    </GlassDialog>
  );
}
