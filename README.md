# Mistria Log — Fields of Mistria Companion

A daily companion and progress tracker for **Fields of Mistria** built with the Atmospheric Glass design language in a **Caldarus Emerald & Moonstone** theme (Dark: *Caldarus Grove*, Light: *Sunlit Mistria Meadow*), powered by React, TypeScript, Vite, Express, Firebase Auth (Google Sign-In), and Cloud Firestore real-time sync.

## Features

- **Daily Feed & 28-Day Calendar**: Swipe between days or pick any date; view all 34 villager birthdays with easy-pick & loved gifts, Friday Night at the Sleeping Dragon Inn, Saturday Market, weekend date windows, seasonal festivals, contest gathering reminders, and custom goals.
- **Mines Seals & Key Sets**: Track every Mines Dragon Seal from Floor 20 (Water Seal) through Floor 100 (Final Seal), plus Legendary Fish, Legendary Bugs, and seasonal harvest collections.
- **Checklists**: Museum wings (Fish, Insects, Flora, Archaeology), all 34 Mistria villagers (hearts, daily gifts, & all 12 marriage candidates), 5 Mines biomes, 19 Town Repair & story quests, 8 Blacksmith & Tackle tool tiers, Caldarus Dragon spells, and personal goals.
- **Instant Search**: Filter across villagers, easy/loved gifts, museum specimens, seals, and town repairs.
- **Town Rank Overview & Cloud Sync**: Multi-save management with live Town Rank calculation (Wood Star through Mistril Star).

## Live App & Cloud Setup

- **Custom URL:** https://mistria-companion.cloud.run
- **Default Cloud Run URL:** https://mistria-log-156138649429.us-west2.run.app
- **Android APK Download:** https://mistria-companion.cloud.run/downloads/mistria-log.apk
- **GCP Project:** `keen-mesh-76t0w` (Starter Tier, region `us-west2`)
- **Cloud Run Service:** `mistria-log`
- **Firestore Database:** `mistria-log-db` (`firestore.rules` + `firebase-blueprint.json`)

## Development

```bash
bun install
bun run build
node server.js
```
