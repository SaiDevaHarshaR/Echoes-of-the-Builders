# Technical roadmap — 0.36.0

## Current milestone focus

- 0.36.0 added the v0.4 named cast, Indra/Airavata/Vajra source foundation, campaign-gated Herobrine–Dreadlord conflict and persistent faction ledgers.
- Next war gate: turn nine-division/ten-general abstract ledgers into physical fortresses/strongholds, autonomous generals, army movement, sieges, infiltration and strategic intelligence.
- Story Mode gate: create the separate biome-based homes, recreate canonical locations, implement Jesse's expeditions and character relationship arcs.
- Indra gate: deepen the individual questline, attendants, domains, blessings and Airavata behaviour; wait for user-defined Vajra powers/gifting rules.
- Economy gate: coordinate physical endpoint reservations with vanilla hoppers/other mods, extend local routing into rail/bridge/water graphs and add gateways.
- Narrative gate: move beyond the 72-scene authored spine toward the complete 100+ hour branching experience and bespoke boss arcs.
- Release gate: obtain a working Gradle distribution/network, compile against NeoForge 21.1.268, launch client/server, run GameTests and profile the 8 GB target system.

## Completed source milestones

- [x] Persistent Builder identity, personality, relationships, memory, routines, households and off-screen autonomy.
- [x] Six guardian variants, trial arenas, progression abilities, discoveries and multi-stage puzzles.
- [x] Twenty-section journal with atlas, relationship view, supply/market snapshots and server-validated decisions; Supply now reports physical cargo transfers separately from abstract reserves.
- [x] AI provider framework, offline dialogue, bounded requests, circuit breakers and durable memory retention.
- [x] Physical settlement surveys, registered stockpiles, real resident harvest/regrowth and fourteen input-consuming production recipes.
- [x] Periodic stockpile observations with stale-on-partial handling, break/replacement cleanup, restart-safe scheduling and shared snapshot revision/fingerprint writes after player transfers.
- [x] Single-barrel player transfer planning with PREPARED before/after fingerprints and conservative reconnect classification; mixed states require operator review, and the operation cancels if its journal cannot be persisted.
- [x] Resident production batches use a pre-reserved journal and idempotency marker; SavedData capacity is checked before recipe ingredients are consumed.
- [x] Terrain-weighted local caravan A* applies non-negative surface costs while retaining the lower-bound heuristic and adjacent waypoint movement.
- [x] Persistent abstract reserve shipments, route incidents, visible empty markers and bounded loaded-area route execution.
- [x] Player-authorised physical cargo shipments: source barrels debit exact ItemStacks, persistent chest minecarts carry the manifest, and destination barrels receive it only after a full verified handoff.
- [x] Dispatch/delivery write-ahead journals, source/destination locks for ambiguous transfers, all-or-nothing manifest extraction, cargo commands and journal visibility.
- [x] Seventy-two main campaign scenes / 216 decisions, 88 side stories / 264 choices and 147 quests, including physical cargo delivery and Indra quest progression.

## Next engineering priorities

1. Expand the war ledger into real Dreadlord fortresses/Herobrine strongholds, physical troops, general AI, siege/infiltration and autonomous outcomes.
2. Recreate Story Mode/Order locations and bases; add Jesse expeditions, character autonomy and individual relationship arcs.
3. Expand route handling into a world-scale graph with rails, bridges, terrain/obstruction semantics, route ownership and gateway rules; support cross-dimensional cargo without force-loading.
4. Exercise and harden physical cargo through real Minecraft interruption tests: actor save/reload, forced removal, source/destination edits, hopper interaction, capacity changes and crash points around both journals.
5. Design a bounded, auditable bridge between physical containers and abstract reserve ledgers, with no double counting; separate Minecraft save domains still prevent a true atomic cross-file commit.
6. Complete more physical occupation tasks and social/exploration actions, including 30/100/500-day stability evaluation.
7. Expand the 72-scene campaign into the complete 100+ hour branching narrative, with bespoke boss arcs and path testing.
8. Complete live AI/provider, UI/accessibility and model/animation acceptance.
9. Obtain a successful NeoForge build, launch client/server, run GameTests and profile on the 8 GB target PC.

## Release rule

Do not mark the project playable or claim a release JAR until the exact packaged source completes Gradle/NeoForge compilation and the client/server acceptance checklist. Syntax parsing and offline regression checks are useful but are not substitutes.
