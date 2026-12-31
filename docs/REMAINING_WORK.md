# Remaining work — 0.36.0

This checklist separates implemented source features from actual Minecraft runtime acceptance. A physical cargo shipment is considered implemented only for the same-dimension/same-faction chest-minecart flow described below; do not overstate it as a complete railway or cross-dimensional logistics simulation.

## 0.36.0 additions now present in source

- [x] Expand the special named roster to 20 canon-aligned figures; keep Jesse separate from the five Order members and exclude forbidden Devas.
- [x] Register Indra as an exceptionally rare, invulnerable figure; add three quest stages triggered by actual contact and Airavata observation.
- [x] Add the persistent four-tusk Airavata entity, dedicated model/texture, Indra-only passenger rule and owner-following hover behaviour.
- [x] Register the Vajra item/model/creative-tab entry without inventing powers, a survival recipe or automatic gifting.
- [x] Gate the final Herobrine–Dreadlord conflict behind all 72 campaign scenes, 100 active hours and the final choice; add six player stances and a seven-day Dreadlord return timer.
- [x] Add nine abstract divisions and twelve generated general profiles per faction; persist troop counts, food/iron/coin supplies, morale and loyalty with daily world-time updates.
- [x] Add Jesse's separate Reuben pig entity with saved owner UUID and a follow goal.
- [ ] Build the actual Dreadlord fortress/kingdom and Herobrine hidden strongholds, with physical troops, generals, army command AI, territorial movement and siege battles.
- [ ] Complete the twelve generals as in-world characters with autonomous relationships, rivalries, loyalties, unique dialogue and personal questlines.
- [ ] Implement the full war strategy layer: smaller resource/territory wars, recruitment from settlements, army logistics, player ranks, disguise/infiltration, sabotage, diplomacy, Atlas intelligence and independent outcomes.
- [ ] Recreate Story Mode locations and build each Story Mode / Order member's distant biome-specific home; add autonomous schedules and Jesse's expedition/mission board.
- [ ] Complete optional character relationship arcs, friendship/rivalry/romance and Ivor's independent decision about rejoining the Order.
- [ ] Expand Indra's personal questline, attendants, domains, blessings, intervention and Airavata behaviour. Keep exact Vajra abilities and gifting decision unresolved until user defines them.
- [ ] Full NeoForge compile, runtime launch, save/reload and in-game acceptance for all new entities and systems.


## 1. Physical civilisation economy

- [x] Survey authored farms, civic workstations, eight home crafting surfaces, forge/archive sites and designated prefab barrels.
- [x] Persist physical site metrics and inventory observations; incomplete unloaded-chunk scans retain the last complete snapshot and mark it stale.
- [x] Adjust bounded faction production from surveyed infrastructure.
- [x] Keep physical barrel observations separate from abstract reserves and in-transit cargo.
- [x] Allow proximity-gated player deposits and withdrawals through designated physical barrels.
- [x] Allow up to 16 explicitly registered vanilla barrels per settlement; record registrant and support registrant/operator removal.
- [x] Growers harvest mature crops and replant; Herbalists harvest mature sweet-berry bushes and reset them to regrow, respecting `mobGriefing`.
- [x] Fourteen bounded occupation recipes consume inputs and place outputs in one loaded vanilla barrel per batch.
- [x] Periodically audit stockpiles, detect hopper/external movement on complete loaded scans, prune replaced registered barrels only when loaded. Scheduled audits and successful player transfers share one complete-snapshot fingerprint/revision writer.
- [x] Player deposit/withdraw uses copied player/barrel slot plans and commits a single nearest barrel after the full transfer is simulated; a successful transfer refreshes the same canonical snapshot immediately.
- [x] Add PREPARED before/after fingerprint journals for player-inventory ↔ barrel transfers and resident recipe batches; classify both-before/both-after/mixed states, expose operator review, and never auto-move items during acknowledgement.
- [x] Fail closed when the bounded SavedData ledger cannot store a critical recovery journal; preflight all new records required by a resident production batch before consuming ingredients.
- [x] Add same-dimension/same-faction physical cargo dispatch from designated/registered barrels into persistent chest minecarts and all-or-nothing delivery into destination barrels.
- [x] Add source-debit and cargo/destination before/after journals; ambiguous source/destination endpoints are locked; quest progress is emitted after verified delivery.
- [x] Add deterministic manifest extraction planning, exact item counts, cargo status and Supply-journal visibility.
- [x] Filter source candidates to a different settlement in the destination faction before selecting the nearest loaded stockpile.
- [x] Select a destination endpoint by whole-manifest capacity: loaded-and-fitting first, unloaded second, loaded-but-full last; skip review-locked endpoints.
- [x] Fingerprint the live chest-minecart manifest and flag unexpected hopper/mod inventory mutation before it can count as a successful delivery.
- [x] Preserve PREPARED delivery-journal classification ahead of ordinary manifest checks so interrupted handoffs recover from their two-endpoint journal.
- [x] Deny direct player interaction with barrels locked by unresolved source/destination cargo journals; redstone automation remains detected rather than blocked.
- [ ] Implement endpoint reservations that are coordinated with hopper automation and all other mods, plus fully atomic crash recovery across entity, block-entity and SavedData persistence.
- [ ] Implement true cross-file crash consistency or exact reconstruction for player inventory, entity/container storage, block-entity storage and abstract reserve ledgers. Current journals classify expected states but cannot make Minecraft's separate save files atomic; mixed/unknown states require manual review.
- [ ] Add more physical non-item actions for exploration/diplomacy roles.
- [ ] In-game acceptance: block break/replacement, hopper moves, cargo cart removal, container changes during travel, disk interruption at every journal boundary, backup restore and multi-settlement ownership changes.

## 2. Physical routes and travel

- [x] Persist same-dimension abstract reserve shipments with 1–7 day travel windows and bounded delay/recovery incidents.
- [x] Materialize persistent UUID-tracked empty route markers for abstract reserve shipments, with natural-loaded-chunk-only placement and stale-copy cleanup.
- [x] Expose abstract route percentage/ETA and one-time witness progression.
- [x] Add deterministic bounded local A* pathing over safe terrain columns in already-loaded chunks; reject blocked diagonal corners and unsafe elevation jumps, execute one adjacent waypoint at a time and apply non-negative terrain traversal costs to prefer prepared surfaces when available.
- [x] Persist adjacent local route waypoints, advance one safe cell at a time and split distant journeys into successive bounded local segments; reuse fresh paths and invalidate changed/unloaded waypoints.
- [x] Add player-authorised physical-item cargo shipments using actual chest-minecart containers and exact persisted ItemStack manifests.
- [x] Deliver only the full manifest to a designated/registered destination barrel when the actor reaches it and the entire destination plan fits; otherwise wait without partial insertion.
- [x] Persist/reuse bounded A* segments for physical cargo carts; verify route cursor, cart position and next terrain cell, and invalidate/replan stale paths. This keeps repeated terrain sampling bounded across movement pulses.
- [x] Mark hopper blocks as unsafe cargo-route surfaces; detect any unexpected live cart-manifest mutation by fingerprint before delivery.
- [x] Keep physical cargo separate from abstract reserve shipments and physical stock observations; no silent conversion to reserve counts.
- [ ] Build a world-scale route graph with persistent edge ownership, rail/bridge semantics, water/terrain obstruction handling, route maintenance and long-distance segment caching.
- [ ] Replace waypoint relocation with a richer rail/vehicle simulation that uses powered/unpowered rails where present and controlled off-rail movement where allowed.
- [ ] Add explicit cross-dimensional gateway semantics without force-loading destination chunks.
- [ ] Add safe recovery/inspection workflows for manually removed or administrator-killed cargo actors and destination barrels.
- [ ] In-game acceptance for actor death/removal, route interruptions, destination capacity changes, chunk unload/reload and hard crashes at dispatch/delivery journal boundaries.

## 3. Residents and societies

- [x] Sixteen persisted occupations, occupation-specific navigation/visual identities and deterministic off-screen daily goals.
- [x] Bounded worksite leases, natural-chunk-safe household materialisation and persisted family/migration records.
- [x] Physical Grower/Herbalist harvest loops and fourteen real input/output production recipes.
- [x] Additional profession work cycles and daily witnessed progress events without fabricating physical goods.
- [ ] Add deeper social projects and genuine non-item actions for remaining exploration/diplomacy roles.
- [ ] Run 30-, 100- and 500-day world simulations; measure SavedData growth, entity counts, chunk activity, CPU/RAM and TPS.

## 4. Campaign and authored content

- [x] Seventy-two main campaign scenes with 216 persistent decisions.
- [x] 147 unique quest definitions and 88 event-triggered side stories with 264 choices.
- [x] Campaign schema 8 preserves earlier decisions, scores and ending history while appending the cargo/settlement arc.
- [x] Physical cargo delivery advances server-validated quest and campaign events.
- [ ] Expand the 72-scene spine into the complete 100+ hour authored branching adventure; the playtime gate is not a substitute for authored scenes and consequences.
- [ ] Add bespoke branch-specific boss arcs, investigation sequences, exploration set pieces and meaningful path divergence.
- [ ] Exercise meaningful choice combinations and verify all endings preserve the mandatory Ancient Builder meeting.
- [ ] Keep the disappearance mystery unresolved; do not author a hidden truth or expose it in debug/documentation output.

## 5. AI, dialogue and memory

- [x] Provider-neutral adapters, offline dialogue, bounded requests, per-provider circuit breakers and durable ranked memory selection.
- [ ] Live provider contract tests using real test credentials.
- [ ] Long-session recall, contradiction handling, per-Builder isolation and save/reload tests.
- [ ] Prompt injection, malformed JSON, refusals, timeouts, cancellation and rate-limit tests.
- [ ] Local model and optional TTS acceptance on the target OS/hardware.

## 6. UI, accessibility and visuals

- [x] Twenty-section server-synchronised journal, atlas, relationship view, equipment/diplomacy snapshots and validated actions.
- [x] Supply journal now distinguishes actual physical cargo shipments from abstract reserve logistics and lists recent delivery/recovery states.
- [x] Keyboard navigation, compact-width controls, high contrast and larger text source options.
- [ ] Controller/gamepad navigation on real clients.
- [ ] Narration/screen-reader behaviour, focus order, resizing and live GUI scale QA.
- [ ] Complete drag-and-drop equipment/container flows.
- [ ] In-game UV, animation transition, lighting, resource reload and multi-entity rendering acceptance.

## 7. Named cast, Indra and warfare

- [ ] Spawn each of the 20 named figures, confirm unique skin/resource keys, nameplates, persistent profiles and correct alignment/invulnerability.
- [ ] Meet Indra naturally and through the operator test path; confirm the three quest stages advance once, Airavata observation requires actual sight and Indra cannot be damaged or defeated.
- [ ] Confirm Airavata has four visible tusks, follows only its saved Indra owner, saves/reloads, rejects player/other passengers and never acquires combat targets.
- [ ] Confirm Vajra is in the Combat creative tab but has no survival recipe, automatic reward or invented powers.
- [ ] Finish all main campaign gates; verify the final war remains locked before the last condition and starts once afterward. Test each player stance, leader targeting, save/reload and tracked Dreadlord return.
- [ ] Inspect both factions: nine divisions, ten uniquely named generals, persistent supplies, troops, morale and loyalty; simulate multiple in-game days and server restart.
- [ ] Confirm Reuben uses the pig model, saves Jesse's UUID, follows Jesse and does not become a humanoid Builder.
- [ ] Mark the not-yet-implemented fortress/stronghold, physical-army, Story Mode base/location and friendship/romance features as incomplete until real code and runtime tests exist.

## 8. Release and performance gates

- [ ] Successful Gradle 8.12.1 / NeoForge 21.1.268 build on JDK 21.
- [ ] Inspect the JAR and confirm registrations/resources are included.
- [ ] Launch fresh single-player client and dedicated server; test Overworld, Nether and End.
- [ ] Run GameTests and manual acceptance for quests, bosses, puzzles, respawn, households, registered storage, resident recipes, markets, abstract reserve markers and physical cargo chest-minecart dispatch/delivery.
- [ ] Test old-save migration, backup/restore, archive export/import and malformed/older schema handling.
- [ ] Profile CPU, RAM, tick time, save size, entity counts and chunk load/unload on the 8 GB target PC.

## Current validation boundary

Offline source checks do not prove NeoForge API compatibility or gameplay correctness. A full Gradle build, client/server launch, cargo interruption tests and in-game acceptance are mandatory before calling any package an installable or playable release.
