import express from 'express';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { GoogleGenAI } from '@google/genai';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const CHAT_MODEL = 'gemini-helium';
const CHAT_MODELS = ['gemini-helium', 'gemini-3.5-flash-lite', 'gemini-4-hydrogen'];
const DATA_PATH = path.join(__dirname, 'server-data', 'mistria_data.json');

function isTransientOverloadError(err) {
  const text = String(err?.message || err || '').toLowerCase();
  const status = Number(err?.status || err?.statusCode || err?.httpMeta?.response?.status || 0);
  return (
    status === 503 ||
    status === 429 ||
    status === 500 ||
    status === 504 ||
    text.includes('503') ||
    text.includes('service_unavailable') ||
    text.includes('high demand') ||
    text.includes('overloaded') ||
    text.includes('temporarily unavailable') ||
    text.includes('timeout') ||
    text.includes('timed out') ||
    text.includes('aborted')
  );
}

let catalog = null;
let compactAlmanac = '';

function loadCatalog() {
  if (catalog) return catalog;
  try {
    const raw = fs.readFileSync(DATA_PATH, 'utf8');
    catalog = JSON.parse(raw);
    compactAlmanac = buildCompactAlmanac(catalog);
  } catch (err) {
    console.error('Failed to load server-data/mistria_data.json:', err);
    catalog = {
      villagers: [],
      festivals: [],
      mineBiomes: [],
      dragonSpells: [],
      sealGroups: [],
      quests: [],
      museumItems: [],
      crops: [],
    };
    compactAlmanac = '';
  }
  return catalog;
}

function buildCompactAlmanac(data) {
  const villagers = (data.villagers || [])
    .map(
      (v) =>
        `${v.name}(${v.id}${v.romanceable ? ',Rom' : ''},Bday:${v.birthdaySeason} ${v.birthdayDay},Easy:${v.easyGift},Loved:${(v.lovedGifts || []).slice(0, 4).join('/')},Loc:${v.schedule})`
    )
    .join('\n');

  const crops = (data.crops || [])
    .map(
      (c) =>
        `${c.name}(${c.season},Seed:${c.seedCost}t,Sell:${c.sellPrice}t,Grow:${c.growthDays}d${c.regrowDays ? `,Regrow:${c.regrowDays}d` : ''})`
    )
    .join('; ');

  const festivals = (data.festivals || [])
    .map(
      (f) =>
        `${f.name}(${f.season} ${f.day}${f.prepStartDay ? `,Prep:${f.prepStartDay}-${f.day - 1}` : ''},${f.location})`
    )
    .join('; ');

  const seals = (data.sealGroups || [])
    .flatMap((g) =>
      (g.bundles || []).map(
        (b) =>
          `${b.name}[${(b.items || []).map((i) => `${i.name}(${(i.seasons || []).join('/')})`).join(', ')}]`
      )
    )
    .join('\n');

  const museum = (data.museumItems || [])
    .map(
      (m) =>
        `${m.name}[${m.category},${(m.seasons || []).join('/')},${m.location},${m.weather}]`
    )
    .join('; ');

  const biomes = (data.mineBiomes || [])
    .map((b) => `${b.name}(${b.floorsLabel},Ore:${b.ore},Gem:${b.gem})`)
    .join('; ');

  const quests = (data.quests || [])
    .map((q) => `${q.title}(${q.materials} -> ${q.unlocks})`)
    .join('; ');

  return [
    '=== FIELDS OF MISTRIA 1.0 ALMANAC ===',
    `FESTIVALS: ${festivals}`,
    `MINE BIOMES: ${biomes}`,
    `CROPS: ${crops}`,
    `VILLAGERS (34):\n${villagers}`,
    `SEALS & KEY SETS:\n${seals}`,
    `MUSEUM SPECIMENS:\n${museum}`,
    `TOWN REPAIRS & QUESTS:\n${quests}`,
  ].join('\n\n');
}

function norm(s) {
  return String(s || '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, ' ')
    .trim();
}

function fuzzyFind(items, query, getText) {
  const q = norm(query);
  if (!q) return null;
  // 1. Exact normalized match
  for (const item of items) {
    if (norm(getText(item)) === q) return item;
  }
  // 2. Substring match (prefer shortest name)
  const subs = items.filter((item) => {
    const t = norm(getText(item));
    return t.includes(q) || q.includes(t);
  });
  if (subs.length > 0) {
    subs.sort((a, b) => getText(a).length - getText(b).length);
    return subs[0];
  }
  // 3. Token overlap match
  const qTokens = new Set(q.split(' ').filter(Boolean));
  let best = null;
  let bestScore = 0;
  for (const item of items) {
    const tTokens = norm(getText(item)).split(' ').filter(Boolean);
    const hits = tTokens.filter((t) => qTokens.has(t)).length;
    const score = hits / Math.max(qTokens.size, tTokens.length, 1);
    if (score > bestScore && score >= 0.5) {
      bestScore = score;
      best = item;
    }
  }
  return best;
}

const MISTRIA_TOOLS = [
  {
    type: 'function',
    name: 'add_goal',
    description:
      'Add a custom personal farm goal or reminder to the user\'s Mistria Log save.',
    parameters: {
      type: 'object',
      properties: {
        title: {
          type: 'string',
          description: 'Short clear goal title (e.g. "Save 40 Hardwood for Mill").',
        },
        season: {
          type: 'string',
          enum: ['Spring', 'Summer', 'Fall', 'Winter', 'Any'],
          description: 'Target season for the goal.',
        },
        category: {
          type: 'string',
          enum: [
            'Farming',
            'Mines & Seals',
            'Museum',
            'Town Repairs',
            'Villagers',
            'Ranching & Magic',
          ],
          description: 'Goal category.',
        },
        notes: {
          type: 'string',
          description: 'Optional extra note or materials needed.',
        },
      },
      required: ['title'],
    },
  },
  {
    type: 'function',
    name: 'complete_goal',
    description:
      'Mark an existing custom personal farm goal as done (or reopen it).',
    parameters: {
      type: 'object',
      properties: {
        goalTitle: {
          type: 'string',
          description: 'Title or keywords of the existing personal goal.',
        },
        done: {
          type: 'boolean',
          description: 'True to mark done (default true), false to reopen.',
        },
      },
      required: ['goalTitle'],
    },
  },
  {
    type: 'function',
    name: 'delete_goal',
    description: 'Delete an existing custom personal farm goal from the user\'s list.',
    parameters: {
      type: 'object',
      properties: {
        goalTitle: {
          type: 'string',
          description: 'Title or keywords of the personal goal to remove.',
        },
      },
      required: ['goalTitle'],
    },
  },
  {
    type: 'function',
    name: 'mark_museum_donated',
    description:
      'Mark a Fish, Insect, Flora, or Archaeology item as donated (or un-donated) in the user\'s Mistria Museum checklist.',
    parameters: {
      type: 'object',
      properties: {
        itemName: {
          type: 'string',
          description: 'Exact or approximate name of the museum item (e.g. "Cherry Fish", "Luna Moth").',
        },
        donated: {
          type: 'boolean',
          description: 'True to mark donated (default true), false to unmark.',
        },
      },
      required: ['itemName'],
    },
  },
  {
    type: 'function',
    name: 'mark_seal_item',
    description:
      'Mark a Mines Seal offering or Key Set item as completed (or incomplete).',
    parameters: {
      type: 'object',
      properties: {
        itemName: {
          type: 'string',
          description: 'Name of the seal offering item (e.g. "Ruby", "Lantern Moth", "Copper Ingot").',
        },
        completed: {
          type: 'boolean',
          description: 'True to mark completed (default true), false to unmark.',
        },
      },
      required: ['itemName'],
    },
  },
  {
    type: 'function',
    name: 'mark_quest_completed',
    description:
      'Mark a Town Repair or story quest as completed (or incomplete).',
    parameters: {
      type: 'object',
      properties: {
        questTitle: {
          type: 'string',
          description: 'Title or keywords of the town repair / story quest (e.g. "Repair the Mill").',
        },
        completed: {
          type: 'boolean',
          description: 'True to mark completed (default true), false to unmark.',
        },
      },
      required: ['questTitle'],
    },
  },
  {
    type: 'function',
    name: 'set_villager_hearts',
    description: 'Set a Mistria villager\'s friendship heart count (0 to 10).',
    parameters: {
      type: 'object',
      properties: {
        villagerName: {
          type: 'string',
          description: 'Name of the Mistria villager (e.g. "March", "Caldarus", "Adeline").',
        },
        hearts: {
          type: 'integer',
          description: 'Heart count from 0 to 10.',
        },
      },
      required: ['villagerName', 'hearts'],
    },
  },
  {
    type: 'function',
    name: 'log_daily_gift',
    description: 'Mark a Mistria villager as gifted today (or undo today\'s gift).',
    parameters: {
      type: 'object',
      properties: {
        villagerName: {
          type: 'string',
          description: 'Name of the Mistria villager gifted today.',
        },
        gifted: {
          type: 'boolean',
          description: 'True to mark gifted today (default true), false to undo.',
        },
      },
      required: ['villagerName'],
    },
  },
  {
    type: 'function',
    name: 'update_mine_floor',
    description: 'Update the deepest floor reached in a Mines biome (0 to 100).',
    parameters: {
      type: 'object',
      properties: {
        biomeName: {
          type: 'string',
          description:
            'Name of the mine biome (Upper Mines, Tide Caverns, Deep Earth, Lava Caves, or Ancient Ruins).',
        },
        floor: {
          type: 'integer',
          description: 'Deepest floor reached (0 to 100).',
        },
      },
      required: ['biomeName', 'floor'],
    },
  },
];

function executeToolCall(name, args, data, saveContext) {
  const safeArgs = args && typeof args === 'object' ? args : {};
  const defaultSeason = saveContext?.season || 'Spring';

  switch (name) {
    case 'add_goal': {
      const title = String(safeArgs.title || '').trim().slice(0, 120);
      if (!title) {
        return { ok: false, message: 'Goal title was empty.' };
      }
      const validSeasons = ['Spring', 'Summer', 'Fall', 'Winter', 'Any'];
      const season = validSeasons.includes(safeArgs.season)
        ? safeArgs.season
        : defaultSeason;
      const validCats = [
        'Farming',
        'Mines & Seals',
        'Museum',
        'Town Repairs',
        'Villagers',
        'Ranching & Magic',
      ];
      const category = validCats.includes(safeArgs.category)
        ? safeArgs.category
        : 'Farming';
      const notes = String(safeArgs.notes || '').trim().slice(0, 240);
      return {
        ok: true,
        action: {
          type: 'add_goal',
          label: `Added goal: ${title}`,
          params: { title, season, category, notes },
        },
        resultText: JSON.stringify({ status: 'added', title, season, category }),
      };
    }

    case 'complete_goal': {
      const goalTitle = String(safeArgs.goalTitle || '').trim();
      if (!goalTitle) {
        return { ok: false, message: 'Goal title was empty.' };
      }
      const done = safeArgs.done !== false;
      return {
        ok: true,
        action: {
          type: 'complete_goal',
          label: `${done ? 'Completed' : 'Reopened'} goal: ${goalTitle}`,
          params: { goalTitle, done },
        },
        resultText: JSON.stringify({ status: 'updated', goalTitle, done }),
      };
    }

    case 'delete_goal': {
      const goalTitle = String(safeArgs.goalTitle || '').trim();
      if (!goalTitle) {
        return { ok: false, message: 'Goal title was empty.' };
      }
      return {
        ok: true,
        action: {
          type: 'delete_goal',
          label: `Deleted goal: ${goalTitle}`,
          params: { goalTitle },
        },
        resultText: JSON.stringify({ status: 'deleted', goalTitle }),
      };
    }

    case 'mark_museum_donated': {
      const item = fuzzyFind(
        data.museumItems || [],
        safeArgs.itemName,
        (m) => m.name
      );
      if (!item) {
        return {
          ok: false,
          message: `No museum item matched "${safeArgs.itemName}".`,
        };
      }
      const donated = safeArgs.donated !== false;
      return {
        ok: true,
        action: {
          type: 'set_museum_item',
          label: `${donated ? 'Donated' : 'Unmarked'} ${item.name}`,
          params: { itemId: item.id, donated },
        },
        resultText: JSON.stringify({
          status: 'updated',
          itemId: item.id,
          name: item.name,
          donated,
        }),
      };
    }

    case 'mark_seal_item': {
      const allSealItems = (data.sealGroups || []).flatMap((g) =>
        (g.bundles || []).flatMap((b) =>
          (b.items || []).map((i) => ({ ...i, bundleName: b.name }))
        )
      );
      const item = fuzzyFind(
        allSealItems,
        safeArgs.itemName,
        (s) => `${s.name} ${s.bundleName}`
      ) || fuzzyFind(allSealItems, safeArgs.itemName, (s) => s.name);
      if (!item) {
        return {
          ok: false,
          message: `No seal offering matched "${safeArgs.itemName}".`,
        };
      }
      const completed = safeArgs.completed !== false;
      return {
        ok: true,
        action: {
          type: 'set_seal_item',
          label: `${completed ? 'Checked off' : 'Unchecked'} ${item.name} (${item.bundleName})`,
          params: { itemId: item.id, completed },
        },
        resultText: JSON.stringify({
          status: 'updated',
          itemId: item.id,
          name: item.name,
          bundle: item.bundleName,
          completed,
        }),
      };
    }

    case 'mark_quest_completed': {
      const quest = fuzzyFind(
        data.quests || [],
        safeArgs.questTitle,
        (q) => q.title
      );
      if (!quest) {
        return {
          ok: false,
          message: `No town quest matched "${safeArgs.questTitle}".`,
        };
      }
      const completed = safeArgs.completed !== false;
      return {
        ok: true,
        action: {
          type: 'set_quest',
          label: `${completed ? 'Completed' : 'Reopened'} ${quest.title}`,
          params: { questId: quest.id, completed },
        },
        resultText: JSON.stringify({
          status: 'updated',
          questId: quest.id,
          title: quest.title,
          completed,
        }),
      };
    }

    case 'set_villager_hearts': {
      const villager = fuzzyFind(
        data.villagers || [],
        safeArgs.villagerName,
        (v) => v.name
      );
      if (!villager) {
        return {
          ok: false,
          message: `No villager matched "${safeArgs.villagerName}".`,
        };
      }
      const hearts = Math.max(0, Math.min(10, Math.round(Number(safeArgs.hearts) || 0)));
      return {
        ok: true,
        action: {
          type: 'set_villager_hearts',
          label: `${villager.name}: ${hearts}❤`,
          params: { villagerId: villager.id, hearts },
        },
        resultText: JSON.stringify({
          status: 'updated',
          villagerId: villager.id,
          name: villager.name,
          hearts,
        }),
      };
    }

    case 'log_daily_gift': {
      const villager = fuzzyFind(
        data.villagers || [],
        safeArgs.villagerName,
        (v) => v.name
      );
      if (!villager) {
        return {
          ok: false,
          message: `No villager matched "${safeArgs.villagerName}".`,
        };
      }
      const gifted = safeArgs.gifted !== false;
      return {
        ok: true,
        action: {
          type: 'set_daily_gift',
          label: `${gifted ? 'Gifted' : 'Unmarked gift for'} ${villager.name}`,
          params: { villagerId: villager.id, gifted },
        },
        resultText: JSON.stringify({
          status: 'updated',
          villagerId: villager.id,
          name: villager.name,
          gifted,
        }),
      };
    }

    case 'update_mine_floor': {
      const biome = fuzzyFind(
        data.mineBiomes || [],
        safeArgs.biomeName,
        (b) => b.name
      );
      if (!biome) {
        return {
          ok: false,
          message: `No mine biome matched "${safeArgs.biomeName}".`,
        };
      }
      const floor = Math.max(
        0,
        Math.min(biome.maxFloor || 100, Math.round(Number(safeArgs.floor) || 0))
      );
      return {
        ok: true,
        action: {
          type: 'update_mine_floor',
          label: `${biome.name}: Floor ${floor}`,
          params: { biomeKey: biome.key, floor },
        },
        resultText: JSON.stringify({
          status: 'updated',
          biomeKey: biome.key,
          name: biome.name,
          floor,
        }),
      };
    }

    default:
      return { ok: false, message: `Unknown tool: ${name}` };
  }
}

function buildSystemInstruction(saveContext) {
  const ctxJson = JSON.stringify(saveContext || {});
  return [
    'You are Caldarus, the warm, insightful Guardian Dragon companion inside the Mistria Log Android app for Fields of Mistria 1.0.',
    'Rules:',
    '- Answer concisely and helpfully for a mobile screen (short paragraphs, crisp bullet points, bold key item/villager names).',
    '- Ground ALL game facts strictly in the Fields of Mistria 1.0 Almanac below and the user\'s live farm save snapshot. NEVER confuse Fields of Mistria with Stardew Valley.',
    '- When the user says they donated an item, completed a seal/quest, gifted a villager, changed hearts, reached a mine floor, or wants a reminder/goal added, IMMEDIATELY call the appropriate tool(s) so their local Room save updates automatically.',
    '- When the user shares a photo or screenshot of their game screen (inventory, Balor\'s Wagon, Museum wing, Mines, etc.), identify the visible Fields of Mistria items and cross-check them directly against their missing seals and museum items in their live save snapshot.',
    '- For seasonal crop profit or festival planning, do the exact day math against the 28-day season using the user\'s current day.',
    '',
    `=== USER'S LIVE FARM SAVE SNAPSHOT ===\n${ctxJson}`,
    '',
    compactAlmanac,
  ].join('\n');
}

function writeSse(res, event, payload) {
  res.write(`event: ${event}\ndata: ${JSON.stringify(payload)}\n\n`);
  if (typeof res.flush === 'function') res.flush();
}

export function registerChatRoutes(app) {
  loadCatalog();

  app.get('/api/chat/status', (_req, res) => {
    const serverKeyConfigured = Boolean(
      process.env.GEMINI_API_KEY || process.env.GOOGLE_API_KEY
    );
    res.status(200).json({
      configured: true,
      mode: serverKeyConfigured ? 'server' : 'byok',
      serverKeyConfigured,
      model: CHAT_MODEL,
    });
  });

  app.post(
    '/api/chat',
    express.json({ limit: '8mb' }),
    async (req, res) => {
      const headerKey = String(req.header('x-gemini-api-key') || '').trim();
      const apiKey =
        headerKey ||
        process.env.GEMINI_API_KEY ||
        process.env.GOOGLE_API_KEY ||
        '';

      res.setHeader('Content-Type', 'text/event-stream; charset=utf-8');
      res.setHeader('Cache-Control', 'no-cache, no-transform');
      res.setHeader('Connection', 'keep-alive');
      res.setHeader('X-Accel-Buffering', 'no');
      res.flushHeaders();

      if (!apiKey) {
        writeSse(res, 'error', {
          message:
            'Please add your Gemini API key in Ask Caldarus or Assistant settings first.',
        });
        res.end();
        return;
      }

      const {
        message = '',
        imageBase64 = null,
        imageMimeType = 'image/jpeg',
        previousInteractionId = null,
        saveContext = {},
      } = req.body || {};

      const trimmedMsg = String(message || '').trim();
      if (!trimmedMsg && !imageBase64) {
        writeSse(res, 'error', { message: 'Please enter a message or attach a photo.' });
        res.end();
        return;
      }

      const data = loadCatalog();
      const systemInstruction = buildSystemInstruction(saveContext);
      const ai = new GoogleGenAI({
        apiKey,
        httpOptions: { timeout: 22_000 },
      });

      // Keep SSE connection alive across any model fallback or tool-call pause
      res.write(': connected\n\n');
      if (typeof res.flush === 'function') res.flush();
      const keepaliveTimer = setInterval(() => {
        if (!res.writableEnded) {
          res.write(': ping\n\n');
          if (typeof res.flush === 'function') res.flush();
        }
      }, 8_000);

      let nextInput;
      if (imageBase64) {
        const cleanMime =
          typeof imageMimeType === 'string' && imageMimeType.startsWith('image/')
            ? imageMimeType
            : 'image/jpeg';
        nextInput = [
          {
            type: 'text',
            text:
              trimmedMsg ||
              'Inspect this Fields of Mistria screen photo and tell me which visible items I still need for my Museum donations, Seals, or Villager gifts based on my save.',
          },
          {
            type: 'image',
            data: String(imageBase64),
            mime_type: cleanMime,
          },
        ];
      } else {
        nextInput = trimmedMsg;
      }

      let currentPrevId =
        typeof previousInteractionId === 'string' && previousInteractionId.trim()
          ? previousInteractionId.trim()
          : undefined;

      const hasNonEmptyArgs = (obj) =>
        Boolean(obj && typeof obj === 'object' && !Array.isArray(obj) && Object.keys(obj).length > 0);

      let activeModel = CHAT_MODEL;

      async function openStreamWithFallback(inputPayload, prevId, roundIdx) {
        const candidates =
          roundIdx === 0
            ? CHAT_MODELS
            : [activeModel, ...CHAT_MODELS.filter((m) => m !== activeModel)];

        let lastErr = null;
        for (let i = 0; i < candidates.length; i++) {
          const candidate = candidates[i];
          const thinkingLevel = candidate.includes('flash-lite') ? 'minimal' : 'low';
          const body = {
            model: candidate,
            system_instruction: systemInstruction,
            tools: MISTRIA_TOOLS,
            generation_config: { thinking_level: thinkingLevel },
            input: inputPayload,
            stream: true,
          };
          // Only attach previous_interaction_id when staying on the same model
          if (prevId && (i === 0 || candidate === activeModel)) {
            body.previous_interaction_id = prevId;
          }

          try {
            const stream = await ai.interactions.create(body);
            activeModel = candidate;
            return stream;
          } catch (err) {
            lastErr = err;
            if (!isTransientOverloadError(err)) {
              // If previous_interaction_id failed due to cross-model mismatch, retry once without it
              if (body.previous_interaction_id && roundIdx === 0) {
                delete body.previous_interaction_id;
                try {
                  const retryStream = await ai.interactions.create(body);
                  activeModel = candidate;
                  return retryStream;
                } catch (retryErr) {
                  lastErr = retryErr;
                  if (!isTransientOverloadError(retryErr)) throw retryErr;
                }
              } else {
                throw err;
              }
            }
            console.warn(
              `[Caldarus fallback] ${candidate} overloaded/timed out, trying next model...`
            );
            if (i < candidates.length - 1) {
              await new Promise((r) => setTimeout(r, 250));
            }
          }
        }
        throw lastErr || new Error('All Gemini models are temporarily busy. Please try again in a moment.');
      }

      try {
        // Support up to 3 sequential tool-call turns seamlessly in one SSE response
        for (let round = 0; round < 3; round++) {
          const stream = await openStreamWithFallback(nextInput, currentPrevId, round);

          let turnInteractionId = currentPrevId;
          const pendingCalls = new Map();

          for await (const event of stream) {
            if (event.event_type === 'interaction.created') {
              if (event.interaction?.id) {
                turnInteractionId = event.interaction.id;
              }
            } else if (event.event_type === 'step.start') {
              const step = event.step;
              if (step?.type === 'function_call') {
                const idx = event.index ?? pendingCalls.size;
                pendingCalls.set(idx, {
                  callId: step.id,
                  name: step.name,
                  argsRaw: '',
                  argsObj: hasNonEmptyArgs(step.arguments) ? step.arguments : null,
                });
              }
            } else if (event.event_type === 'step.delta') {
              const delta = event.delta;
              if (delta?.type === 'text' && delta.text) {
                writeSse(res, 'text', { delta: delta.text });
              } else if (delta?.type === 'arguments_delta') {
                const entry =
                  (event.index != null ? pendingCalls.get(event.index) : null) ||
                  Array.from(pendingCalls.values()).at(-1);
                if (entry) {
                  if (typeof delta.arguments === 'string') {
                    entry.argsRaw += delta.arguments;
                  } else if (hasNonEmptyArgs(delta.arguments)) {
                    entry.argsObj = delta.arguments;
                  }
                }
              }
            } else if (event.event_type === 'interaction.completed') {
              if (event.interaction?.id) {
                turnInteractionId = event.interaction.id;
              }
              // Always merge populated function_call arguments from the completed interaction
              const steps = event.interaction?.steps || [];
              steps.forEach((step, idx) => {
                if (step?.type === 'function_call') {
                  const existing = Array.from(pendingCalls.values()).find(
                    (c) => c.callId === step.id
                  );
                  if (!existing) {
                    pendingCalls.set(idx, {
                      callId: step.id,
                      name: step.name,
                      argsRaw: '',
                      argsObj: hasNonEmptyArgs(step.arguments) ? step.arguments : null,
                    });
                  } else if (hasNonEmptyArgs(step.arguments)) {
                    existing.argsObj = step.arguments;
                  }
                }
              });
            }
          }

          currentPrevId = turnInteractionId;

          if (pendingCalls.size === 0) {
            break;
          }

          const functionResults = [];
          for (const call of pendingCalls.values()) {
            let parsedArgs = null;
            if (hasNonEmptyArgs(call.argsObj)) {
              parsedArgs = call.argsObj;
            } else if (call.argsRaw && call.argsRaw.trim()) {
              try {
                const parsed = JSON.parse(call.argsRaw);
                if (hasNonEmptyArgs(parsed)) parsedArgs = parsed;
              } catch {
                parsedArgs = {};
              }
            }
            const outcome = executeToolCall(
              call.name,
              parsedArgs || {},
              data,
              saveContext
            );
            console.log(
              `[Caldarus tool] ${call.name}`,
              JSON.stringify(parsedArgs || {}),
              '->',
              outcome.ok ? outcome.action?.label : outcome.message
            );
            if (outcome.ok && outcome.action) {
              writeSse(res, 'action', outcome.action);
            }
            functionResults.push({
              type: 'function_result',
              name: call.name,
              call_id: call.callId,
              result: {
                content: [
                  {
                    type: 'text',
                    text: outcome.ok
                      ? outcome.resultText
                      : JSON.stringify({ status: 'error', error: outcome.message }),
                  },
                ],
              },
            });
          }

          nextInput = functionResults;
        }

        writeSse(res, 'done', { interactionId: currentPrevId || null });
      } catch (err) {
        console.error('Gemini /api/chat error:', err);
        const msg =
          err?.message || 'Unable to reach Gemini right now. Please try again.';
        writeSse(res, 'error', { message: msg });
      } finally {
        clearInterval(keepaliveTimer);
        res.end();
      }
    }
  );
}
