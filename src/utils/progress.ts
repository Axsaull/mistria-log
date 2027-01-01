import {
  DRAGON_SPELLS,
  MINE_BIOMES,
  MISTRIA_QUESTS,
  MUSEUM_ITEMS,
  SEAL_GROUPS,
  TOOL_KEYS,
  TOOL_TIERS,
} from '../data/mistriaData';
import type { FarmSave, Season, SealItem } from '../types';

export interface TownRankBreakdown {
  rankName: string;
  rankShort: string;
  rankLevel: number;
  overallPercent: number;
  repairsPercent: number;
  museumPercent: number;
  minesPercent: number;
  masteryPercent: number;
  nextRankLabel: string;
}

const RANK_THRESHOLDS = [
  { min: 0, name: 'Wood', short: 'W' },
  { min: 10, name: 'Stone', short: 'St' },
  { min: 20, name: 'Copper', short: 'Cu' },
  { min: 30, name: 'Ruby', short: 'Ru' },
  { min: 40, name: 'Iron', short: 'Fe' },
  { min: 50, name: 'Sapphire', short: 'Sa' },
  { min: 60, name: 'Silver', short: 'Ag' },
  { min: 70, name: 'Emerald', short: 'Em' },
  { min: 80, name: 'Gold', short: 'Au' },
  { min: 90, name: 'Diamond', short: 'Di' },
  { min: 100, name: 'Mistril', short: 'Mi' },
] as const;

export function createDefaultPreviewSave(): FarmSave {
  return {
    id: 'preview',
    ownerId: '',
    farmName: 'Emerald Glade Farm',
    farmerName: 'Ari',
    year: 1,
    season: 'Spring',
    day: 1,
    completedSeals: [],
    completedQuests: [],
    donatedMuseum: [],
    unlockedSpells: ['spell-full-restore'],
    mineFloors: {
      upperMines: 0,
      tideCaverns: 0,
      deepEarth: 0,
      lavaCaves: 0,
      ancientRuins: 0,
    },
    toolTiers: {
      sword: 'Worn',
      pickaxe: 'Worn',
      axe: 'Worn',
      wateringCan: 'Worn',
      shovel: 'Worn',
      hoe: 'Worn',
      fishingRod: 'Worn',
      bugNet: 'Worn',
    },
    villagerHearts: {},
    villagerGiftedToday: [],
    marriedTo: '',
  };
}

export function calculateTownRank(save: FarmSave): TownRankBreakdown {
  const totalSealItems = SEAL_GROUPS.reduce(
    (sum, g) => sum + g.bundles.reduce((bSum, b) => bSum + b.items.length, 0),
    0
  );
  const sealDone = save.completedSeals.length;

  const repairsPct = Math.round(
    (save.completedQuests.length / Math.max(1, MISTRIA_QUESTS.length)) * 100
  );

  const museumPct = Math.round(
    (save.donatedMuseum.length / Math.max(1, MUSEUM_ITEMS.length)) * 100
  );

  const totalMineSpan = MINE_BIOMES.reduce(
    (sum, b) => sum + (b.maxFloor - b.minFloor + 1),
    0
  );
  const mineReached = MINE_BIOMES.reduce((sum, b) => {
    const val = save.mineFloors[b.key] ?? 0;
    const progressInBiome =
      val < b.minFloor
        ? 0
        : Math.min(b.maxFloor - b.minFloor + 1, val - b.minFloor + 1);
    return sum + progressInBiome;
  }, 0);
  const mineFloorPct = Math.round((mineReached / Math.max(1, totalMineSpan)) * 100);
  const sealPct = Math.round((sealDone / Math.max(1, totalSealItems)) * 100);
  const minesPct = Math.round(mineFloorPct * 0.55 + sealPct * 0.45);

  const maxToolPoints = TOOL_KEYS.length * (TOOL_TIERS.length - 1);
  const toolPoints = TOOL_KEYS.reduce(
    (sum, key) => sum + Math.max(0, TOOL_TIERS.indexOf(save.toolTiers[key])),
    0
  );
  const toolPct = Math.round((toolPoints / Math.max(1, maxToolPoints)) * 100);
  const spellPct = Math.round(
    (save.unlockedSpells.length / Math.max(1, DRAGON_SPELLS.length)) * 100
  );
  const masteryPct = Math.round(toolPct * 0.55 + spellPct * 0.45);

  const overallPercent = Math.min(
    100,
    Math.round(
      repairsPct * 0.3 +
        museumPct * 0.3 +
        minesPct * 0.25 +
        masteryPct * 0.15
    )
  );

  let current: (typeof RANK_THRESHOLDS)[number] = RANK_THRESHOLDS[0];
  let next: (typeof RANK_THRESHOLDS)[number] | null = RANK_THRESHOLDS[1];

  for (let i = 0; i < RANK_THRESHOLDS.length; i++) {
    if (overallPercent >= RANK_THRESHOLDS[i].min) {
      current = RANK_THRESHOLDS[i];
      next = RANK_THRESHOLDS[i + 1] ?? null;
    }
  }

  return {
    rankName: current.name,
    rankShort: current.short,
    rankLevel: overallPercent,
    overallPercent,
    repairsPercent: Math.min(100, repairsPct),
    museumPercent: Math.min(100, museumPct),
    minesPercent: Math.min(100, minesPct),
    masteryPercent: Math.min(100, masteryPct),
    nextRankLabel: next
      ? `Next: ${next.name} Star (${next.min})`
      : 'Mistril Star Rank Achieved!',
  };
}

export function getSeasonalHighlights(
  season: Season,
  save: FarmSave
): {
  seasonalSealItemsNeeded: Array<SealItem & { bundleName: string }>;
} {
  const doneSet = new Set(save.completedSeals);
  const needed: Array<SealItem & { bundleName: string }> = [];

  for (const group of SEAL_GROUPS) {
    for (const bundle of group.bundles) {
      for (const item of bundle.items) {
        if (doneSet.has(item.id)) continue;
        const seasons = item.seasons as string[];
        if (seasons.includes(season) || seasons.includes('Any')) {
          needed.push({ ...item, bundleName: bundle.name });
        }
      }
    }
  }

  // Prioritize season-specific items ahead of year-round items
  needed.sort((a, b) => {
    const aSpecific = (a.seasons as string[]).includes(season) ? 0 : 1;
    const bSpecific = (b.seasons as string[]).includes(season) ? 0 : 1;
    return aSpecific - bSpecific;
  });

  return { seasonalSealItemsNeeded: needed };
}
