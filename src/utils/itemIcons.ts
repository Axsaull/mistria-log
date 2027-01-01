import type { MuseumCategory } from '../types';

const WEEKDAYS = [
  'Monday',
  'Tuesday',
  'Wednesday',
  'Thursday',
  'Friday',
  'Saturday',
  'Sunday',
] as const;

export function getDayOfWeek(day: number): string {
  return WEEKDAYS[(Math.max(1, day) - 1) % 7];
}

export interface SealVisual {
  emoji: string;
  qty?: number;
}

const SEAL_VISUALS: Record<string, SealVisual> = {
  'water-stone-loach': { emoji: '🐟' },
  'water-upper-mushroom': { emoji: '🍄' },
  'water-ruby': { emoji: '♦️' },
  'water-lantern-moth': { emoji: '🦋' },
  'earth-coral-mantis': { emoji: '🦗' },
  'earth-sapphire': { emoji: '🔷' },
  'earth-archerfish': { emoji: '🐠' },
  'earth-jade-dulse': { emoji: '🌿' },
  'scroll-ruby': { emoji: '♦️', qty: 10 },
  'scroll-sapphire': { emoji: '🔷', qty: 10 },
  'scroll-emerald': { emoji: '💚', qty: 10 },
  'scroll-silver': { emoji: '🪙', qty: 10 },
  'fire-rock-gem': { emoji: '🪨' },
  'fire-rockroot': { emoji: '🥕' },
  'fire-emerald': { emoji: '💚' },
  'fire-scroll': { emoji: '📜' },
  'void-stone': { emoji: '🌑', qty: 5 },
  'void-powder': { emoji: '✨', qty: 5 },
  'void-herb': { emoji: '🌿', qty: 5 },
  'void-pearl': { emoji: '🔮', qty: 5 },
  'ruins-breath-flame': { emoji: '🔥' },
  'ruins-smoke-moth': { emoji: '🦋' },
  'ruins-firesail-fish': { emoji: '🐠' },
  'ruins-obsidian': { emoji: '🖤' },
  'key-temple-flower': { emoji: '🌸' },
  'key-marigold': { emoji: '🌼' },
  'key-seed-balance': { emoji: '🌱' },
  'final-fang': { emoji: '🦷' },
  'final-horn': { emoji: '🐉' },
  'final-core': { emoji: '💎' },
  'final-powder': { emoji: '✨' },
  'leg-fish-cherry': { emoji: '🌸' },
  'leg-fish-leaf': { emoji: '🍃' },
  'leg-fish-lightning': { emoji: '⚡' },
  'leg-fish-snow': { emoji: '❄️' },
  'leg-bug-fairy': { emoji: '🐝' },
  'leg-bug-crown': { emoji: '🪲' },
  'leg-bug-snowball': { emoji: '❄️' },
  'leg-bug-snail': { emoji: '🐌' },
  'leg-bug-firefly': { emoji: '✨' },
  'crop-spring-strawberry': { emoji: '🍓' },
  'crop-spring-peas': { emoji: '🫛' },
  'crop-spring-tulip': { emoji: '🌷' },
  'crop-summer-watermelon': { emoji: '🍉' },
  'crop-summer-sunflower': { emoji: '🌻' },
  'crop-summer-sugar': { emoji: '🎋' },
  'crop-fall-pumpkin': { emoji: '🎃' },
  'crop-fall-cranberry': { emoji: '🫐' },
  'crop-fall-moonfruit': { emoji: '🌙' },
  'crop-winter-snowpeas': { emoji: '🫛' },
  'crop-winter-frostlily': { emoji: '🪷' },
  'crop-winter-daikon': { emoji: '🥬' },
};

export function getSealVisual(itemId: string): SealVisual {
  return SEAL_VISUALS[itemId] ?? { emoji: '✨' };
}

export function getMuseumVisual(category: MuseumCategory, name: string): string {
  const lower = name.toLowerCase();
  if (category === 'Fish') {
    if (lower.includes('shark') || lower.includes('barracuda') || lower.includes('tuna')) return '🦈';
    if (lower.includes('eel') || lower.includes('loach') || lower.includes('catfish')) return '🐡';
    if (lower.includes('crab') || lower.includes('lobster') || lower.includes('shrimp')) return '🦞';
    if (lower.includes('squid') || lower.includes('octopus')) return '🦑';
    if (lower.includes('cherry') || lower.includes('leaf') || lower.includes('lightning') || lower.includes('snow')) return '🎏';
    return '🐟';
  }
  if (category === 'Insects') {
    if (lower.includes('bee')) return '🐝';
    if (lower.includes('butterfly') || lower.includes('moth')) return '🦋';
    if (lower.includes('snail')) return '🐌';
    if (lower.includes('firefly') || lower.includes('lightning')) return '✨';
    if (lower.includes('spider')) return '🕷️';
    return '🪲';
  }
  if (category === 'Flora') {
    if (lower.includes('mushroom') || lower.includes('toadstool')) return '🍄';
    if (lower.includes('flower') || lower.includes('rose') || lower.includes('lily') || lower.includes('blossom') || lower.includes('orchid') || lower.includes('hydrangea') || lower.includes('marigold') || lower.includes('daffodil') || lower.includes('middlemist')) return '🌸';
    if (lower.includes('strawberry') || lower.includes('berry') || lower.includes('watermelon') || lower.includes('peach')) return '🍓';
    if (lower.includes('pumpkin')) return '🎃';
    return '🌿';
  }
  if (lower.includes('diamond') || lower.includes('ruby') || lower.includes('sapphire') || lower.includes('emerald') || lower.includes('crystal')) return '💎';
  if (lower.includes('crown') || lower.includes('scepter') || lower.includes('goblet') || lower.includes('coin')) return '👑';
  if (lower.includes('dragon') || lower.includes('caldarus') || lower.includes('tablet')) return '🐉';
  if (lower.includes('sword') || lower.includes('helmet') || lower.includes('ore') || lower.includes('mistril')) return '⚔️';
  return '🏺';
}
