# Ancient Builders — context handoff

## Authoritative 0.36.0 status (31 December 2026)

- Current source milestone: **0.36.0**. The current source ZIP is `ancient-builders-mod-0.36.0.zip`; check `gradle.properties`, the in-game development string and `docs/PROJECT_STATUS.md` before assuming any number or build state.
- Content: **147 unique quests**, **72 main campaign scenes / 216 persistent decisions**, **88 event-triggered side stories / 264 choices**, 13 active abilities, 16 occupations and six guardian variants.
- Named cast: 20 canon-aligned figures (original four, Indra, Dreadlord, Story Mode Season 1's five principal adventurers, five Order members and four approved Rigvedic non-Deva figures). Jesse is not an Order member. Excluded major Devas are not registered.
- Indra/Airavata/Vajra: Indra is exceptionally rare, invulnerable and has a three-stage contact-led questline. Airavata is a separate persistent four-tusk white flying-elephant entity, follows its owner and permits only that exact Indra to ride; it is not made invulnerable because canon does not specify that. Vajra is a creative/testing item only; no power set, survival recipe or automatic gift is invented.
- Final war: gated behind all 72 campaign scenes, 100 active hours and the final choice. Player stances are Herobrine, Dreadlord, neutral, spy, observe and independent. Leaders are UUID-paired persistent combatants; a tracked Dreadlord defeat schedules his return after seven in-game days in the original defeat dimension.
- Military ledger: both factions have nine specialised divisions and twelve generated named general identities each. World-persistent daily simulation updates abstract troop totals, food/iron/coin supplies, morale and loyalty. `/ancientbuilders war inspect herobrine|dreadlord` displays the roster. These ledgers are not physical armies, fortresses, strongholds or a full territorial war simulation.
- Story Mode / Order: season 1 core cast and all five Order members have profile/visual entries; Petra, Olivia, Axel and Lukas spawn as separate persistent followers linked to Jesse by saved UUID and a dedicated follow goal; Reuben is a pig entity with the same follow relationship. Their original locations, separated biome-specific bases, autonomous expeditions, Jesse mission board, full character quests and relationship arcs remain unfinished.
- Physical economy/cargo: same-dimension/same-faction actual ItemStack transfer in persistent chest minecarts with bounded loaded-only A*, manifest fingerprints, endpoint locks and conservative before/after journals. No world-scale rail/bridge/water graph or cross-dimensional gateways; Minecraft's separate save domains are not made transaction-atomic.
- Validation: pure-Java regression, Java syntax parse, resource/assets validation and source integration guards pass. Syntax parsing is not a NeoForge type-check. Current tree has 168 Java sources; asset pipeline/manifest and integration guards validate named cast/Indra/Airavata/Vajra/final war wiring.
- Build gate: full Gradle/NeoForge build still unverified. The wrapper failed before compilation because DNS could not resolve `downloads.gradle.org` or `services.gradle.org`. No installable JAR, client/server launch, GameTest or 8 GB runtime profile is claimed.
- Estimated source-feature completion: approximately **95%** (subjective, not measured or runtime acceptance). Major remaining work: complete 100+ hour narrative; actual war fortresses/armies/territorial systems; Story Mode locations/bases/relationship quests; Indra's broader questline and user-defined Vajra powers; world-scale logistics; live AI/UI and runtime validation.


## Role and working rules
You are the technical co-developer of a Minecraft Java mod. Continue from the actual source project, not from assumptions in this document; inspect the ZIP/source tree first. Do not ask the user to repeat confirmed decisions. The latest authoritative canon is `docs/CANON_DECISIONS_v0.4.txt`; it supersedes older decision summaries wherever they differ. The user wants concise answers and quick, concrete development. No images. Do not claim a feature is finished unless source exists and available tests support the claim. Always report whether a full NeoForge build and in-game runtime have actually been verified. The user requested development, not just planning.

Work in coherent chunks: inspect source, implement, test, update README/changelog/status/handoff, package a ZIP. Keep secret narrative content out of all user-facing responses and this handoff. AI can suggest dialogue only; server-side game code validates every action. Do not promise background work.

## Round 25 implementation — 0.36.0

- Expanded the named-character roster to 20 canon-aligned figures and generated character visual resources/profile guidance. Jesse remains outside the Order; excluded Devas are absent.
- Added Indra's rare invulnerable encounter classification and three-stage questline, plus a dedicated persistent four-tusk Airavata entity/model/texture with an Indra-only passenger rule.
- Registered Vajra as a creative/testing item without inventing abilities, survival recipe or gifting logic.
- Connected the Herobrine–Dreadlord final war to the complete main-campaign gate; added six player stances, UUID-paired combatants, safe spawn retry, nearby leader reuse and seven-day Dreadlord return after a tracked defeat.
- Added both factions' nine divisions and twelve generated general identities, with daily abstract troop/supply/morale/loyalty updates and a faction-inspection command.
- Added Petra, Olivia, Axel and Lukas as separate persistent Jesse followers plus Reuben as a separate pig companion; their base locations and full relationship arcs remain unfinished.
- Remaining: real fortresses/strongholds, physical armies and war AI, Story Mode locations/bases/expeditions/relationship arcs, expanded Indra/attendants/Vajra gameplay, complete 100+ hour branching campaign and all runtime validation.

## Round 24 implementation — 0.35.0

- Fixed physical cargo source candidate selection to exclude the destination settlement and settlements of other factions before proximity ranking.
- Added `PhysicalCargoDestinationPolicy`: loaded endpoints that fit the complete manifest win; unloaded endpoints are preferred over loaded/full barrels; ambiguous/review-locked endpoints are excluded.
- Persisted a fingerprint of the chest-minecart manifest and validate it during transit and before delivery. External hopper/mod container mutation becomes `CARGO_REVIEW_REQUIRED` rather than a false full delivery.
- Ensure PREPARED delivery journals are recovered/classified before ordinary manifest validation after a crash during the handoff.
- Block direct player right-click interaction with source/destination barrels while unresolved cargo journals lock those endpoints. Hopper automation is not universally blocked; fingerprint audits detect its mutations.
- Marked hopper blocks as unsafe route surfaces to reduce chest-minecart cargo siphoning.
- Persisted/reused the physical cargo cart's bounded A* waypoint segment for up to 200 ticks; validate the actor/cursor match, next-cell adjacency and current loaded surface, then invalidate/replan if any check fails.
- Unified source and destination endpoint locks so ambiguous source debits and ambiguous delivery journals prevent that same barrel being used on either side of another shipment.
- Added pure-Java assertions for destination choice priority and cart manifest integrity; both shell and PowerShell runners compile the destination policy.
- Remaining: complete NeoForge build/runtime acceptance, world-scale route/rail/bridge graph, cross-dimensional gateways, atomic coordination with automation, and full 100+ hour narrative.

## Round 23 implementation — 0.34.0

- Added `PhysicalCargoCaravanService`: actual vanilla chest minecart cargo carrier with a persisted registry-aware ItemStack manifest, source debit verification, same-dimension/same-faction settlement destinations and natural-loaded-chunk-only terrain routing.
- Added all-or-nothing `PhysicalCargoManifestPlanner` and `PhysicalCargoShipmentPolicy` recovery/endpoint-lock rules, both compiled by Linux and Windows smoke runners.
- Dispatch and delivery each persist before/after fingerprints; source endpoint is locked while debit is ambiguous, destination endpoint is locked after ambiguous handoff. Mixed states never trigger automatic item creation/deletion.
- Added destination, dispatch and cargo-status commands; Supply journal now lists physical cargo separately from reserve shipments.
- Appended eight campaign scenes / 24 decisions and three cargo quests, for 72 scenes / 216 decisions and 144 quests total. Campaign migration schema 8 preserves previous arc history.
- Remaining: full NeoForge compile, in-game crash tests, world-scale rail/bridge routing, cross-dimensional gateways, cross-file atomicity and complete 100+ hour authored campaign.

## Round 22 implementation — 0.33.0

- Added `BoundedRecordCapacityPolicy` and changed `LivingSocietyData.put` to return whether a write was actually accepted. `canFitNewRecords`, `canPut`, `contains`, and capacity diagnostics support transaction preflight.
- Player stockpile transfers now persist a PREPARED record containing before/after fingerprints for the player and one barrel before applying the plan. Both-before becomes aborted, both-after becomes recovered-committed, and mixed/unknown states require operator review. `/ancientbuilders stockpile journal` exposes pending records and store capacity; `/ancientbuilders stockpile acknowledge <id>` never moves items.
- Resident production now reserves a PREPARED batch journal and idempotency marker before the barrel changes. On recovery, unchanged barrels abort; matching after-state barrels replay Builder progress and the settlement production counter; unknown states block further production. Old terminal journals and their idempotency markers prune as a pair.
- Critical stockpile transfers fail closed when the journal cannot be stored. Production preflights room for the journal, marker, Builder progress and settlement production ledger before ingredient consumption.
- Added terrain traversal costs to A*. Non-negative terrain costs are added to movement cost while the heuristic remains a lower bound.
- Offline checks pass for 148 Java syntax files, 79 JSON files, 32 PNG files and 71 generated visual outputs. The full Gradle build fails before compilation due official Gradle host DNS resolution.
- Explicitly unfinished: cross-file atomic/reconstructable transactions, physical cargo, world-scale routing/gateways, complete 100+ hour campaign and real Minecraft runtime acceptance.

## Historical milestone summaries

Older 0.31.0/0.30.0 implementation snapshots below are retained for chronology only. The authoritative current status and counts are the first section of this document and `docs/PROJECT_STATUS.md`. Do not use historical counts as the current implementation state.

## All 35 locked user decisions — do not ask again
1. Hybrid vanilla survival, RPG mechanics and deep exploration.
2. Ancient Builders roam independently and can be encountered freely; the player must meet the Builders in the mandatory final conclusion sequence.
3. Both AI-powered conversation and conventional prewritten/offline dialogue; selectable.
4. Highly individual personalities, motivations, opinions, knowledge, memories, emotions and independent daily lives.
5. Vanilla world generation plus extensive ancient structures, dynamic discoveries and events.
6. AI conversation supports chat, memory, world context and Builder-to-Builder interaction; all game effects remain server-authoritative.
7. Builders remember player help and harm.
8. Vanilla combat plus RPG abilities and challenging boss encounters.
9. Main, side, hidden and random quests.
10. `keepInventory=true`; respawn at exact death position and dimension. Death may affect relationships/reputation/quest progression but never inventory. Must test hazards, collisions, unloaded chunks and void-edge cases.
11. Single-player only.
12. No predefined player identity; player creates their own character.
13. Target playtime 100+ hours with substantial optional exploration.
14. Individual Builder memories plus shared historical records and evolving relationships.
15. Configurable multiple AI providers, local models and custom compatible endpoints; prefer free/low-cost but do not guarantee free quotas. Built-in provider choices must exclude OpenAI-hosted and Claude-hosted services. Gemini, OpenRouter, Cohere trial and custom/local endpoints are preferred candidates.
16. Minecraft chat plus custom RPG dialogue UI, configurable.
17. Assistant chooses Minecraft version.
18. Assistant chooses mod loader.
19. Minecraft-like appearance with individually distinctive characters.
20. Independent schedules, travel across dimensions, building, interactions and dynamic encounters.
21. English only.
22. World-specific persistent state plus separate adventure history; backups, export/import and recovery.
23. AI internet mode; offline prewritten dialogue; optional local-model fallback.
24. Simple and advanced configuration modes.
25. Optional configurable ambience, environmental audio, voice effects and TTS.
26. Builder population should be dynamically determined by the world.
27. Builders can die naturally, in combat and through world events.
28. Complex societies, families, rivalries, alliances and history.
29. Player's role should develop naturally from actions.
30. Overworld, Nether and End.
31. Simple and complex multi-stage puzzles/investigations.
32. 3–6 major bosses with unique mechanics/lore; puzzle-solving and adventure are as important as combat.
33. Optional AI TTS with configurable voices.
34. Multiple conclusions with consequences based on journey; every path still requires meeting the Ancient Builders.
35. Independent worlds with optional adventure-history export/import.

## Technical selection
- Minecraft Java 1.21.1
- NeoForge 21.1.268
- Java 21
- ModDevGradle 2.0.150
- Gradle 8.12.1 (lightweight bootstrap scripts; the ordinary wrapper JAR is not included)
- Mod ID: `ancientbuilders`
- Main package: `com.ancientbuilders`
- Historical milestone notes are retained for implementation history and are superseded by the authoritative 0.36.0 status above.


## Historical 0.14.0 status (superseded by the authoritative 0.36.0 status above)
- Current source tree: 94 Java files, Minecraft 1.21.1 / NeoForge 21.1.268 / Java 21.
- Generated civilization sites: 49×49 district plan, eight homes and up to eight persistent residents activated when the site is approached. Faction population totals above materialized residents remain abstract ledger values.
- Family records: bounded five generations and twelve members per household; descendants, age/lifespan, needs/activity, deaths and memorials persist. Unloaded family members advance in a ledger, not as physically simulated NPCs.
- Off-screen scheduler advances faction and family ledgers by in-game day. It does not run pathfinding, block interaction, combat or physical work for unloaded entities.
- Boss trials: six ordered per-player encounters, gated by exploration/research/social milestones; six variant attacks/tuning profiles, awakened/final phases, safe terrain arena pylons, combat/non-combat outcome tracking. All variants share one entity base/model/renderer.
- Main campaign: eight spoiler-neutral chapters, active time tracking, event/choice scoring, seven possible conclusions, faction consequences, keepsake and final Builder gathering. The 100-hour gate is real progress tracking, but the fully authored 100+ hour narrative, cinematic scenes and exhaustive branch graph are not complete. Do not reveal story content.
- Validation performed: standalone model smoke tests, syntax parsing for 94 Java sources, 37 JSON resources, 16 PNG textures and selected registration guards. A syntax parse is not a type-check.
- Full Gradle/NeoForge compilation, client/server launch and Minecraft in-world testing remain unverified because Gradle bootstrap host DNS failed in the authoring environment. No installable JAR is verified.
- Corrected Minecraft `Heightmap` imports in the 0.14 source and made the campaign legacy summary durable/idempotent.

## Source tree / important systems
Current authoring root is the v0.36.0 source tree; always inspect the newest source package rather than older milestone paths.

- `AncientBuilders.java`: mod entry point and deferred registers.
- `ai/`: provider-neutral HTTP chat gateway, Gemini/OpenRouter/Cohere/custom-compatible adapters, fallback, offline dialogue and local OS TTS playback.
- `archive/AdventureArchiveService.java`: versioned adventure JSON export/import, safe file handling, data bounds and monotonic merge.
- `boss/`: six registered encounter entity IDs, combat profiles, attributes, events and spawn command.
- `client/`: B key persistent dialogue composer, J key server-synchronised journal screen, Builder and boss renderers.
- `command/`: `/ancientbuilders` commands for status, dialogue, quests, discoveries, abilities, archives, voice test and test spawning.
- `config/`: common AI, gameplay, survival and voice config.
- `data/` and `data/model/`: SavedData records for Builder profiles, individual memories, relationships, discoveries, journal and death snapshots.
- `dialogue/`: Builder greeting/chat service, per-player conversation history, memory importance classification, topic-aware retrieval and priority-aware storage retention.
- `entity/`: Builder entity registration, goals, rare spawn placement, work/travel/rest/social behaviours.
- `event/`: server/client lifecycle and interaction hooks, deaths/respawn, damage and dimension/quest events.
- `progression/`: persistent ability points, unlocks and cooldowns.
- `puzzle/`: reusable rune sequence, rune blocks, saved progress and discovery completion.
- `quest/`: data definitions/catalog, event objectives, 60 event-triggered optional story chains and persistent quest progression (116 quest definitions).
- `simulation/`: deterministic identity/personality, needs, occupation, activities and Builder routine.
- `worldgen/`: small procedural ancient ruin features and dimension-themed block/feature setup.
- `scripts/generate_textures.py`: deterministic generation of 4 Builder and 6 boss 64x64 RGBA texture variants.

## Implemented in source 0.7.0 (not all runtime-verified)
- Persistent world SavedData for Builder profile records, memories, relationships, deaths, journal and discoveries; separate quest, puzzle and ability SavedData.
- Startup `keepInventory` enforcement configurable to true by default; death snapshot and exact dimension/position/rotation respawn hook. **Not tested in Minecraft runtime**, especially unsafe/void coordinates.
- AI gateway with Gemini, OpenRouter, Cohere and custom compatible/local endpoints; environment-variable key/model/endpoint overrides, configurable fallbacks and offline fallback. AI disabled by default. No built-in OpenAI or Claude providers.
- Persistent Builder entity with UUID-derived identity/personality, four generated skin variants, needs, occupation, age/lifespan, household/home metadata, worksite goal, deterministic local exploration/travel and socialization goals. Simulation remains local and shallow; no actual household economy/construction.
- Builder greeting on interaction, `/ancientbuilders talk <message>` and B-key custom dialogue composer. Server checks proximity/cooldown. Sneak + emerald/gold ingot offers a gift to raise affinity/trust; AI replies become bounded individual Builder memories. UI is a composer, not a full conversation transcript/history interface.
- Optional local system TTS: Windows PowerShell/SAPI, macOS `say`, Linux `espeak-ng`; disabled by default, configured in voice config/environment. It does not use AI voice synthesis; requires a local OS voice/audio device.
- Rare spawn modifiers and small procedural ruin feature placements for Overworld, Nether and End; discovery blocks/inscriptions and persistent two-stage rune puzzle.
- Eight linear starter quest chains with persistent per-player progress and event triggers. No hidden/branching campaign tree or long narrative yet.
- Three persistent abilities with unlocks/cooldowns; vanilla XP/RPG reward plumbing.
- Six boss entity registrations/profiles/texture variants. They share a base class and core behaviours; not six bespoke boss campaigns, rigs, or full unique mechanics yet.
- Four additional named Ancient Builders are implemented as `SpecialBuilderCharacter` profiles on the existing `BuilderEntity`; all procedural Builder generation remains intact. `Herobrine` resolves to GOOD/HOSTILE from conduct thresholds, otherwise a deterministic player-UUID + world-seed choice; `Notch` is always DIVINE/benevolent and invulnerable; `Entity 303` resolves GOOD/HOSTILE/NEUTRAL from conduct and neutral dialogue can give deliberately bad advice as words only; `Pre-Herobrine` is always GOOD and becomes eligible after Herobrine has been encountered or conduct reaches +24. Special alignments and encounter flags are world-saved per player. Random encounter rolls occur every 600 player ticks with low independent chances. Four special 64x64 textures are included. See `docs/SPECIAL_BUILDERS.md`.
- Special-figure testing commands: `/ancientbuilders special_status`; permission level 2 `/ancientbuilders spawn_special <herobrine|notch|entity_303|pre_herobrine>`. Test spawn bypasses normal chance/Pre eligibility; normal encounters do not.
- Adventure archive commands:
  - `/ancientbuilders archive export`
  - `/ancientbuilders archive list`
  - `/ancientbuilders archive import <filename>`
  - Archive stored under `<world root>/ancientbuilders_adventures`.
  - Imports bounded/schema-checked JSON and merges known quest progress, known ability unlocks/points, discoveries and journal. It does not transfer terrain, Builder entities, memories, relationship graph, or cooldowns. It is not a full backup/restore system.
- `/ancientbuilders voice test` queues a local OS voice test when enabled.
- Archive discovery merge uses a composite location key and bounded record collections. Imported records don't downgrade more advanced local progress.

## Controls / commands in source
- Press **B** to open the dialogue composer. Press **J** to open the journal/navigation hub. Enter sends in the dialogue composer; Escape closes.
- `/ancientbuilders status`
- `/ancientbuilders quest list`
- `/ancientbuilders quest start <id>`
- `/ancientbuilders discover <key>`
- `/ancientbuilders ability list`
- `/ancientbuilders ability unlock <id>`
- `/ancientbuilders ability cast <id>`
- `/ancientbuilders talk <message>`
- `/ancientbuilders archive export|list|import <filename>`
- `/ancientbuilders voice test`
- Permission level 2: `/ancientbuilders spawn_test_builder`, `/ancientbuilders spawn_boss <1-6>`, `/ancientbuilders spawn_special <character>`, `/ancientbuilders ai-test <message>`.
- `/ancientbuilders special_status` shows per-world named-figure encounter flags and conduct score.

## Verification state / must be honest
- Pure Java smoke tests: `./scripts/model-record-smoke-test/run.sh`; current expected pass coverage: data records, Builder identity/personality/needs/routines, rune sequence, quest catalog, six boss profiles, named-figure alignment rules, offline dialogue tone, deterministic off-screen resident decisions, caravan transfer conservation and travel-time bounds.
- Windows test runner: `powershell -ExecutionPolicy Bypass -File .\scripts\model-record-smoke-test\run.ps1`.
- JSON resource parsing and 64x64 texture validation can be run using Python/Pillow; `scripts/generate_textures.py` regenerates textures.
- Java 21 available in prior authoring environment.
- Full `./gradlew build --no-daemon` **has not been verified**: the bootstrap previously failed with `curl: (6) Could not resolve host: services.gradle.org`. No NeoForge compilation, client/server launch, GameTest or Minecraft in-world testing has been completed. There is no verified installable JAR. Retest when network can reach Gradle/Maven repositories; do not claim success unless logs prove it.

## Major remaining work (keep this internal; do not pretend complete)
1. **Build validation:** run a real Gradle/NeoForge type-check with JDK 21 and network access, resolve API/registry/resource errors, then launch client and dedicated server.
2. **Autonomous civilization:** complete off-screen independent NPC decision-making, route/path planning, physical cross-dimension movement, household continuity, and physical producer/storage/transport logistics. Current ledgers are bounded abstractions, not a fully simulated economy.
3. **Narrative:** author the complete 100+ hour branching quest and dialogue experience; expand the war ledger into physical fortresses, troops, generals, territorial conflict and infiltration. Seventy-two chapter scenes, 88 optional side stories and 147 quest definitions are frameworks/content milestones, not the finished 100+ hour story. Keep spoilers private.
4. **UI:** finish the remaining 20-section journal acceptance with controller-specific QA, narration/screen-reader evaluation, drag-and-drop equipment management and in-game resize testing; the graph, atlas and equipment/diplomacy snapshots are implemented in source.
5. **Visual/audio:** the generated clips now play on twenty named Builder rigs and six guardian rigs. Remaining work is richer transitions/retargeting, bespoke animation polish, in-game UV/lighting/resource-reload/render-distance QA, settlement prop integration, soundscape and TTS acceptance.
6. **AI:** live-test Gemini, Cohere, OpenRouter and custom/local endpoints; evaluate memory recall, long sessions, prompt injection, rate limits, timeout/retry and offline fallback; verify TTS. Free quotas must not be assumed.
7. **Named-cast content:** build the separate Story Mode/Order bases, location recreations, Jesse mission board and character relationship arcs; expand Indra and Airavata beyond the current foundation, keeping Vajra powers user-defined.
8. **Boss encounters:** further differentiate arena mechanics, phases, noncombat branches, balancing and visual storytelling; test all six variants in-game.
9. **Persistence and survival:** test schema upgrades, backup/recovery, world export/import limitations, family migration, exact death/respawn and `keepInventory` across dimensions and edge cases.
10. **Performance/release:** profile real tick time, CPU/RAM, SavedData growth, entity caps, chunk load/unload and AI request budgets on the user's 8 GB PC. Produce an installable JAR only after successful build and acceptance tests.
11. **Narrative secrecy:** do not include plot spoilers, hidden identities, locations, quest solutions or endings in user-facing responses or public development notes.

## Provider cost note
Free tiers/models can change availability and quotas. Treat free options as optional; preserve robust offline dialogue and local-model support. Never hardcode secrets or log API keys. Provider APIs and model identifiers should be checked against current provider documentation when changing them.

## Immediate next developer steps (do not ask user to choose)
1. Continue from the latest 0.36.0 source package and read `docs/CANON_DECISIONS_v0.4.txt` before changing any special-character rules.
2. On a network-enabled JDK 21 machine, run `gradlew.bat clean build`; fix every type/API/resource error, then launch and test client/server and all dimensions.
3. Prioritise the full 100+ hour branching campaign, Dreadlord fortress/Herobrine strongholds, physical armies/twelve generals, siege/infiltration/territory systems and Atlas intelligence.
4. Recreate Story Mode/Order canonical locations and distant biome-specific bases; implement Jesse's expedition board and the group's autonomous lives/relationship arcs.
5. Expand Indra's personal questline, attendants and blessings; ask the user before inventing Vajra abilities or gifting conditions.
6. Extend civilisation logistics to world-scale rail/bridge/water routes and gateways; preserve conservative transaction recovery.
7. Complete live AI-provider, memory-recall, prompt-safety, failover and TTS testing; continue visual polish and in-game inspections.
8. Update docs, run offline release checks, package the exact source tree and report verification honestly.
9. Keep the 8 GB performance profile and do not combine Sodium with Embeddium/Rubidium. Never claim a playable release without a successful Gradle build and in-game QA.

## 0.8.0 implementation additions (historical source milestone; runtime unverified)

The user requested 29 specific living-society behaviours. The detailed mapping is in `docs/SOCIETY_FEATURES.md`. The new `society/` package is the bounded persisted ledger and event service. Do not describe the systems as fully autonomous or release-ready; several are deliberately prototypes.

Implemented/prototype behaviours:
- Builder camps form around groups, gain growth, receive campfire/fence markers, can be supplied, have simple defence targeting, and are marked abandoned after inactivity. Temporary campfire/fence blocks are removed only if still matching those blocks. Growth milestones add chiseled-stone wall carvings.
- Daily personal journal entries reflect mood/activity; sneaking empty-hand or `/ancientbuilders journal` can read them. Some scholars can create coded notes intended for another Builder.
- Household IDs group nearby residents. Relationship types include partner/spouse, sibling/friend, parent/child, grandparent-like, mentor/apprentice, ally and rival. Mentorship records expire after 14 in-game days. This is not yet a full named family tree or generation simulator.
- Player support can sour relations with nearby rivals. Small reputation rumours spread slowly through loaded social groups. Player visits to both members advance long-distance rivalries.
- Rare errands can request delivery of a message/warning or bread to a Builder profile, including a target recorded in a different dimension. The target still must be encountered/loaded to complete; this is not cross-dimension NPC navigation.
- Signature projects progress over world-days and can receive planks/iron and paper-based design ideas. Small signature block arrangements are placed only in safe air positions.
- Rare ambient particles/chimes are linked to Builder identity/personality. This is not yet a real weather-control system or custom soundtrack.
- Relationship thresholds can reveal persistent hidden trails; temporary marks appear and nearby Builders remember them.
- Memory anchors reveal the latest nearby Builder memory without AI, increase private-language progress, and significant fragments may place a soul lantern above the anchor if the space is air.
- Rare near-death intervention can cancel an otherwise lethal hit once per in-game day when a trusted non-hostile Builder is nearby. It is probability/relationship-driven, not guaranteed.
- Player silent observation uses `/ancientbuilders observe` and needs 120 ticks of line of sight. Builders occasionally record observations of the player; these may appear in future dialogue context.
- Boss resolution paths include combat victory, a completed ancient-puzzle discovery in the current dimension, Builder relationship, private language or an amethyst offering. Outcomes are persisted per player/variant. Six boss registrations still share a common base and need bespoke combat/arenas.
- Rare missing Builder leads hide a Builder for two in-game days; `/ancientbuilders missing` shows the last known position clue. Entity/chunk unloaded simulation is not advanced in the background.
- Builders can argue and exchange small gifts; groups of four or more can hold meetings and the player can use `/ancientbuilders meeting spy|join`. Separate servant/commander entity types are not implemented.
- Neutral Entity 303 may plant questionable advice. If the actual dialogue response contains an identified questionable-action phrase, it creates a pending offer. `/ancientbuilders idea accept|ignore` records the player's declared response and social/conduct change. It never automates block-breaking, harming or other destructive actions.
- Pre-Herobrine can warn when a hostile special Builder is currently loaded within a bounded nearby area; unloaded/distant threats are not found.
- Paper story notes can be placed in a chest after a Builder has memories of observing the player; wording is currently templated, not a fully authored dynamic story system.
- Dimension trauma biases routine choice toward rest in that dimension, but no cross-dimension pathfinding exists yet, so cannot enforce true dimension-entry refusal.
- `/ancientbuilders identify` reveals a Builder label/occupation/activity.

## 0.8.0 source files to inspect
- `society/LivingSocietyData.java`, `LivingSocietyService.java`, `SocietyKeys.java`, `SocietyRules.java`, `SocietyTuning.java`, `BuilderMemoryAnchorBlock.java`.
- `event/BuilderInteractionEvents.java`: gifts, materials/project ideas, boss approaches, Builder harm, near-death rescue.
- `dialogue/BuilderDialogueService.java`: per-Builder context/memory, Pre-Herobrine warning and Entity 303 idea signal.
- `command/BuilderCommands.java`: observation, journals, camps, missing, errands, language, decode, identify, meetings and idea choice commands.
- `docs/SOCIETY_FEATURES.md`: exact 29-item implemented/prototype/partial tracker.

Commands added/available:
- `/ancientbuilders observe`
- `/ancientbuilders journal`
- `/ancientbuilders camps`
- `/ancientbuilders missing`
- `/ancientbuilders errands`
- `/ancientbuilders language`
- `/ancientbuilders decode`
- `/ancientbuilders identify`
- `/ancientbuilders meeting join` and `/ancientbuilders meeting spy`
- `/ancientbuilders idea accept` and `/ancientbuilders idea ignore`

## Current next steps
1. Continue from the 0.36.0 source ZIP and `docs/PROJECT_STATUS.md`; read `docs/CANON_DECISIONS_v0.4.txt` first.
2. Secure a network-enabled build environment, run Gradle/NeoForge type-check, then client/server/GameTests and save/reload acceptance.
3. Complete the 100+ hour branching campaign, physical faction armies/fortresses, Story Mode/Order locations and bases, Jesse's expeditions, and Indra's broader questline.
4. Preserve the user's unresolved Vajra ability/gifting decisions; do not invent powers.
5. Finish world-scale logistics, AI-provider and UI/accessibility acceptance, and 8 GB target-PC profiling.
6. Update the exact source/docs, run tests, package and report actual build/runtime verification honestly.
7. Do not include plot spoilers or story clues in docs or outputs.


## New in source 0.10.1 — 8 GB performance profile
- Added `BuilderSimulationBudget`, a pure-Java deterministic UUID-phase scheduler.
- `lowMemoryProfile=true` is the default: routine updates every 40 ticks, society updates every 2,400 ticks, directory writes every 400 ticks; normal profile remains 20/1,200/200.
- Builder social candidate consideration capped by `maxSocialScanResults` (default 8); ambient effects can be disabled.
- Optimized household assignment to query the local Builder list once and count household sizes, rather than re-query the world for every candidate.
- Gradle daemon set to 2 GB and non-parallel for the user's 8 GB PC.
- Added `docs/PERFORMANCE_8GB.md`, `optional-client-mods/README.md`, and `client-performance/install-performance-mods.ps1`. The installer downloads these exact Modrinth releases at execution time, checks SHA-512 when available, and writes to the selected profile's mods folder: Sodium 0.8.15 (version id `npJ9iftz`), ModernFix 5.29.1 (version id `ujMe59ec`), FerriteCore 7.0.3 (version id `x7kQWVju`), ImmediatelyFast 1.6.15 (version id `EJzmEPZV`). No third-party JAR was bundled because outbound DNS was blocked in the authoring environment. Never combine Sodium with Embeddium or Rubidium.
- Smoke tests updated to cover scheduler phases and pass on the current authoring environment.
- `gradle.properties`: `-Xmx2G`, Gradle parallel execution disabled.
- Full NeoForge compile/runtime verification still pending due distribution host DNS failure.


## 0.10.1 release-candidate work completed
- Added a pinned official Gradle 8.12.1 SHA-256 and checksum-verified two-host bootstrap on POSIX and Windows.
- Removed the `temperature` option from the Gemini 3.8 Flash request JSON. Google documentation now states this parameter should be omitted for Gemini 3.8 Flash.
- Strengthened the optional Windows Modrinth installer: exact version metadata, hash checks, no Sodium+Embeddium/Rubidium conflict, temp download before install.
- Added local release-check scripts for JDK syntax parsing, smoke tests, resource JSON/PNG checks and full Gradle build.
- Environment still cannot resolve Gradle distribution hosts, so no full NeoForge compile or runtime test has happened. Do not label an installable mod JAR verified.


## 0.10.1 compatibility audit update
- Current source milestone is 0.10.1.
- Fixed both `ModEntityTypes` and `ModBossEntities`: `EntityType.Builder.build` in Minecraft 1.21.1 takes a string ID, not a `ResourceKey`. Regular Builder registration now calls `.build("ancientbuilders:ancient_builder")`; boss registrations call `.build(AncientBuilders.MOD_ID + ":" + path)`.
- Re-ran `scripts/release-check/release-check.sh`: standalone model tests pass; Java parser passes all 79 compilation units; 27 JSON resources and 16 texture headers validate. Gradle bootstrap tried both official hosts, but DNS resolution failed for each, so compilation/runtime remain unverified.
- Useful API references: Minecraft 1.21.1 EntityType.Builder Javadocs show `build(String)`: https://mappings.dev/1.21.1/net/minecraft/world/entity/EntityType%24Builder.html and NeoForge 1.21.1 docs: https://lexxie.dev/neoforge/1.21.1/net/minecraft/world/entity/EntityType.Builder.html.
- Next hard release gate: run `gradlew.bat build` with Java 21 and network on Windows, resolve true compiler diagnostics, then launch runClient and test save/respawn/AI/entity render/low-memory stability. Do not label as finished/playable until verified.


## New in source 0.11.0 — systems expansion
- Added quest milestone types and chains for camp stewardship, observation, memory anchors, private-language learning, coded notes, errands, Builder gatherings, non-combat boss resolution and three-realm archaeology.
- Connected corresponding society/interaction events to server-side quest progression.
- Added relevance-ranked long-term Builder memory selection and included a small recent world-journal/active-objective context in AI dialogue prompts.
- Herobrine and Entity 303 alignments now refresh as conduct changes until their first encounter; the result then remains saved.
- Ancient ruin placement now selects from four procedural layouts, one with a rotated asymmetrical approach.
- No story identities, hidden plot, quest answers, locations or ending details were added to player-facing documentation.
- This is still a source-only milestone. Full NeoForge compilation, client launch, save/reload and in-game feature acceptance remain mandatory.


## Round 16 update — 0.28.0
- Added empty, persisted-UUID minecart route markers for same-dimension reserve shipments. Entity join/reload validation rejects stale/duplicate copies; delivery and reserve withdrawal clean up loaded actors.
- Route markers follow saved time progress in a straight line, use terrain height only after a naturally loaded chunk check, and carry no items. No chunk force-loading, pathfinding, rail routing or cross-dimension travel is claimed.
- Non-producer occupations now perform visible, non-destructive station-work cycles and can emit one witnessed work-order event per Builder/job/day; this is not item production.
- Supply journal and `/ancientbuilders caravans` show percentage progress and remaining in-game days.
- Catalogue now has 114 quests. Offline parser covers 135 Java source files; 79 JSON, 32 textures and 71 manifest outputs validate. Full Gradle build/runtime remain unverified due Gradle host DNS failure.


## Round 14 update — 0.26.0
- Physical settlement surveys inspect the authored farm plots, workstations and designated prefab barrels only when the relevant chunks are already loaded.
- A saved survey refreshes every three in-game days; incomplete surveys retry after 200 server ticks and do not classify unloaded chunks as empty.
- Surveyed site quality adjusts daily faction resource production using bounded integer factors. Physical barrel contents are displayed separately and are not automatically moved into abstract reserves.
- Added `/ancientbuilders infrastructure`, Supply journal observations and pure-Java policy tests.
- Full Gradle/NeoForge build and client/server/GameTest acceptance remain unverified because the build environment previously could not resolve the Gradle distribution hosts.


- Added deterministic saved caravan route incidents with bounded delay/recovery, no cargo destruction, no force-loading, and UI route status.
- Added regression tests for deterministic incident planning, maximum delays and recovery/continuation.
- Full NeoForge build/runtime gate remains outstanding; see docs/REMAINING_WORK.md.


## Round 17 update — 0.29.0
- Added explicit player registration/removal of up to 16 extra vanilla-barrel stockpiles per settlement, with registry-triggered survey invalidation and stale physical-stock handling.
- All eight generated homes now include a separate crafting table; the shared infrastructure layout and survey include all eight positions. This makes occupation work search local and bounded.
- Added ten input-consuming/output-producing vanilla recipe mappings for resident jobs, with one-barrel transaction planning, post-input output-capacity calculation, first-batch eligibility, monotonic cooldown checks and a six-batch/day Builder limit. Stoneworkers craft four stone into four stone bricks at their local crafting table.
- Expanded the catalogue to 116 quests, the campaign to 36 scenes / 108 decisions and optional content to 60 stories / 180 choices.
- Offline checks: pure-Java regression passed, 138 Java syntax files parsed, 79 JSON / 32 PNG validated, and 71 asset outputs verified. Full Gradle/NeoForge compilation and Minecraft runtime remain unverified due Gradle host DNS resolution failure.


## Round 19 update — 0.31.0
- Added deterministic, bounded physical stockpile snapshots with fingerprint/revision tracking and order-independent aggregation.
- Added a 200-server-tick round-robin audit that scans only naturally loaded registered/designated barrels; incomplete observations retain previous complete values and are marked stale.
- Added loaded-only cleanup of broken/replaced registered barrels, a block-break hook, `/ancientbuilders stockpile status`, witnessed stockpile-change quest/story progression and restart-safe server tick scheduling.
- Increased resident vanilla production recipes from ten to fourteen; added Scout, Scholar, Envoy and Trader recipes and corrected Weaver to the vanilla 2-wool/3-carpet output.
- Expanded the campaign to 44 scenes / 132 decisions, optional content to 68 stories / 204 choices and quests to 120; campaign migration is schema 5.
- Pure-Java regression suite, 140-file Java syntax parse, 79 JSON, 32 PNG and 71 generated visual outputs pass. Full NeoForge build/runtime remain unverified.


## Round 20 implementation — 0.31.0 continuation

- Physical caravan route execution now uses every adjacent A* waypoint and successive local segments for distant target positions. It no longer repositions an already-loaded cart directly to a distant route point.
- Reuses route plans only while fresh and within target-drift bounds; blocked routes use retry cooldowns; changed/unloaded waypoints trigger replanning against naturally loaded terrain.
- Waits when a saved actor belongs to an unloaded chunk. Once that chunk is naturally loaded, the old entity is resolved; if genuinely missing, a replacement is created from the last recorded position and continues the route.
- Successful player stockpile transfers refresh the same canonical resource totals/fingerprint/revision record used by periodic audits.
- Added tests for 100×50-block multi-segment progression, monotonic bounded segments, unloaded-actor wait/recovery policy and route-plan reuse/retry.


## Round 21 implementation — 0.32.0
- Caravan route safety: `CaravanTerrainSafetyPolicy` rejects known hazards (fire, soul fire, cactus, berry bushes, wither roses, magma, campfires, powder snow, pointed dripstone). It is used by `PhysicalCaravanService.findSafeSurfaceAt` and has pure-Java regression coverage; this is not an exhaustive hazard registry for modded blocks.

- Fixed caravan path execution to follow adjacent A* waypoints; distant target positions are approached via successive bounded local segments rather than a loaded-cart teleport.
- Added bounded route reuse/expiry, target drift invalidation, blocked-path retry cooldowns and terrain revalidation. Saved marker entities in unloaded chunks are allowed to load before a replacement can be spawned.
- Unified scheduled stockpile audits and post-transfer refreshes through one complete-snapshot fingerprint/revision writer.
- Regression coverage includes 100×50-block local-segment progression, monotonic movement, adjacent waypoint continuity, unloaded-actor deferral and snapshot integration.
- Current counts remain 141 quests, 64 scenes / 192 decisions, 88 optional stories / 264 choices and 14 production recipes. Offline checks pass; Gradle bootstrap still fails before compilation due DNS resolution of the official distribution hosts.
