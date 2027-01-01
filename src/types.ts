import type { Timestamp } from 'firebase/firestore';

export type Season = 'Spring' | 'Summer' | 'Fall' | 'Winter';
export type TaskSeason = 'All' | Season;
export type ToolTier = 'Worn' | 'Copper' | 'Iron' | 'Silver' | 'Gold' | 'Mistril';
export type TaskCategory =
  | 'Farming'
  | 'Mines & Seals'
  | 'Museum'
  | 'Town Repairs'
  | 'Villagers'
  | 'Ranching & Magic';

export interface MineFloorsProgress {
  upperMines: number;
  tideCaverns: number;
  deepEarth: number;
  lavaCaves: number;
  ancientRuins: number;
}

export interface ToolTiersProgress {
  sword: ToolTier;
  pickaxe: ToolTier;
  axe: ToolTier;
  wateringCan: ToolTier;
  shovel: ToolTier;
  hoe: ToolTier;
  fishingRod: ToolTier;
  bugNet: ToolTier;
}

export interface FarmSave {
  id: string;
  ownerId: string;
  farmName: string;
  farmerName: string;
  year: number;
  season: Season;
  day: number;
  completedSeals: string[];
  completedQuests: string[];
  donatedMuseum: string[];
  unlockedSpells: string[];
  mineFloors: MineFloorsProgress;
  toolTiers: ToolTiersProgress;
  villagerHearts: Record<string, number>;
  villagerGiftedToday: string[];
  marriedTo: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface SeasonalTask {
  id: string;
  ownerId: string;
  saveId: string;
  title: string;
  season: TaskSeason;
  category: TaskCategory;
  done: boolean;
  notes: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface SealItem {
  id: string;
  name: string;
  seasons: Season[] | ['Any'];
  source: string;
  qty?: number;
}

export interface SealBundle {
  id: string;
  name: string;
  reward: string;
  requiredCount: number;
  items: SealItem[];
}

export interface SealGroup {
  id: string;
  name: string;
  unlockReward: string;
  accent: string;
  bundles: SealBundle[];
}

export interface MistriaQuest {
  id: string;
  title: string;
  category: 'Town Repair' | 'Mines Story' | 'Intro & Market';
  gate: string;
  materials: string;
  unlocks: string;
}

export type MuseumCategory = 'Fish' | 'Insects' | 'Flora' | 'Archaeology';

export interface MuseumItem {
  id: string;
  name: string;
  category: MuseumCategory;
  setName: string;
  seasons: Season[] | ['Any'];
  weather: string;
  location: string;
  rarity: 'Common' | 'Uncommon' | 'Rare' | 'Legendary';
}

export interface MineBiomeInfo {
  key: keyof MineFloorsProgress;
  name: string;
  floorsLabel: string;
  minFloor: number;
  maxFloor: number;
  ore: string;
  gem: string;
  sealLabel: string;
  unlockNote: string;
}

export interface DragonSpellInfo {
  id: string;
  name: string;
  manaCost: string;
  source: string;
  effect: string;
}

export interface VillagerInfo {
  id: string;
  name: string;
  role: string;
  group: 'Mistria Town' | 'Saturday Market' | 'Dragons & Shrine';
  romanceable: boolean;
  birthdaySeason: Season;
  birthdayDay: number;
  easyGift: string;
  lovedGifts: string[];
  accentColor: string;
}

export interface FestivalInfo {
  id: string;
  name: string;
  season: Season;
  day: number;
  prepStartDay?: number;
  prepNote?: string;
  location: string;
  tip: string;
}
