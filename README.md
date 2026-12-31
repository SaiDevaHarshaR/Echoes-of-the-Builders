# The Ancient Builders — Minecraft Java Mod

**Source milestone: 0.36.0.** This is a development source package, **not a verified playable release or installable JAR**. It includes **147 unique quest definitions, 72 authored campaign scenes / 216 persistent decisions, 88 optional stories / 264 choices**, 13 active RPG abilities, sixteen job-linked resident professions and a 20-section server-synchronised journal. Settlement storage has deterministic complete-snapshot audits, explicitly registered vanilla barrels, fourteen input-consuming occupation recipes, witnessed harvest/work events and journalled player stockpile transfers. Physical cargo shipments now debit actual source-barrel ItemStacks, load them into persistent chest minecarts, follow persisted, revalidated bounded local A* waypoint segments over naturally loaded safe terrain, and hand the items to a designated destination barrel through a second before/after journal. Source and destination endpoints are locked when a transaction is ambiguous; locked barrels reject direct player interaction. The cart inventory is checked against its persisted manifest fingerprint during travel and before delivery, and unexpected hopper/mod container mutation enters manual review. Destination selection prefers a loaded barrel with full-manifest capacity, then an unloaded endpoint, and never chooses review-locked endpoints. This is same-dimension/same-faction transport, not yet a world-scale rail/bridge graph, cross-dimensional gateway network or atomic commit across Minecraft's separate entity, block-entity and SavedData files. The campaign is a 72-scene authored spine, not yet the complete 100+ hour adventure. The disappearance mystery remains unresolved.

The latest user-confirmed canon is recorded in [`docs/CANON_DECISIONS_v0.4.txt`](docs/CANON_DECISIONS_v0.4.txt); unresolved decisions are not inferred. The latest 0.36.0 implementation is documented in [`docs/ROUND_25_IMPLEMENTATION.md`](docs/ROUND_25_IMPLEMENTATION.md); the 0.35.0 implementation is retained in [`docs/ROUND_24_IMPLEMENTATION.md`](docs/ROUND_24_IMPLEMENTATION.md); the 0.34.0 implementation is retained in [`docs/ROUND_23_IMPLEMENTATION.md`](docs/ROUND_23_IMPLEMENTATION.md); the 0.30.0 milestone remains in [`docs/ROUND_18_IMPLEMENTATION.md`](docs/ROUND_18_IMPLEMENTATION.md), and the implementation/release backlog is in [`docs/REMAINING_WORK.md`](docs/REMAINING_WORK.md).

A single-player Minecraft Java adventure centered on a living ancient civilization. Plot reveals, hidden identities, secret locations, quest solutions and endings are deliberately kept out of public documentation.

## Toolchain
- Minecraft Java Edition **1.21.1**
- **NeoForge 21.1.268**
- **Java 21**
- **ModDevGradle 2.0.150**

## Included systems

- Persistent world records for Builder profiles, individual memories, relationships, discoveries, journals, family members, civilization factions, research, trade, campaigns and player deaths.
- Configurable `keepInventory=true` enforcement and death-position snapshot/respawn handling. Exact respawn in unsafe/void positions still requires in-game acceptance testing.
- Optional provider-neutral HTTP dialogue for Gemini, OpenRouter, Cohere and generic compatible/local endpoints, with configurable fallback and prewritten offline dialogue. AI is disabled by default; OpenAI and Claude are not built-in provider choices. AI can only return text; it cannot execute game actions. Per-player request gating prevents overlapping replies, rejected cooldown attempts do not extend the cooldown, and player-authored memories/transcripts/objectives are passed as bounded JSON data explicitly marked untrusted. Custom endpoints allow plaintext HTTP only for loopback hosts; remote endpoints require HTTPS and URL-embedded credentials are rejected.
- Per-Builder conversation continuity, importance/topic-ranked memory retrieval, duplicate consolidation, bounded prompt/history/output, response-body cap, provider cooldown and offline fallback. Gemini requests use the stateless Interactions API with `store: false`; local per-Builder memory remains in the world save. Optional local operating-system TTS.
- Persistent Builder entities with deterministic names, personalities, **sixteen generated occupations linked directly to sixteen matching textures and regalia layers**, needs, age/lifespan, occupation-specific work sites and signature structures, local navigation, households, routines, relationships and individual memory.
- Fourteen occupations now have bounded real input/output recipes against one loaded vanilla settlement barrel per batch. PREPARED transfer/production journals compare recorded before/after fingerprints after reconnect; mixed states are surfaced for operator review, and capacity checks fail closed before item mutation. Growers and Herbalists retain real vanilla harvest/regrowth loops. Remaining occupations still include presentation, exploration or diplomacy-oriented work cycles and are not falsely credited with item production.
- Twenty canon-aligned named figures now share the persistent Builder memory/dialogue path: the four original special Builders, Indra, Dreadlord, the five Minecraft: Story Mode Season 1 adventurers, the five Order of the Stone members, and four approved Rigvedic non-Deva divine figures. Jesse is separate from the Order; major Devas explicitly excluded by canon are not registered.
- Overworld/Nether/End ruins, inscriptions, discoveries, memory anchors and two-stage rune puzzles.
- Living society: camps, journals, projects, family/mentor relationships, gifts, arguments, meetings, reputation, coded notes, private-language progress, errands, observation, rescue events and weather effects.
- Six persistent civilizations/factions across three dimensions, population/prosperity/trade/technology/defence progression, daily abstract production/consumption for five resource types, scarcity tracking and realm-specific markets.
- Daily off-screen resident autonomy persists a deterministic personal goal, activity focus, explanation and bounded recent history. A rotating 256-resident/day budget prevents unbounded server work; social interactions update persistent relationship edges and selected memories. Faction research, diplomacy, defence and stewardship consequences are applied from bounded daily snapshots. This is decision/memory simulation, not a claim that unloaded entities physically moved, built or fought.
- Each discovered settlement now has its own persisted reserve ledger. Abstract caravans rebalance existing stock by population-weighted need; cargo is debited at dispatch, remains saved in transit for 1–7 in-game days according to distance, and is credited on arrival. Aggregate faction supply includes pending cargo, so shipments do not create or disappear resource units. Routes stay within one faction and dimension. Abstract reserve shipments remain distinct from player-authorised physical cargo. A physical shipment removes exact ItemStacks from one designated/registered source barrel, records the before/after inventory fingerprints, places the manifest in a persistent chest minecart, and deposits it into a designated/registered destination barrel only after the cart arrives. Bounded local A* uses naturally loaded safe terrain; no chunk is force-loaded. Dispatch and delivery use separate write-ahead journals, endpoint locks and conservative recovery. This is same-dimension/same-faction physical transport, not a world-scale route graph, bridge/rail network or cross-dimensional gateway system. The route avoids hopper blocks and validates the carried manifest fingerprint so external inventory mutation is flagged rather than credited as a complete delivery.
- Market inventory is allocated from faction resource reserves. The journal Market page shows current stock and dynamic prices, with server-validated one-item buy/sell actions; the Supply page offers bounded donations to a nearby settlement reserve. Daily production is influenced by the actual specialist occupations recorded in each settlement roster; stock transfers are bounded and shortages affect prosperity and tension. The prefab now has surveyed physical farms/workstations/storage and real barrel transfers. Players can explicitly register up to 16 additional loaded vanilla barrels per settlement with `/ancientbuilders stockpile register <x> <y> <z>`; the registering player or an operator can unregister. Every generated home has a local crafting surface. Fourteen occupation recipes consume their real ingredients and write vanilla outputs to a single barrel, with a per-Builder cooldown and daily cap; persisted production totals appear in the Infrastructure command and Supply journal. These physical items remain separate from abstract faction reserves and reserve-shipment ledgers; true cross-file reserve/container reconciliation and a world-scale route graph remain future work. Hopper/external container movement is detected by periodic audits but is never silently converted into abstract reserves.
- Rare 49×49 settlements with civic buildings, homes, farms, market stalls, perimeter walls and watchtowers. Up to eight persistent Builder residents can be materialized near a discovered settlement; faction population beyond that is represented in ledgers.
- Family ledgers support up to **five generations** and **twelve members per household**, with off-screen aging, needs/activity summaries, deterministic household gatherings, mentorship, shared work, disagreements/reconciliation, remembrance events and memorials. Events update bounded household histories, selected individual memories and family relationship records.
- Household migration has an abstract route schedule and a safe physical materialization path: a saved Builder transfers only when its source chunk loads naturally and the destination spawn chunk is already loaded. No chunk is force-loaded. Household members migrate separately as each entity returns; this is not full cross-dimension pathfinding or instant relocation of unloaded residents.
- Six ordered boss trials with combat profiles, attack patterns, threshold phases, arena accents, separate textures and six visibly distinct Java runtime guardian silhouettes/proportions.
- A 72-chapter campaign tracker with a 100-active-hour gate and persistent consequences. Seventy-two in-game narrative scenes offer 216 chapter decisions; 88 event-triggered optional side stories offer another 264 decisions. These are substantial authored story systems, not yet the complete 100+ hour cinematic story or fully tested branch coverage.
- Three RPG relics, research tracks, **thirteen unlockable active abilities with individual cooldowns**, diplomacy, claimable sites, restoration, rare realm events, player legacy, near-death rescue/refusal and social/weather/settlement quest hooks.
- Roster-driven visuals: 16 resident archetypes, twenty named-character skins, six boss/guardian textures, 16 profession-specific resident regalia silhouettes, Blockbench geometry, 78 editable animation clips across 26 animation files, activity-driven resident poses, a resource-backed Blockbench clip player for all twenty named figures and six guardians, synchronized boss attack animation timing, and a one-command SHA-256-verified asset generator. The render sampler reuses scratch vectors and avoids sorting already ordered keyframes per frame. Ordinary residents retain procedural occupation/activity animation; the named Builders and six guardians play their exported numeric Blockbench clips.
- A JSON adventure archive for selected player quest/ability/discovery/journal data. It does not transfer terrain or the entire Builder memory/relationship graph.

## Build the visual asset pipeline

```bash
python scripts/build_asset_pipeline.py
python scripts/build_asset_pipeline.py --validate-only
```

This regenerates all roster textures, Blockbench geometry and animation clips, writes a SHA-256 manifest for the generated outputs, and checks the geometry/animation references.

## Journal and dialogue controls

- **J** — open the Ancient Builders journal hub.
- **B** — open the Builder dialogue composer.

The J hub requests bounded, server-authoritative snapshots for Overview, Campaign, Quests, Bonds, Atlas, Discoveries, Factions, Families, Abilities, Equipment, Diplomacy, Research, Supply, Market, History, Legacy, Travel, Conversations, Side Stories and Milestones. It includes scrollable text, compact-width navigation, keyboard paging, high-contrast and larger-text modes, a discovered-information-only atlas, a relationship web and responsive decision buttons. Quest starts, campaign/story choices, supply donations and market trades are validated by the logical server. Chat commands remain available as a fallback.

## Useful commands

```text
/ancientbuilders status
/ancientbuilders campaign
/ancientbuilders story
/ancientbuilders choice <chapter 1-72> <option>
/ancientbuilders sidequests
/ancientbuilders sidechoice <story_id> <option>
/ancientbuilders quest list
/ancientbuilders quest start <id>
/ancientbuilders relationships
/ancientbuilders family
/ancientbuilders civilizations
/ancientbuilders research
/ancientbuilders legacy
/ancientbuilders supply
/ancientbuilders infrastructure
/ancientbuilders stockpile register <x> <y> <z>
/ancientbuilders stockpile unregister <x> <y> <z>
/ancientbuilders stockpile status
/ancientbuilders stockpile destinations
/ancientbuilders stockpile dispatch <destination_index> <item_id> <1-64>
/ancientbuilders stockpile cargo
/ancientbuilders stockpile journal
/ancientbuilders stockpile acknowledge <journal_id>
/ancientbuilders stockpile deposit <food|timber|stone|metal|arcane> <1-64>
/ancientbuilders stockpile withdraw <food|timber|stone|metal|arcane> <1-64>
/ancientbuilders autonomy
/ancientbuilders caravans
/ancientbuilders migration
/ancientbuilders trade
```

Other commands cover site claims/restoration, world events, observation, Builder journals, camps, missing residents, errands, language decoding, identity recognition, meetings, ability upgrades, archive import/export, voice testing and dialogue. Operator-level commands provide development spawning/testing.

## Economy and restoration

`/ancientbuilders trade` shows the current realm's market. Use `trade buy <item> [count]` and `trade sell <item> [count]`, paying with gold nuggets. Market stock is persistent; initial and daily restocks move units from the faction reserve into market stock. `/ancientbuilders supply` shows faction and settlement reserves. `/ancientbuilders infrastructure` shows surveyed physical farms, workstations, storage and the last complete barrel-stock observation. `/ancientbuilders stockpile status` shows the physical audit revision, completeness, stack/item totals and last audit tick. `/ancientbuilders stockpile journal` displays pending player/production recovery records and global SavedData capacity; `/ancientbuilders stockpile destinations` lists same-realm settlements, `/ancientbuilders stockpile dispatch <index> minecraft:iron_ingot 12` dispatches actual items from the nearest eligible source barrel in range, and `/ancientbuilders stockpile cargo` reports physical chest-minecart shipments; operators can acknowledge a reviewed record with `/ancientbuilders stockpile acknowledge <journal_id>`, which never changes inventory contents. Audits inspect loaded designated/registered barrels only; partial observations retain the previous complete snapshot. Stand within six blocks of one of the seven authored settlement barrels or one of its explicitly registered extra barrels to use `/ancientbuilders stockpile deposit food 16` or `/ancientbuilders stockpile withdraw food 8`; the service moves real matching items and does not silently convert physical stock into abstract reserve units. `/ancientbuilders autonomy` reports saved off-screen resident goals; ``/ancientbuilders caravans` reports abstract reserve routes; `/ancientbuilders stockpile cargo` reports actual physical item shipments. Near a discovered site, `/ancientbuilders claim` registers it for restoration; bring the documented materials and use `/ancientbuilders restore` to place a small pavilion without intentionally overwriting existing blocks.

## Voice setup

In `config/ancientbuilders-common.toml`, enable the voice option and select a supported system provider. Windows SAPI, macOS `say` or Linux `espeak-ng` can be used when installed. Speech remains local; without a supported engine the game is text-only.

## Known implementation boundaries

- The 72 main campaign scenes / 216 decisions and 88 optional side stories / 264 decisions are authored decision-driven components, but they do not yet constitute a fully authored 100+ hour branching narrative with every scene, line, cutscene and boss-specific arc.
- Off-screen family simulation is record-based. Physical migration waits for source entity chunks and destination spawn chunks to be naturally loaded; there is no autonomous physical walking across dimensions.
- The faction economy remains an abstract daily ledger connected to regional market transfers and delayed reserve shipments. A separate player-authorised physical cargo system now moves real items in chest minecarts between designated same-faction barrels in the same dimension; it uses endpoint journals and does not merge physical items into abstract reserve totals. Players can also move real items through designated settlement barrels; Grower Builders harvest/replant mature crops and Herbalists harvest/regrow ripe sweet-berry bushes. Worksite leases prevent active residents crowding one loaded work site. There is not yet a world-scale physical inventory graph among every producer building, worker, chest, cart and settlement; global rail/bridge routing, water travel and cross-dimensional gateways are unfinished.
- The six boss variants use one entity type and one runtime model class with distinct geometry silhouettes, texture atlases, proportions and procedural movement. Fully independent skeletal rigs and authored per-attack animation tracks remain future work.
- The generic Blockbench player supports the fixed numeric xyz keyframes generated by this pipeline. Molang expressions, Catmull-Rom keyframes, arbitrary custom channels and full skeletal retargeting are not supported; those require a richer animation runtime.
- The J-key journal now has 20 bounded server-synchronised sections, an interactive local atlas and relationship web, equipment and diplomacy snapshots, milestone tracking, compact navigation, keyboard paging, high-contrast/larger-text options, quest starts, campaign/story choices, settlement donations and market buy/sell actions. Remaining UI work is primarily controller-specific QA, narration/screen-reader evaluation, drag-and-drop inventory management and live layout testing on Minecraft clients.
- AI provider requests and memory logic are source-implemented but have not been live-tested provider by provider. The source includes topic-aware 12-record retrieval, per-Builder memory retention that protects durable categories from ordinary-note eviction, bounded continuity, per-provider exponential circuit breakers and secret-safe health diagnostics. Model-specific prompt behaviour, long-session recall, adversarial tests and TTS still need validation.
- Full Gradle compilation, client/server startup, worldgen placement, save/reload, performance, death/respawn and end-to-end campaign behaviour have **not** been verified in Minecraft.

## Build and verify

Requires a 64-bit JDK 21 and internet access to download Gradle 8.12.1 plus Minecraft/NeoForge dependencies.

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

Run source/resource checks without invoking Gradle:
```sh
SKIP_GRADLE_BUILD=1 ./scripts/release-check/release-check.sh
```

A syntax parse is not a Minecraft/NeoForge type-check. The authoring environment could not resolve the Gradle distribution hosts, so no installable JAR is included. Once a real build succeeds, the JAR should appear under `build/libs/`.

See `docs/PROJECT_STATUS.md`, `docs/ROUND_25_IMPLEMENTATION.md`, `docs/ROUND_7_IMPLEMENTATION.md`, `docs/ART_PIPELINE.md`, `docs/RELEASE_CHECKLIST.md` and `docs/PERFORMANCE_8GB.md` for implementation boundaries and verification instructions.


## 0.36.0 canon additions and limits

- **Indra:** registered as a very rare, invulnerable named figure with a three-stage questline. The first stage begins only when the player actually meets him; observing Airavata is a required early event. His hierarchy and dialogue guardrails are supplied to the dialogue system. He is not a normal boss and cannot be defeated.
- **Airavata:** separate persistent entity with a dedicated white, four-tusk flying-elephant model/texture. It follows its owning Indra, and only that exact Indra entity can ride it. It currently does not enter combat; invulnerability is not assumed because canon does not specify it.
- **Vajra:** registered as a one-stack divine item with a generated icon and creative-tab access for testing. It has no survival recipe, automatic quest reward or implemented powers; Indra's personal gifting decision and the exact abilities remain unresolved and are not invented here.
- **Final war:** unlocked only after all 72 campaign scenes, the 100-active-hour threshold and the final recorded choice. The player can choose Herobrine, Dreadlord, neutral, spy, observe or independent. The two named leaders become paired persistent combatants; the Dreadlord is scheduled to return seven in-game days after a tracked defeat. `/ancientbuilders war inspect herobrine|dreadlord` displays their saved command structure.
- **Military simulation:** each faction has nine divisions and twelve generated general identities with distinct roles, temperaments and specialities. Daily world-time updates change abstract troop strength, supplies, morale and general loyalty. This is a persistent strategic ledger, **not yet physical armies, fortress/stronghold construction, troop marching or a full territorial war simulator**.
- **Story Mode / Order:** Season 1 main-cast and all five Order members are registered, have individual dialogue profiles, generated character visuals and operator spawn keys. When Jesse appears, Petra, Olivia, Axel and Lukas spawn as separate persistent characters with saved Jesse-owner UUIDs and follow him; Reuben is a separate pig entity with the same owner/follow relationship. This milestone does not yet recreate the original Story Mode locations, scatter characters into biome-specific bases, implement Jesse's full expedition board or complete optional friendship/romance arcs.
- **Rigvedic figures:** Apām Napāt, Trita Āptya, Ahi Budhnya and the Ṛbhus are registered as invulnerable divine figures below Indra. Agni, Vāyu, Varuṇa and other excluded Devas are not added.

These are source-level implementations. Full Java/NeoForge type-checking, Minecraft launches, save/reload tests, AI acceptance and 8 GB target-PC profiling remain outstanding. The Builders' disappearance mystery remains unresolved.
