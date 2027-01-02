import {
  lazy,
  startTransition,
  Suspense,
  useCallback,
  useEffect,
  useMemo,
  useRef,
  useState,
} from 'react';
import { onAuthStateChanged, type User } from 'firebase/auth';
import {
  addDoc,
  collection,
  deleteDoc,
  doc,
  onSnapshot,
  query,
  serverTimestamp,
  updateDoc,
  where,
  type Unsubscribe,
} from 'firebase/firestore';
import {
  ChevronsUpDown,
  ExternalLink,
  Home,
  ListChecks,
  Search,
  Settings,
  Shield,
} from 'lucide-react';
import { SEASONS } from './data/mistriaData';
import {
  auth,
  db,
  getStandaloneBrowserUrl,
  handleFirestoreError,
  isEmbeddedPreview,
  OperationType,
  signInWithGoogle,
  signOutUser,
} from './firebase';
import type { ThemePreference } from './components/AssistantView';
import { HomeView } from './components/HomeView';
import type {
  FarmSave,
  MineFloorsProgress,
  Season,
  SeasonalTask,
  TaskCategory,
  TaskSeason,
  ToolTier,
  ToolTiersProgress,
} from './types';
import { calculateTownRank, createDefaultPreviewSave } from './utils/progress';
import { initMaterialRipple } from './utils/ripple';

const loadSearchView = () =>
  import('./components/SearchView').then((m) => ({ default: m.SearchView }));
const loadSealsView = () =>
  import('./components/SealsView').then((m) => ({ default: m.SealsView }));
const loadChecklistsView = () =>
  import('./components/ChecklistsView').then((m) => ({
    default: m.ChecklistsView,
  }));
const loadAssistantView = () =>
  import('./components/AssistantView').then((m) => ({
    default: m.AssistantView,
  }));
const loadQuickGoalDialog = () =>
  import('./components/QuickGoalDialog').then((m) => ({
    default: m.QuickGoalDialog,
  }));
const loadSaveManagerModal = () =>
  import('./components/SaveManagerModal').then((m) => ({
    default: m.SaveManagerModal,
  }));

const SearchView = lazy(loadSearchView);
const SealsView = lazy(loadSealsView);
const ChecklistsView = lazy(loadChecklistsView);
const AssistantView = lazy(loadAssistantView);
const QuickGoalDialog = lazy(loadQuickGoalDialog);
const SaveManagerModal = lazy(loadSaveManagerModal);

type TabKey = 'home' | 'search' | 'seals' | 'checklists' | 'assistant';

const TAB_PREFETCHERS: Partial<Record<TabKey, () => Promise<unknown>>> = {
  search: loadSearchView,
  seals: loadSealsView,
  checklists: loadChecklistsView,
  assistant: loadAssistantView,
};

function readInitialTheme(): ThemePreference {
  try {
    const saved = window.localStorage.getItem('mistria-theme');
    if (saved === 'light' || saved === 'dark' || saved === 'system') {
      return saved;
    }
  } catch {
    // Ignore storage access errors
  }
  return 'system';
}

type SavePatch = Partial<
  Omit<FarmSave, 'id' | 'ownerId' | 'createdAt' | 'updatedAt'>
>;

export default function App() {
  const [user, setUser] = useState<User | null>(null);
  const [authReady, setAuthReady] = useState(false);
  const [saves, setSaves] = useState<FarmSave[]>([]);
  const [activeSaveId, setActiveSaveId] = useState<string | null>(null);
  const [tasks, setTasks] = useState<SeasonalTask[]>([]);
  const [activeTab, setActiveTab] = useState<TabKey>('home');
  const [dayDirection, setDayDirection] = useState<'none' | 'next' | 'prev'>(
    'none'
  );
  const [themePref, setThemePref] = useState<ThemePreference>(readInitialTheme);
  const [showSaveModal, setShowSaveModal] = useState(false);
  const [saveModalLoaded, setSaveModalLoaded] = useState(false);
  const [showGoalDialog, setShowGoalDialog] = useState(false);
  const [goalDialogLoaded, setGoalDialogLoaded] = useState(false);
  const [syncing, setSyncing] = useState(false);
  const [errorBanner, setErrorBanner] = useState<string | null>(null);
  const [showBrowserFallback, setShowBrowserFallback] = useState(false);
  const [snackbar, setSnackbar] = useState<string | null>(null);
  const [snackbarSeq, setSnackbarSeq] = useState(0);
  const lastSnackbarRef = useRef<string>('');
  const snackbarTimerRef = useRef<number | null>(null);
  const creatingInitialSaveRef = useRef(false);

  const savesRef = useRef<FarmSave[]>(saves);
  savesRef.current = saves;
  const activeSaveIdRef = useRef<string | null>(activeSaveId);
  activeSaveIdRef.current = activeSaveId;
  const tasksRef = useRef<SeasonalTask[]>(tasks);
  tasksRef.current = tasks;

  const pendingDebouncedRef = useRef<{
    saveId: string;
    patch: SavePatch;
    baseline: FarmSave;
    timerId: number | null;
  } | null>(null);

  const cancelPendingDebouncedSave = useCallback((targetSaveId?: string) => {
    const pending = pendingDebouncedRef.current;
    if (!pending) return;
    if (targetSaveId && pending.saveId !== targetSaveId) return;
    if (pending.timerId !== null) {
      window.clearTimeout(pending.timerId);
    }
    pendingDebouncedRef.current = null;
  }, []);

  if (snackbar) {
    lastSnackbarRef.current = snackbar;
  }

  const showToast = useCallback((message: string) => {
    setSnackbar(message);
    setSnackbarSeq((n) => n + 1);
    if (snackbarTimerRef.current) {
      window.clearTimeout(snackbarTimerRef.current);
    }
    snackbarTimerRef.current = window.setTimeout(() => {
      setSnackbar(null);
      snackbarTimerRef.current = null;
    }, 2800);
  }, []);

  useEffect(() => {
    return () => {
      if (snackbarTimerRef.current) {
        window.clearTimeout(snackbarTimerRef.current);
      }
    };
  }, []);

  useEffect(() => {
    const media = window.matchMedia('(prefers-color-scheme: dark)');

    const applyTheme = () => {
      const resolved =
        themePref === 'system' ? (media.matches ? 'dark' : 'light') : themePref;
      const metaSchemeValue = themePref === 'system' ? 'light dark' : themePref;
      const schemeMeta = document.querySelector('meta[name="color-scheme"]');
      if (schemeMeta) {
        schemeMeta.setAttribute('content', metaSchemeValue);
      }
      document.documentElement.dataset.theme = resolved;
      document.documentElement.style.colorScheme = resolved;
      const meta = document.querySelector('meta[name="theme-color"]');
      if (meta) {
        meta.setAttribute('content', resolved === 'dark' ? '#0c1512' : '#f3f7f5');
      }
    };

    try {
      if (themePref === 'system') {
        window.localStorage.removeItem('mistria-theme');
      } else {
        window.localStorage.setItem('mistria-theme', themePref);
      }
    } catch {
      // Ignore storage access errors
    }

    applyTheme();

    const handleStorage = (e: StorageEvent) => {
      if (e.key !== 'mistria-theme') return;
      const next = e.newValue;
      if (next === 'light' || next === 'dark') {
        setThemePref(next);
      } else if (next === null || next === 'system') {
        setThemePref('system');
      }
    };

    window.addEventListener('storage', handleStorage);
    if (themePref === 'system') {
      media.addEventListener('change', applyTheme);
    }
    return () => {
      window.removeEventListener('storage', handleStorage);
      if (themePref === 'system') {
        media.removeEventListener('change', applyTheme);
      }
    };
  }, [themePref]);

  useEffect(() => initMaterialRipple(), []);

  useEffect(() => {
    if (window.location.hostname === '127.0.0.1') {
      const next = new URL(window.location.href);
      next.hostname = 'localhost';
      window.location.replace(next.toString());
    }
    if (isEmbeddedPreview()) {
      setShowBrowserFallback(true);
    }
  }, []);

  useEffect(() => {
    let unsubSaves: Unsubscribe | null = null;
    let unsubTasks: Unsubscribe | null = null;

    const unsubAuth = onAuthStateChanged(auth, (nextUser) => {
      unsubSaves?.();
      unsubTasks?.();
      unsubSaves = null;
      unsubTasks = null;

      setUser(nextUser);
      setAuthReady(true);

      if (!nextUser) {
        cancelPendingDebouncedSave();
        setSaves([]);
        setActiveSaveId(null);
        setTasks([]);
        return;
      }

      setShowBrowserFallback(false);
      setErrorBanner(null);

      const savesQuery = query(
        collection(db, 'farmSaves'),
        where('ownerId', '==', nextUser.uid)
      );
      unsubSaves = onSnapshot(
        savesQuery,
        (snapshot) => {
          const loaded: FarmSave[] = snapshot.docs.map((d) => {
            const data = d.data() as Omit<FarmSave, 'id'>;
            return { id: d.id, ...data };
          });
          setSaves(loaded);
          if (loaded.length > 0) {
            setActiveSaveId((prev) =>
              prev && loaded.some((s) => s.id === prev) ? prev : loaded[0].id
            );
          } else {
            setActiveSaveId(null);
          }
        },
        (err) => {
          try {
            handleFirestoreError(err, OperationType.LIST, 'farmSaves');
          } catch {
            setErrorBanner(
              'Unable to load your synced farm saves. Please verify you are signed in and reload.'
            );
          }
        }
      );

      const tasksQuery = query(
        collection(db, 'seasonalTasks'),
        where('ownerId', '==', nextUser.uid)
      );
      unsubTasks = onSnapshot(
        tasksQuery,
        (snapshot) => {
          const loaded: SeasonalTask[] = snapshot.docs.map((d) => {
            const data = d.data() as Omit<SeasonalTask, 'id'>;
            return { id: d.id, ...data };
          });
          setTasks(loaded);
        },
        (err) => {
          try {
            handleFirestoreError(err, OperationType.LIST, 'seasonalTasks');
          } catch {
            setErrorBanner(
              'Unable to load your seasonal goals. Please reload or sign in again.'
            );
          }
        }
      );
    });

    return () => {
      unsubSaves?.();
      unsubTasks?.();
      unsubAuth();
    };
  }, [cancelPendingDebouncedSave]);

  const previewSave = useMemo(() => createDefaultPreviewSave(), []);
  const activeSave = useMemo(() => {
    if (!user || saves.length === 0) return previewSave;
    return saves.find((s) => s.id === activeSaveId) ?? saves[0];
  }, [activeSaveId, previewSave, saves, user]);

  useEffect(() => {
    document.documentElement.dataset.season = activeSave.season.toLowerCase();
  }, [activeSave.season]);

  useEffect(() => {
    window.scrollTo({ top: 0, behavior: 'instant' as ScrollBehavior });
  }, [activeTab]);

  const activeTasks = useMemo(() => {
    if (!user || !activeSave || activeSave.id === 'preview') return [];
    return tasks.filter((t) => t.saveId === activeSave.id);
  }, [activeSave, tasks, user]);

  async function ensureAuthenticatedUser(): Promise<User | null> {
    if (auth.currentUser) return auth.currentUser;
    const outcome = await signInWithGoogle();
    if (outcome.errorMessage) {
      setErrorBanner(outcome.errorMessage);
    }
    if (outcome.needsExternalBrowser) {
      setShowBrowserFallback(true);
    }
    return outcome.user;
  }

  async function createFarmSaveDoc(
    uid: string,
    overrides: SavePatch = {}
  ): Promise<string> {
    const base = createDefaultPreviewSave();
    const payload = {
      ownerId: uid,
      farmName: (overrides.farmName ?? base.farmName).slice(0, 60),
      farmerName: (overrides.farmerName ?? base.farmerName).slice(0, 40),
      year: overrides.year ?? base.year,
      season: overrides.season ?? base.season,
      day: overrides.day ?? base.day,
      completedSeals: overrides.completedSeals ?? base.completedSeals,
      completedQuests: overrides.completedQuests ?? base.completedQuests,
      donatedMuseum: overrides.donatedMuseum ?? base.donatedMuseum,
      unlockedSpells: overrides.unlockedSpells ?? base.unlockedSpells,
      mineFloors: overrides.mineFloors ?? base.mineFloors,
      toolTiers: overrides.toolTiers ?? base.toolTiers,
      villagerHearts: overrides.villagerHearts ?? base.villagerHearts,
      villagerGiftedToday:
        overrides.villagerGiftedToday ?? base.villagerGiftedToday,
      marriedTo: (overrides.marriedTo ?? base.marriedTo).slice(0, 40),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    try {
      const ref = await addDoc(collection(db, 'farmSaves'), payload);
      setActiveSaveId(ref.id);
      return ref.id;
    } catch (err) {
      handleFirestoreError(err, OperationType.CREATE, 'farmSaves');
    }
  }

  const rollbackSaveFields = useCallback(
    (saveId: string, failedPatch: SavePatch, baseline: FarmSave) => {
      const patchKeys = Object.keys(failedPatch) as Array<keyof SavePatch>;
      const revertFragment: SavePatch = {};
      for (const key of patchKeys) {
        (revertFragment as Record<string, unknown>)[key] = baseline[key];
      }
      setSaves((prev) => {
        const next = prev.map((s) =>
          s.id === saveId ? { ...s, ...revertFragment } : s
        );
        savesRef.current = next;
        return next;
      });
    },
    []
  );

  const flushDebouncedSave = useCallback(async () => {
    const pending = pendingDebouncedRef.current;
    if (!pending) return;
    if (pending.timerId !== null) {
      window.clearTimeout(pending.timerId);
    }
    pendingDebouncedRef.current = null;

    setSyncing(true);
    try {
      await updateDoc(doc(db, 'farmSaves', pending.saveId), {
        ...pending.patch,
        updatedAt: serverTimestamp(),
      });
    } catch (err) {
      rollbackSaveFields(pending.saveId, pending.patch, pending.baseline);
      try {
        handleFirestoreError(
          err,
          OperationType.UPDATE,
          `farmSaves/${pending.saveId}`
        );
      } catch {
        setErrorBanner(
          'Could not save that update to your cloud profile. Please try again.'
        );
      }
    } finally {
      setSyncing(false);
    }
  }, [rollbackSaveFields]);

  useEffect(() => {
    const onVisibilityChange = () => {
      if (document.visibilityState === 'hidden') {
        void flushDebouncedSave();
      }
    };
    const onPageHide = () => {
      void flushDebouncedSave();
    };
    document.addEventListener('visibilitychange', onVisibilityChange);
    window.addEventListener('pagehide', onPageHide);
    return () => {
      document.removeEventListener('visibilitychange', onVisibilityChange);
      window.removeEventListener('pagehide', onPageHide);
      void flushDebouncedSave();
    };
  }, [flushDebouncedSave]);

  async function mutateActiveSave(
    buildPatch: (current: FarmSave) => SavePatch,
    toastMessage?: string,
    options?: { debounceMs?: number }
  ) {
    setErrorBanner(null);
    const authedUser = await ensureAuthenticatedUser();
    if (!authedUser) return;

    const currentSaves = savesRef.current;
    const currentActiveId = activeSaveIdRef.current;
    const existing =
      currentSaves.find((s) => s.id === currentActiveId) ?? currentSaves[0];

    if (!existing) {
      if (creatingInitialSaveRef.current) return;
      creatingInitialSaveRef.current = true;
      setSyncing(true);
      try {
        const patch = buildPatch(previewSave);
        await createFarmSaveDoc(authedUser.uid, patch);
        if (toastMessage) showToast(toastMessage);
      } catch {
        setErrorBanner(
          'Could not save that update to your cloud profile. Please try again.'
        );
      } finally {
        creatingInitialSaveRef.current = false;
        setSyncing(false);
      }
      return;
    }

    const patch = buildPatch(existing);
    const optimisticNext: FarmSave = { ...existing, ...patch };
    const nextSaves = currentSaves.map((s) =>
      s.id === existing.id ? optimisticNext : s
    );
    savesRef.current = nextSaves;
    setSaves(nextSaves);

    const debounceMs = options?.debounceMs ?? 0;
    if (debounceMs > 0) {
      const prevPending = pendingDebouncedRef.current;
      if (prevPending && prevPending.saveId !== existing.id) {
        void flushDebouncedSave();
      }
      const activePending = pendingDebouncedRef.current;
      if (activePending && activePending.timerId !== null) {
        window.clearTimeout(activePending.timerId);
      }
      const mergedPatch: SavePatch = activePending
        ? { ...activePending.patch, ...patch }
        : patch;
      const baseline = activePending ? activePending.baseline : existing;
      const timerId = window.setTimeout(() => {
        void flushDebouncedSave();
      }, debounceMs);
      pendingDebouncedRef.current = {
        saveId: existing.id,
        patch: mergedPatch,
        baseline,
        timerId,
      };
      return;
    }

    let writePatch: SavePatch = patch;
    let rollbackTarget = existing;
    const pending = pendingDebouncedRef.current;
    if (pending && pending.saveId === existing.id) {
      if (pending.timerId !== null) {
        window.clearTimeout(pending.timerId);
      }
      writePatch = { ...pending.patch, ...patch };
      rollbackTarget = pending.baseline;
      pendingDebouncedRef.current = null;
    }

    const path = `farmSaves/${existing.id}`;
    setSyncing(true);
    try {
      await updateDoc(doc(db, 'farmSaves', existing.id), {
        ...writePatch,
        updatedAt: serverTimestamp(),
      });
      if (toastMessage) showToast(toastMessage);
    } catch (err) {
      rollbackSaveFields(existing.id, writePatch, rollbackTarget);
      try {
        handleFirestoreError(err, OperationType.UPDATE, path);
      } catch {
        setErrorBanner(
          'Could not save that update to your cloud profile. Please try again.'
        );
      }
    } finally {
      setSyncing(false);
    }
  }

  function toggleStringInList(
    list: string[],
    id: string,
    maxLen: number
  ): string[] {
    if (list.includes(id)) {
      return list.filter((item) => item !== id);
    }
    if (list.length >= maxLen) return list;
    return [...list, id];
  }

  const handleStepDay = (delta: -1 | 1) => {
    setDayDirection(delta > 0 ? 'next' : 'prev');
    void mutateActiveSave((cur) => {
      let nextDay = cur.day + delta;
      let seasonIdx = SEASONS.indexOf(cur.season);
      let nextYear = cur.year;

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
            seasonIdx = 0;
            nextDay = 1;
          }
        }
      }

      return {
        year: nextYear,
        season: SEASONS[seasonIdx],
        day: nextDay,
        villagerGiftedToday: [],
      };
    });
  };

  const handleUpdateDate = (patch: {
    year?: number;
    season?: Season;
    day?: number;
  }) => {
    setDayDirection('none');
    void mutateActiveSave((cur) => ({
      year: Math.max(1, Math.min(99, Math.round(patch.year ?? cur.year))),
      season: patch.season ?? cur.season,
      day: Math.max(1, Math.min(28, Math.round(patch.day ?? cur.day))),
      villagerGiftedToday: [],
    }));
  };

  const handleToggleSealItem = (itemId: string) =>
    void mutateActiveSave(
      (cur) => ({
        completedSeals: toggleStringInList(cur.completedSeals, itemId, 200),
      }),
      'Seal progress updated'
    );

  const handleToggleQuest = (questId: string) =>
    void mutateActiveSave(
      (cur) => ({
        completedQuests: toggleStringInList(cur.completedQuests, questId, 100),
      }),
      'Town repair saved'
    );

  const handleToggleMuseum = (itemId: string) =>
    void mutateActiveSave(
      (cur) => ({
        donatedMuseum: toggleStringInList(cur.donatedMuseum, itemId, 450),
      }),
      'Museum updated'
    );

  const handleToggleSpell = (spellId: string) =>
    void mutateActiveSave(
      (cur) => ({
        unlockedSpells: toggleStringInList(cur.unlockedSpells, spellId, 40),
      }),
      'Dragon magic updated'
    );

  const handleUpdateMineFloor = (
    biome: keyof MineFloorsProgress,
    value: number
  ) =>
    void mutateActiveSave(
      (cur) => ({
        mineFloors: {
          ...cur.mineFloors,
          [biome]: Math.max(0, Math.min(100, Math.round(value))),
        },
      }),
      undefined,
      { debounceMs: 220 }
    );

  const handleUpdateToolTier = (
    tool: keyof ToolTiersProgress,
    tier: ToolTier
  ) =>
    void mutateActiveSave(
      (cur) => ({
        toolTiers: {
          ...cur.toolTiers,
          [tool]: tier,
        },
      }),
      `Tool upgraded to ${tier}`
    );

  const handleSetHearts = (villagerId: string, hearts: number) =>
    void mutateActiveSave((cur) => ({
      villagerHearts: {
        ...cur.villagerHearts,
        [villagerId]: Math.max(0, Math.min(10, Math.round(hearts))),
      },
    }));

  const handleToggleDailyGift = (villagerId: string) =>
    void mutateActiveSave((cur) => ({
      villagerGiftedToday: toggleStringInList(
        cur.villagerGiftedToday,
        villagerId,
        50
      ),
    }));

  const handleResetDailyGifts = () =>
    void mutateActiveSave(
      () => ({ villagerGiftedToday: [] }),
      'Daily gifts reset'
    );

  const handleSetSpouse = (villagerId: string) =>
    void mutateActiveSave(
      () => ({ marriedTo: villagerId.slice(0, 40) }),
      villagerId ? 'Spouse updated ♥' : 'Spouse cleared'
    );

  async function handleCreateTask(input: {
    title: string;
    season: TaskSeason;
    category: TaskCategory;
    notes: string;
  }) {
    setErrorBanner(null);
    const authedUser = await ensureAuthenticatedUser();
    if (!authedUser) return;

    setSyncing(true);
    try {
      let targetSaveId = (saves.find((s) => s.id === activeSaveId) ?? saves[0])
        ?.id;
      if (!targetSaveId) {
        targetSaveId = await createFarmSaveDoc(authedUser.uid);
      }
      try {
        await addDoc(collection(db, 'seasonalTasks'), {
          ownerId: authedUser.uid,
          saveId: targetSaveId,
          title: input.title.slice(0, 120),
          season: input.season,
          category: input.category,
          done: false,
          notes: input.notes.slice(0, 300),
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
        showToast(`Added: ${input.title}`);
      } catch (err) {
        handleFirestoreError(err, OperationType.CREATE, 'seasonalTasks');
      }
    } catch {
      setErrorBanner('Could not add that goal. Please try again.');
    } finally {
      setSyncing(false);
    }
  }

  async function handleToggleTask(task: SeasonalTask) {
    setErrorBanner(null);
    const authedUser = await ensureAuthenticatedUser();
    if (!authedUser) return;
    const prevTasks = tasksRef.current;
    const nextDone = !task.done;
    const nextTasks = prevTasks.map((t) =>
      t.id === task.id ? { ...t, done: nextDone } : t
    );
    tasksRef.current = nextTasks;
    setTasks(nextTasks);

    setSyncing(true);
    try {
      try {
        await updateDoc(doc(db, 'seasonalTasks', task.id), {
          done: nextDone,
          updatedAt: serverTimestamp(),
        });
        showToast(nextDone ? 'Goal completed!' : 'Goal reopened');
      } catch (err) {
        tasksRef.current = prevTasks;
        setTasks(prevTasks);
        handleFirestoreError(
          err,
          OperationType.UPDATE,
          `seasonalTasks/${task.id}`
        );
      }
    } catch {
      setErrorBanner('Could not update goal status.');
    } finally {
      setSyncing(false);
    }
  }

  async function handleDeleteTask(taskId: string) {
    setErrorBanner(null);
    const authedUser = await ensureAuthenticatedUser();
    if (!authedUser) return;
    const prevTasks = tasksRef.current;
    const nextTasks = prevTasks.filter((t) => t.id !== taskId);
    tasksRef.current = nextTasks;
    setTasks(nextTasks);

    setSyncing(true);
    try {
      try {
        await deleteDoc(doc(db, 'seasonalTasks', taskId));
        showToast('Goal deleted');
      } catch (err) {
        tasksRef.current = prevTasks;
        setTasks(prevTasks);
        handleFirestoreError(
          err,
          OperationType.DELETE,
          `seasonalTasks/${taskId}`
        );
      }
    } catch {
      setErrorBanner('Could not delete that goal.');
    } finally {
      setSyncing(false);
    }
  }

  async function handleCreateNewSave(farmName: string, farmerName: string) {
    const authedUser = await ensureAuthenticatedUser();
    if (!authedUser) return;
    setSyncing(true);
    try {
      await createFarmSaveDoc(authedUser.uid, { farmName, farmerName });
      showToast(`Created ${farmName}`);
    } catch {
      setErrorBanner('Could not create a new farm save.');
    } finally {
      setSyncing(false);
    }
  }

  async function handleRenameSave(farmName: string, farmerName: string) {
    await mutateActiveSave(
      () => ({ farmName, farmerName }),
      `Saved ${farmName}`
    );
  }

  async function handleDeleteSave(saveId: string) {
    const authedUser = await ensureAuthenticatedUser();
    if (!authedUser) return;
    cancelPendingDebouncedSave(saveId);
    setSyncing(true);
    try {
      try {
        await deleteDoc(doc(db, 'farmSaves', saveId));
        showToast('Farm save deleted');
      } catch (err) {
        handleFirestoreError(err, OperationType.DELETE, `farmSaves/${saveId}`);
      }
    } catch {
      setErrorBanner('Could not delete that farm save.');
    } finally {
      setSyncing(false);
    }
  }

  async function handleSignInClick() {
    setErrorBanner(null);
    const outcome = await signInWithGoogle();
    if (outcome.user) {
      showToast(`Signed in as ${outcome.user.displayName || outcome.user.email}`);
    }
    if (outcome.errorMessage) setErrorBanner(outcome.errorMessage);
    if (outcome.needsExternalBrowser) setShowBrowserFallback(true);
  }

  const navGroups: Array<{
    label: string;
    items: Array<{ key: TabKey; label: string; icon: typeof Home }>;
  }> = [
    {
      label: 'Daily',
      items: [
        { key: 'home', label: 'Today', icon: Home },
        { key: 'search', label: 'Search', icon: Search },
      ],
    },
    {
      label: 'Progression',
      items: [
        { key: 'seals', label: 'Seals & Sets', icon: Shield },
        { key: 'checklists', label: 'Checklists', icon: ListChecks },
      ],
    },
    {
      label: 'Workspace',
      items: [{ key: 'assistant', label: 'Assistant', icon: Settings }],
    },
  ];

  const navItems: Array<{ key: TabKey; label: string; icon: typeof Home }> = [
    { key: 'home', label: 'Home', icon: Home },
    { key: 'search', label: 'Search', icon: Search },
    { key: 'seals', label: 'Seals', icon: Shield },
    { key: 'checklists', label: 'Checklists', icon: ListChecks },
    { key: 'assistant', label: 'Assistant', icon: Settings },
  ];

  const activeRank = useMemo(() => calculateTownRank(activeSave), [activeSave]);

  const prefetchTab = (tab: TabKey) => {
    const loader = TAB_PREFETCHERS[tab];
    if (loader) void loader();
  };

  const selectTab = (tab: TabKey) => {
    startTransition(() => {
      setActiveTab(tab);
    });
  };

  const openSaveModal = useCallback(() => {
    startTransition(() => {
      setSaveModalLoaded(true);
      setShowSaveModal(true);
    });
  }, []);

  const openGoalDialog = useCallback(() => {
    startTransition(() => {
      setGoalDialogLoaded(true);
      setShowGoalDialog(true);
    });
  }, []);

  const isStandalone =
    typeof window !== 'undefined' &&
    window.matchMedia('(display-mode: standalone)').matches;

  return (
    <div className="app-shell">
      {/* Subtle Restrained Atmosphere Canvas */}
      <div className="atmosphere-canvas" aria-hidden="true">
        <div className="atmosphere-backdrop" />
        <div className="atmosphere-veil" />
      </div>

      {/* Desktop & Tablet Structured Sidebar Navigation */}
      <aside className="nav-rail" aria-label="Primary navigation">
        <div className="sidebar-brand">
          <img
            src="/icons/icon-192.png"
            alt=""
            className="sidebar-brand-mark"
            width={34}
            height={34}
          />
          <div className="sidebar-brand-text">
            <span className="sidebar-brand-title">Mistria Log</span>
            <span className="sidebar-brand-sub">Fields of Mistria</span>
          </div>
        </div>

        <nav className="rail-destinations" aria-label="Main sections">
          {navGroups.map((group) => (
            <div key={group.label} className="sidebar-nav-group">
              <span className="sidebar-group-label">{group.label}</span>
              {group.items.map((item) => {
                const Icon = item.icon;
                const active = activeTab === item.key;
                return (
                  <button
                    key={item.key}
                    type="button"
                    id={`nav-${item.key}`}
                    className={`nav-btn md-interactive ${active ? 'active' : ''}`}
                    aria-current={active ? 'page' : undefined}
                    onPointerEnter={() => prefetchTab(item.key)}
                    onFocus={() => prefetchTab(item.key)}
                    onClick={() => selectTab(item.key)}
                  >
                    <span className="nav-pill">
                      <Icon size={18} strokeWidth={active ? 2.2 : 1.85} />
                    </span>
                    <span className="nav-label">{item.label}</span>
                  </button>
                );
              })}
            </div>
          ))}
        </nav>

        <div className="sidebar-footer">
          <button
            type="button"
            className="sidebar-farm-card md-interactive"
            title={`${activeSave.farmName} · Manage farm saves`}
            aria-label={`Manage farm save: ${activeSave.farmName}`}
            onPointerEnter={() => void loadSaveManagerModal()}
            onFocus={() => void loadSaveManagerModal()}
            onClick={openSaveModal}
          >
            <div className="sidebar-farm-avatar" aria-hidden="true">
              {activeRank.rankShort}
            </div>
            <div className="sidebar-farm-meta">
              <span className="sidebar-farm-name">{activeSave.farmName}</span>
              <span className="sidebar-farm-sub tabular-nums">
                {activeSave.season} {activeSave.day}, Y{activeSave.year} ·{' '}
                {activeRank.rankName}
              </span>
            </div>
            <ChevronsUpDown
              size={15}
              className="sidebar-farm-chevron"
              aria-hidden="true"
            />
          </button>
        </div>
      </aside>

      {/* Active Screen Stage */}
      <main className="main-stage">
        <div className="screen-container">
          {errorBanner && (
            <div className="notice-banner" role="alert">
              <span>{errorBanner}</span>
              <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                {showBrowserFallback && (
                  <a
                    href={getStandaloneBrowserUrl()}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="m3-btn m3-btn-filled m3-btn-sm md-interactive"
                  >
                    <ExternalLink size={14} /> Open in browser
                  </a>
                )}
                <button
                  type="button"
                  className="m3-btn m3-btn-text m3-btn-sm md-interactive"
                  onClick={() => setErrorBanner(null)}
                >
                  Dismiss
                </button>
              </div>
            </div>
          )}

          {!user && showBrowserFallback && !errorBanner && (
            <div className="notice-banner info">
              <span>
                Open in a full browser tab to sign in with Google and sync your
                Fields of Mistria progress.
              </span>
              <a
                href={getStandaloneBrowserUrl()}
                target="_blank"
                rel="noopener noreferrer"
                className="m3-btn m3-btn-filled m3-btn-sm md-interactive"
              >
                <ExternalLink size={14} /> Open in browser to sign in
              </a>
            </div>
          )}

          {activeTab === 'home' && (
            <HomeView
              save={activeSave}
              tasks={activeTasks}
              dayDirection={dayDirection}
              onStepDay={handleStepDay}
              onUpdateDate={handleUpdateDate}
              onOpenSaveModal={openSaveModal}
              onOpenNewGoal={openGoalDialog}
              onToggleSealItem={handleToggleSealItem}
              onToggleTask={handleToggleTask}
              onSetHearts={handleSetHearts}
              onToggleDailyGift={handleToggleDailyGift}
            />
          )}

          <Suspense fallback={null}>
            {activeTab === 'search' && (
              <SearchView
                save={activeSave}
                onToggleSealItem={handleToggleSealItem}
                onToggleMuseum={handleToggleMuseum}
                onToggleQuest={handleToggleQuest}
                onSetHearts={handleSetHearts}
              />
            )}

            {activeTab === 'seals' && (
              <SealsView
                save={activeSave}
                onToggleSealItem={handleToggleSealItem}
              />
            )}

            {activeTab === 'checklists' && (
              <ChecklistsView
                save={activeSave}
                tasks={activeTasks}
                onToggleMuseum={handleToggleMuseum}
                onToggleQuest={handleToggleQuest}
                onToggleSpell={handleToggleSpell}
                onUpdateMineFloor={handleUpdateMineFloor}
                onUpdateToolTier={handleUpdateToolTier}
                onSetHearts={handleSetHearts}
                onToggleDailyGift={handleToggleDailyGift}
                onResetDailyGifts={handleResetDailyGifts}
                onSetSpouse={handleSetSpouse}
                onToggleTask={handleToggleTask}
                onDeleteTask={handleDeleteTask}
                onOpenNewGoal={openGoalDialog}
              />
            )}

            {activeTab === 'assistant' && (
              <AssistantView
                save={activeSave}
                user={user}
                authReady={authReady}
                syncing={syncing}
                themePref={themePref}
                isStandalone={isStandalone}
                onChangeTheme={(pref) => {
                  setThemePref(pref);
                  showToast(
                    pref === 'system'
                      ? 'Following system theme'
                      : `${pref === 'dark' ? 'Dark' : 'Light'} mode enabled`
                  );
                }}
                onOpenSaveModal={openSaveModal}
                onSignIn={() => void handleSignInClick()}
                onSignOut={() => {
                  void flushDebouncedSave().finally(() => {
                    void signOutUser();
                    showToast('Signed out');
                  });
                }}
              />
            )}
          </Suspense>
        </div>
      </main>

      {/* Mobile Docked Navigation Bar (Solid Surface — Zero Scroll Bleed) */}
      <nav className="bottom-nav" aria-label="Bottom navigation">
        {navItems.map((item) => {
          const Icon = item.icon;
          const active = activeTab === item.key;
          return (
            <button
              key={item.key}
              type="button"
              className={`bottom-nav-btn md-interactive ${active ? 'active' : ''}`}
              aria-current={active ? 'page' : undefined}
              onPointerEnter={() => prefetchTab(item.key)}
              onFocus={() => prefetchTab(item.key)}
              onClick={() => selectTab(item.key)}
            >
              <span className="bottom-nav-icon">
                <Icon size={19} strokeWidth={active ? 2.25 : 1.85} />
              </span>
              <span className="bottom-nav-label">{item.label}</span>
            </button>
          );
        })}
      </nav>

      <Suspense fallback={null}>
        {goalDialogLoaded && (
          <QuickGoalDialog
            open={showGoalDialog}
            currentSeason={activeSave.season}
            isSignedIn={Boolean(user)}
            onClose={() => setShowGoalDialog(false)}
            onCreateTask={handleCreateTask}
          />
        )}

        {saveModalLoaded && (
          <SaveManagerModal
            open={showSaveModal}
            saves={saves}
            activeSave={activeSave}
            isSignedIn={Boolean(user)}
            onClose={() => setShowSaveModal(false)}
            onSelectSave={(id) => {
              setActiveSaveId(id);
              showToast('Switched farm save');
            }}
            onCreateSave={handleCreateNewSave}
            onRenameSave={handleRenameSave}
            onDeleteSave={handleDeleteSave}
          />
        )}
      </Suspense>

      <div
        className="sr-only"
        role="status"
        aria-live="polite"
        aria-atomic="true"
      >
        {snackbar ? <span key={snackbarSeq}>{snackbar}</span> : null}
      </div>

      <div className="m3-snackbar" hidden={!snackbar}>
        <span>{snackbar ?? lastSnackbarRef.current}</span>
        <button
          type="button"
          className="m3-snackbar-action md-interactive"
          onClick={() => setSnackbar(null)}
        >
          Dismiss
        </button>
      </div>
    </div>
  );
}
