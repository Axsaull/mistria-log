# Mistria Log — Fields of Mistria Companion

A 100% native Android companion app (plus companion web download host) for **Fields of Mistria 1.0**, built with the Atmospheric Glass design language in a **Caldarus Emerald & Moonstone** theme (Dark: *Caldarus Grove*, Light: *Sunlit Mistria Meadow*).

## Native Android App (`android-app/`, v2.0.0)

Built natively with **zero WebView or TWA wrapper** for instant 0ms offline performance:

- **UI & Navigation**: Kotlin, Jetpack Compose, Material 3, true edge-to-edge display (`enableEdgeToEdge()`), native predictive back gestures, bundled **Nunito** rounded typography, and instant stateful tab switching via `navigation-compose` with preserved scroll state across all 5 tabs (`Home`, `Search`, `Seals`, `Checklists`, `Assistant`).
- **Offline Data & Persistence**: Complete Fields of Mistria 1.0 static almanac bundled locally in `assets/mistria_data.json` + Room SQLite (`FarmSaveEntity`, `CustomGoalEntity`, `StaticCatalogEntity`) + Jetpack DataStore (`UserPreferencesStore`) for multi-save farm progress and theme preferences.
- **Performance**: `LazyColumn` / `LazyVerticalGrid` with stable keys and content types, `remember` / `derivedStateOf` state derivation, spring animations, R8 code shrinking, and an ART Baseline Profile (`androidx.profileinstaller` + `baseline-prof.txt`).

## Features

- **Daily Feed & 28-Day Calendar**: Swipe between days or pick any date; view all 34 villager birthdays with easy-pick & loved gifts, Friday Night at the Sleeping Dragon Inn, Saturday Market, weekend date windows, seasonal festivals, crop profit tips, needed seals, and custom goals.
- **Mines Seals & Key Sets**: Track every Mines Dragon Seal from Floor 20 (Water Seal) through Floor 100 (Final Seal), plus Legendary Fish, Legendary Bugs, and seasonal harvest collections.
- **Checklists**: Museum wings (Fish, Insects, Flora, Archaeology), all 34 Mistria villagers (hearts, daily gifts, & all 12 marriage candidates), seasonal crops, 5 Mines biomes, 19 Town Repair & story quests, 8 Blacksmith & Tackle tool tiers, Caldarus Dragon spells, and personal goals.
- **Instant Search**: Filter across villagers, easy/loved gifts, museum specimens, seals, town repairs, and crops.
- **Town Rank Overview & Multi-Save**: Local Room SQLite multi-save management with live Town Rank calculation (Wood Star through Mistril Star).

## Live Links & APK Download

- **Native Android APK (v2.0.0):** https://mistria-companion.cloud.run/downloads/mistria-log.apk
- **Web Companion & Download Page:** https://mistria-companion.cloud.run
- **GCP Project:** `keen-mesh-76t0w` (Starter Tier, region `us-west2`)
- **Cloud Run Service:** `mistria-log`

## Building

```bash
# Native Android release APK
cd android-app && gradle assembleRelease

# Companion web host
bun install && bun run build && node server.js
```

