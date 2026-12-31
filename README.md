# Echoes of the Builders

**A living civilization mod for Minecraft Java Edition**

Discover the last remnants of the Ancient Builders — the people who shaped the world long before you. Explore their ruins, meet the survivors who still walk the land, help their settlements endure, face the guardians that protect their secrets, and slowly uncover the mystery of their disappearance.

> **Current status:** Source milestone `0.33.0`  
> This is an active development package. A fully verified installable JAR and complete playable release are not yet available.

---

## Features

### Living Civilization
- Persistent Builder residents with occupations, personalities, needs, memories, and relationships
- Settlements with farms, workstations, stockpiles, production recipes, and trade
- Physical barrel-based storage players can deposit into and withdraw from
- Terrain-aware local caravan routes (visual markers for now)
- Off-screen autonomy and household simulation

### Exploration & Mystery
- Ancient ruins, markers, runes, inscriptions, and puzzle mechanisms
- Relics (Memory, Warding, Wayfinder)
- Journal system with atlas, relationship web, and quest tracking
- Large authored campaign + optional side stories with meaningful choices

### Combat & Encounters
- Guardian bosses with distinct combat profiles
- Special named figures that can appear in your world:
  - **Herobrine** — disposition changes based on your conduct
  - **Pre-Herobrine**
  - **Entity 303**
  - **Notch**
- Additional story-inspired characters planned (Indra and others)

### Systems
- 20-section server-synced journal
- Death position snapshots and configurable keepInventory handling
- AI dialogue adapters (offline + provider-ready)
- Extensive world data persistence for profiles, memories, factions, and more

---

## Requirements

| Component       | Version          |
|-----------------|------------------|
| Minecraft       | 1.21.1           |
| Loader          | NeoForge 21.1.x  |
| Java            | 21               |

---

## Building from Source

Requires a 64-bit JDK 21 and internet access for dependencies.

**Windows**
```powershell
gradlew.bat clean build
gradlew.bat runClient
```

**Linux / macOS**
```bash
./gradlew clean build
./gradlew runClient
```

After a successful build the JAR will appear in `build/libs/`.

Quick source validation (no full Gradle):
```bash
SKIP_GRADLE_BUILD=1 ./scripts/release-check/release-check.sh
```

---

## Important Notes

- The campaign is an expanded authored spine, not yet a complete 100+ hour branching adventure.
- Caravan minecarts are currently empty visual markers. True cargo transport and global route networks are still in progress.
- Stockpile journals improve recovery after crashes but do not make Minecraft’s separate save files fully atomic.
- Special figures (Herobrine, etc.) use the same systems as regular Builders and respect player conduct.
- The disappearance mystery is intentionally left unresolved in documentation.

For detailed implementation status, remaining work, and design decisions see the `docs/` folder:
- `PROJECT_STATUS.md`
- `REMAINING_WORK.md`
- `ROADMAP.md`
- `SPECIAL_BUILDERS.md`
- `CANON_DECISIONS_v0.4.txt`

---

## Feedback & Contribution

This mod is under heavy active development. Bug reports, balance feedback, and suggestions are welcome once a playable build is available.

Please keep spoilers about endings, hidden identities, and major plot points out of public discussion.

---

*Echoes of the Builders* — the past is still alive.
