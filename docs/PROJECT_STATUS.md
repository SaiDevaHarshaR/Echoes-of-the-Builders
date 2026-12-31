# Project status — 0.36.0

**0.36.0 is a development source milestone, not a verified playable release or installable JAR.** It carries forward the real-item chest-minecart cargo system from 0.35.0 and adds the v0.4-canon named cast, Indra/Airavata/Vajra source integration, the campaign-gated Herobrine–Dreadlord conflict, and persistent abstract military ledgers.

## Current source implementation

- **Content catalogue:** 147 unique quests, 72 authored main-campaign scenes / 216 decisions, 88 optional stories / 264 choices, thirteen active RPG abilities, sixteen occupations and fourteen real input-consuming resident recipes. The 72-scene campaign spine is not the complete 100+ hour branching story.
- **Named cast:** 20 registered figures share the persistent Builder entity, profile, memory and dialogue foundations: Herobrine, Notch, Entity 303, Pre-Herobrine, Indra, Dreadlord, Jesse, Petra, Olivia, Axel, Lukas, Gabriel, Ellegaard, Magnus, Soren, Ivor, Apām Napāt, Trita Āptya, Ahi Budhnya and the Ṛbhus. Jesse is explicitly not an Order member. Excluded major Devas are not registered.
- **Indra and Airavata:** Indra is exceptionally rare and invulnerable, with a three-stage questline beginning on actual contact. Airavata is a separate persistent white four-tusk flying-elephant entity with its own model and texture; it follows its owning Indra and only that exact Indra may ride it. Its invulnerability is not assumed because canon does not specify it. Airavata currently does not fight.
- **Vajra:** registered as a one-stack item, with an icon, item model and creative-tab testing access. It has no recipe, automatic reward or powers. Indra's personal gifting decision and the exact divine abilities remain unresolved by canon and are deliberately not fabricated.
- **Final war:** the main conflict unlocks only after the 72-scene campaign, 100 active hours and the final recorded campaign choice. The player may choose Herobrine, Dreadlord, neutral, spy, observe or independent. Nearby existing named leaders are reused where possible and paired as persistent combatants. A tracked Dreadlord defeat schedules his return after seven in-game days in the defeat dimension, even if the player travels to another realm.
- **Military command/economy foundation:** each faction has nine specialised divisions and twelve generated named general identities. Every general has a stable role, temperament, troop specialty, assigned division and loyalty value. Daily world-time simulation updates abstract troop counts, food/iron/coin supplies, morale and loyalty. `/ancientbuilders war inspect herobrine|dreadlord` exposes the saved division and command roster. These are **abstract ledgers**, not physically spawned armies or a complete war simulator.
- **Story Mode / Order foundation:** the Season 1 adventuring group and all five Order members have roster entries, profile guidance and generated character visuals. When Jesse appears, Petra, Olivia, Axel and Lukas spawn as separate persistent followers linked to Jesse by saved UUID; Reuben is a separate pig companion with the same owner/follow relationship. Their canonical bases, recreated Story Mode locations, Jesse's expedition/mission board and full friendship/romance storylines are not complete.
- **Civilisation transport:** same-dimension/same-faction physical cargo shipments move actual registry-aware ItemStacks in persistent chest minecarts between designated barrels. They use bounded loaded-only A*, manifest fingerprints, endpoint locks and conservative before/after journals. They are separate from abstract reserve shipments. No world-scale rail/bridge/water graph or cross-dimensional gateways exist.
- **Resident and economy systems:** persistent profiles, relationships, family generations, daily needs, worksite leases, off-screen goal/memory records, fourteen bounded recipes, physical stockpile audits, market stock transferred from faction reserves, and abstract civilisation reserve caravans. Off-screen records do not claim unloaded entities physically moved or built.
- **AI and interface:** provider-neutral dialogue/fallback, bounded memory retrieval and retention, provider circuit breakers, 20-section journal, local atlas/relationship view and client visual animation source are present. Live provider acceptance and Minecraft UI testing remain outstanding.

## Validation completed in this environment

- Pure-Java regression suite: passed, including the 20-character roster, alignment classifications, Indra quest objective sequence, final-war stance policy, return timing, and both factions' nine divisions / twelve general profiles.
- Java syntax parsing: passed for the current 168 Java source files. This does not resolve Minecraft/NeoForge APIs or prove Java type correctness.
- JSON/PNG and generated asset checks: validated by the release-check pipeline; the pipeline checks the named cast, Airavata and Vajra resources alongside resident and guardian resources.
- Source integration guards: passed for 147 unique quests, the 72-scene / 88-story catalogues, physical cargo safety, named roster, Indra/Airavata, Reuben, Vajra boundaries, campaign-gated war, and saved faction-ledger wiring.
- **Gradle/NeoForge build not completed:** the wrapper could not resolve `downloads.gradle.org` or `services.gradle.org` because DNS/network access failed before dependency resolution. No installable JAR is included.

## Remaining work and honest boundaries

| Area | Approximate source implementation | Remaining work |
|---|---:|---|
| Core gameplay and resident simulation | 95% | Long-session survival balance, more bespoke world interactions and Minecraft runtime tests |
| Civilisation economy and physical transport | 97% | World-scale rail/bridge/water routing, gateways, robust cross-save transaction recovery and physical economy reconciliation |
| Main campaign and narrative | 85% | Fully authored 100+ hour branching story, bespoke boss arcs, all choices/endings, cutscenes and narrative acceptance |
| Indra / Vajra / Airavata | 75% | Indra's complete individual questline, attendants/domains/blessings, Airavata flight/combat tuning and user-defined Vajra powers/gifting logic |
| Herobrine–Dreadlord war | 65% | Actual fortresses/strongholds, physical troops and generals, territorial movement, sieges, infiltration, disguise, strategic Atlas intelligence and autonomous war outcomes |
| Story Mode / Order | 60% | Biome-separated homes/bases, recreated locations, autonomous expeditions, Jesse mission board, optional relationship arcs and Ivor's independent rejoining decision |
| UI | 95% source implementation | Controller/gamepad, narration, screen-reader, drag/drop and live client QA |
| AI dialogue and memory | 98% source implementation | Live provider contracts, long-session recall, adversarial tests, local model and TTS acceptance |
| Character/visual pipeline | 95% source implementation | In-game texture/UV/lighting/reload/render-distance validation and character-specific animation polish |
| Release readiness | Not verified | Successful Gradle build, JAR inspection, client/server launches, GameTests, save migration and 8 GB target-PC profiling |

**Whole-project estimate: approximately 95% source-feature completion.** This remains a subjective engineering estimate across unlike systems; it is not measured coverage and is not 95% playable-release readiness. The major unfinished items are listed above. The Builders' disappearance mystery remains unresolved; no hidden explanation is exposed in code comments or development documentation.

## Build and verify

Requires a 64-bit JDK 21 and internet access to download Gradle 8.12.1 and Minecraft/NeoForge dependencies.

Windows PowerShell:
```powershell
gradlew.bat clean build
gradlew.bat runClient
gradlew.bat runServer
```

Linux/macOS:
```sh
./gradlew clean build
./gradlew runClient
./gradlew runServer
```

Offline source/resource checks:
```sh
SKIP_GRADLE_BUILD=1 ./scripts/release-check/release-check.sh
```

A syntax parse is not a Minecraft/NeoForge type-check. The full build must be rerun on a machine that can download the Gradle and game dependencies before calling this a playable release.
