import { useMemo, type CSSProperties } from 'react';
import type { User } from 'firebase/auth';
import {
  Cloud,
  CloudOff,
  LogIn,
  LogOut,
  Monitor,
  Moon,
  SlidersHorizontal,
  Smartphone,
  Sun,
  Trophy,
} from 'lucide-react';
import type { FarmSave } from '../types';
import { calculateTownRank } from '../utils/progress';

export type ThemePreference = 'system' | 'light' | 'dark';

interface AssistantViewProps {
  save: FarmSave;
  user: User | null;
  authReady: boolean;
  syncing: boolean;
  themePref: ThemePreference;
  isStandalone: boolean;
  onChangeTheme: (pref: ThemePreference) => void;
  onOpenSaveModal: () => void;
  onSignIn: () => void;
  onSignOut: () => void;
}

export function AssistantView({
  save,
  user,
  authReady,
  syncing,
  themePref,
  isStandalone,
  onChangeTheme,
  onOpenSaveModal,
  onSignIn,
  onSignOut,
}: AssistantViewProps) {
  const rank = useMemo(() => calculateTownRank(save), [save]);

  return (
    <div className="stack-lg">
      <header className="view-header">
        <h1 className="page-title">Assistant</h1>
        <p className="body-sm">
          Town Rank overview, cloud sync, farm profiles, and appearance settings.
        </p>
      </header>

      <div className="assistant-grid">
        {/* Town Rank Summary */}
        <section className="feed-section">
          <h2 className="section-heading">Town rank</h2>
          <div
            className="feed-card feed-card--elevated stack-md"
            style={{ padding: 20 }}
          >
            <div className="rank-header-row">
              <div>
                <div
                  className="title-md"
                  style={{ display: 'flex', alignItems: 'center', gap: 8 }}
                >
                  <Trophy
                    size={17}
                    color="var(--accent-highlight)"
                    aria-hidden="true"
                  />
                  <span>
                    {rank.rankName} Star · {save.farmName}
                  </span>
                </div>
                <p className="body-sm tabular-nums" style={{ marginTop: 4 }}>
                  Level {rank.rankLevel} / 100 · {rank.nextRankLabel}
                </p>
              </div>
              <span className="rank-medallion tabular-nums" aria-hidden="true">
                {rank.rankShort}
              </span>
            </div>

            <div className="stack-sm">
              {[
                { label: 'Town repairs & quests', pct: rank.repairsPercent },
                { label: 'Museum donations', pct: rank.museumPercent },
                { label: 'Mines seals & depths', pct: rank.minesPercent },
                { label: 'Tools & Dragon magic', pct: rank.masteryPercent },
              ].map((pillar) => (
                <div key={pillar.label} className="stack-sm" style={{ gap: 6 }}>
                  <div className="pillar-label-row">
                    <span>{pillar.label}</span>
                    <span className="highlight-text tabular-nums">
                      {pillar.pct}%
                    </span>
                  </div>
                  <div className="progress-track">
                    <div
                      className="progress-fill"
                      style={
                        {
                          '--progress': Math.min(1, Math.max(0, pillar.pct / 100)),
                        } as CSSProperties
                      }
                    />
                  </div>
                </div>
              ))}
            </div>
          </div>
        </section>

        <div className="stack-lg">
          {/* Cloud Sync & Farm Saves */}
          <section className="feed-section">
            <h2 className="section-heading">Farm & cloud sync</h2>
            <div className="feed-card">
              <div
                className="feed-row"
                style={{ justifyContent: 'space-between', flexWrap: 'wrap' }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                  {user ? (
                    <Cloud
                      size={18}
                      color="var(--accent-highlight)"
                      aria-hidden="true"
                    />
                  ) : (
                    <CloudOff
                      size={18}
                      color="var(--md-sys-color-on-surface-variant)"
                      aria-hidden="true"
                    />
                  )}
                  <div>
                    <div className="title-sm">
                      {user
                        ? syncing
                          ? 'Syncing...'
                          : 'Cloud sync active'
                        : 'Preview mode'}
                    </div>
                    <div className="body-sm">
                      {user
                        ? user.email ?? 'Signed in with Google'
                        : 'Sign in with Google to save & sync across devices'}
                    </div>
                  </div>
                </div>

                {user ? (
                  <button
                    type="button"
                    id="sign-out-btn"
                    className="m3-btn m3-btn-tonal m3-btn-sm md-interactive"
                    onClick={onSignOut}
                  >
                    <LogOut size={15} /> Sign out
                  </button>
                ) : (
                  <button
                    type="button"
                    id="sign-in-btn"
                    className="m3-btn m3-btn-filled m3-btn-sm md-interactive"
                    disabled={!authReady}
                    onClick={onSignIn}
                  >
                    <LogIn size={15} /> Sign in with Google
                  </button>
                )}
              </div>

              <button
                type="button"
                id="open-save-manager-btn"
                className="feed-row md-interactive"
                style={{ justifyContent: 'space-between' }}
                onClick={onOpenSaveModal}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                  <SlidersHorizontal
                    size={18}
                    color="var(--accent-highlight)"
                    aria-hidden="true"
                  />
                  <div>
                    <div className="title-sm">Manage farm saves</div>
                    <div className="body-sm tabular-nums">
                      {save.farmName} ({save.farmerName}) · Year {save.year}
                    </div>
                  </div>
                </div>
                <span className="highlight-text label-md">Switch →</span>
              </button>
            </div>
          </section>

          {/* Appearance & Android Companion */}
          <section className="feed-section">
            <h2 className="section-heading">Preferences</h2>
            <div className="feed-card">
              <div
                className="feed-row"
                style={{ justifyContent: 'space-between', flexWrap: 'wrap' }}
              >
                <div>
                  <div className="title-sm">Appearance</div>
                  <div className="body-sm">
                    Caldarus Grove dark mode or Mistria Meadow light mode
                  </div>
                </div>

                <div className="m3-segmented" role="group" aria-label="Color theme">
                  <button
                    type="button"
                    id="theme-system-btn"
                    className={`m3-seg-btn md-interactive ${
                      themePref === 'system' ? 'active' : ''
                    }`}
                    aria-pressed={themePref === 'system'}
                    onClick={() => onChangeTheme('system')}
                  >
                    <Monitor size={14} aria-hidden="true" /> Auto
                  </button>
                  <button
                    type="button"
                    id="theme-light-btn"
                    className={`m3-seg-btn md-interactive ${
                      themePref === 'light' ? 'active' : ''
                    }`}
                    aria-pressed={themePref === 'light'}
                    aria-label="Light mode"
                    onClick={() => onChangeTheme('light')}
                  >
                    <Sun size={14} aria-hidden="true" />
                  </button>
                  <button
                    type="button"
                    id="theme-dark-btn"
                    className={`m3-seg-btn md-interactive ${
                      themePref === 'dark' ? 'active' : ''
                    }`}
                    aria-pressed={themePref === 'dark'}
                    aria-label="Dark mode"
                    onClick={() => onChangeTheme('dark')}
                  >
                    <Moon size={14} aria-hidden="true" />
                  </button>
                </div>
              </div>
              {!isStandalone && (
                <a
                  id="download-apk-link"
                  href="/downloads/mistria-log.apk"
                  download="mistria-log.apk"
                  className="feed-row md-interactive"
                  style={{
                    justifyContent: 'space-between',
                    textDecoration: 'none',
                  }}
                >
                  <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                    <Smartphone
                      size={18}
                      color="var(--accent-highlight)"
                      aria-hidden="true"
                    />
                    <div>
                      <div className="title-sm">
                        Download Native Android APK (v2.4.0)
                      </div>
                      <div className="body-sm">
                        Native Kotlin &amp; Compose · Polished UI, Voice Gemini &amp; Portraits
                      </div>
                    </div>
                  </div>
                  <span className="highlight-text label-md">Download</span>
                </a>
              )}
            </div>
          </section>
        </div>
      </div>
    </div>
  );
}
