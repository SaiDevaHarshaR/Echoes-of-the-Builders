# Changelog
## 0.36.0 — canon cast, Indra/Airavata, campaign-gated war and faction ledgers

- Expanded the special named roster to 20 canon-aligned figures: the original four, Indra, Dreadlord, Minecraft: Story Mode Season 1's five principal adventurers, the five Order of the Stone members and four approved Rigvedic non-Deva figures. Jesse remains outside the Order; excluded Devas remain absent.
- Added a three-stage Indra questline that starts on actual contact and requires an Airavata observation. Indra is an invulnerable, exceptionally rare figure rather than a normal boss.
- Added a persistent Airavata entity with a four-tusk white flying-elephant model and generated texture. Only its exact owning Indra can ride it; it follows Indra and does not yet fight. Its damage protection is not invented because canon does not define it as invulnerable.
- Registered the Vajra as a creative/testing item. No survival recipe, automatic quest gift or powers are invented; gifting and divine abilities remain unresolved by canon.
- Connected the Herobrine–Dreadlord conflict to the completed 72-scene / 100-active-hour / final-choice gate. Added persistent paired war combatants, six player stances, safe spawn retry, nearby leader reuse and a tracked seven-in-game-day Dreadlord return that resolves in the defeat dimension even after the player travels elsewhere.
- Added both faction command/economy ledgers: nine specialised divisions and twelve generated named general profiles each, plus daily abstract troop, supply, morale and loyalty updates. `/ancientbuilders war inspect <faction>` reports the saved structure.
- Added Jesse's four separate Season 1 companions (Petra, Olivia, Axel and Lukas), each saving Jesse's UUID and following him; added Reuben as a separate custom pig companion that stores Jesse's UUID and follows Jesse.
- Added pure-Java regression coverage and source integration guards for the roster, Indra quest objectives, war policies and faction structures. Updated the handoff/status/backlog/release documents.
- Offline regression, Java syntax, resource and source integration checks pass. The full Gradle build is still blocked before compilation by DNS failure reaching the Gradle distribution hosts; no installable JAR or Minecraft runtime verification is claimed.


## 0.35.0 — cargo manifest integrity and safer endpoint selection

- Fixed source selection so the player is only offered eligible source stockpiles from a different settlement in the destination faction; a nearer barrel in the wrong settlement can no longer cause a false dispatch refusal.
- Added deterministic destination endpoint selection: prefer a loaded barrel that can accept the complete manifest, then an unloaded designated endpoint, then a loaded endpoint that may gain capacity. Review-locked endpoints are never selected.
- Added a persisted cargo manifest fingerprint to each chest-minecart shipment. The service checks the live cart inventory during travel and again before delivery; hopper/external-mod mutation is sent to manual review rather than credited as a full delivery.
- Preserved the PREPARED delivery-journal recovery path so a legitimate interrupted two-inventory handoff is classified from its before/after fingerprints before ordinary manifest-integrity checks.
- Direct player interaction with source/destination barrels is blocked while an ambiguous cargo transaction locks that endpoint. The terrain policy also avoids routing directly over hopper blocks.
- Added a pure deterministic destination-selection policy and regression tests for loaded-capacity preference, unloaded fallback, full endpoint fallback and review-locked endpoint exclusion. Added cargo-manifest fingerprint assertions.
- Added persistent A* segment reuse for physical cargo carts: a saved waypoint cursor advances one adjacent cell at a time, verifies that the cursor still matches the actor, rechecks the next cell against currently loaded terrain, and invalidates/replans stale segments. The bounded route plan is reused for up to 200 ticks rather than rescanning the entire local window on every movement pulse.
- A single endpoint-lock check now prevents a barrel with either an unresolved source debit or unresolved destination handoff from being reused on either side of another physical shipment. Loaded invalid prefab endpoints are excluded rather than misclassified as merely unloaded.
- Same-dimension/same-faction transport and the separate abstract-reserve economy are unchanged. World-scale route graphs, cross-dimensional gateways and true atomic writes across entity/block-entity/SavedData remain unfinished.
- Offline regression, syntax, resource and visual asset validation remain required. NeoForge build/runtime acceptance is still a separate release gate.

## 0.34.0 — Physical cargo caravans and recovery safeguards

- Added player-authorised real-item shipments between designated settlement stockpiles. Exact ItemStacks are debited from a loaded source barrel and carried by a persistent chest minecart; delivery deposits the full manifest into the destination barrel only when it arrives.
- Added dispatch and delivery write-ahead journals with endpoint fingerprints, source-debit recovery, conservative two-container classification, and source/destination locks when a handoff is ambiguous.
- Added deterministic all-or-nothing manifest planning; an insufficient source or manifest overflow cannot partially debit a barrel.
- Added destination/status/dispatch commands and Supply-journal telemetry for physical items in transit, delivered cargo and transfers requiring review.
- Added eight authored campaign scenes (72 total), 24 persistent decisions (216 total), and three cargo-delivery quests (144 total).
- Added pure-Java tests for manifest extraction, source-debit recovery and endpoint locks; expanded release integration guards.
- Physical shipments remain same-dimension/same-faction, use naturally loaded local terrain only, and are separate from abstract reserve shipments. Global rail/bridge routing, cross-dimensional gateways, atomic cross-file saves and complete 100+ hour narrative remain unfinished.
- Full NeoForge build/runtime validation is still required.

## 0.33.0 — conservative transaction recovery, fail-closed record capacity and terrain-weighted caravans

- Added PREPARED before/after fingerprints for player inventory ↔ settlement-barrel transfers. Reconnect recovery classifies both endpoints unchanged, both endpoints applied, unavailable or mixed/unknown; ambiguous states block another transfer until operator review.
- Added resident recipe transaction journals with a pre-reserved idempotency marker. If the loaded barrel matches the planned after-state after a restart, Builder progress and settlement production totals are replayed at most once in the same SavedData ledger; unchanged barrels abort, and mixed states require manual review.
- Fixed a critical capacity failure: `LivingSocietyData.put` previously silently dropped a new key when the bounded 60,000-record map was full. It now reports success/failure; player transfers cancel before touching items when their journal cannot be persisted, and resident production preflights space for its journal, marker and required counters.
- Added safe pruning of terminal journal/idempotency pairs and exposed persistent ledger capacity in the stockpile journal status output.
- Added non-negative terrain traversal costs to local A*. Prepared paths, gravel and stone corridors can be preferred over more difficult terrain without invalidating the admissible lower-bound heuristic.
- Added regression coverage for bounded record capacity, journal state classification, production idempotency policy and terrain-weighted route selection.
- Content remains at 141 quests, 64 campaign scenes / 192 decisions, 88 optional stories / 264 choices and 14 resident recipes; this milestone prioritises recovery correctness over catalogue inflation.
- Offline regression, Java syntax, JSON/PNG/visual asset and source integration checks pass. Full Gradle/NeoForge compilation is still blocked before compilation by DNS resolution failures for official Gradle distribution hosts; no installable JAR or Minecraft runtime result is claimed.

## 0.32.0 — connected physical route execution and canonical stockpile snapshots

- Fixed a critical gap in the local A* route implementation: physical caravan markers now advance to the next adjacent waypoint, not the final point of a route plan.
- Distant destinations are reached through successive bounded terrain segments. An already-loaded minecart no longer jumps directly to a far-away target when the route passes beyond the local sampling radius.
- Added plan reuse and expiry, target-drift checks, route invalidation when a waypoint becomes unsafe/unloaded, and a bounded retry cooldown for blocked terrain.
- Prevented duplicate marker creation when a shipment's saved minecart is still stored in an unloaded chunk. The service waits for the old entity to load; if its previous chunk is loaded and the entity is genuinely absent, it rematerializes from its last recorded position and resumes the route.
- Scheduled stockpile audits and successful player transfers now share one snapshot writer, keeping physical resource totals, stack/item counts, fingerprint, revision and freshness flags consistent.
- Added regression tests for a 100×50-block long route split into local segments, direction-preserving segment progression, adjacent path steps, unloaded saved-entity deferral and route reuse/retry limits.
- Added a tested terrain hazard exclusion policy for fire, soul fire, cactus, berry bushes, wither roses, magma blocks, campfires, powder snow and pointed dripstone.
- Content remains at 141 quests, 64 campaign scenes / 192 decisions, 88 side stories / 264 choices and 14 resident recipes. This release focuses on execution correctness rather than inflating catalogue counts.
- Offline regression, Java syntax, JSON/PNG/visual manifest and source integration checks pass. The fresh Gradle build attempt failed before compilation because DNS could not resolve the official Gradle distribution hosts. No installable JAR or Minecraft runtime verification is claimed.

## 0.31.0 — segmented terrain routing, consistent stockpile snapshots and campaign expansion

- Added deterministic bounded A* path planning for local caravan-marker segments over safe columns that are already loaded. The planner rejects blocked diagonal corners and unsafe elevation changes, caps its expansion budget and preserves every adjacent waypoint.
- Fixed physical route execution: a marker now advances to the next adjacent waypoint, not the final point in the planned path. Distant trips are approached through successive local segments rather than teleporting across a loaded interval.
- Added route reuse/expiry and target-drift rules to avoid repeatedly sampling up to 289 terrain columns every 20 ticks. Changed/unloaded waypoints invalidate the saved segment and trigger a bounded replan.
- Prevented duplicate marker respawns while a shipment's original entity is stored in an unloaded chunk. The service waits for the old chunk/entity to load; if the prior chunk is loaded and the saved entity is missing, it safely rematerializes from the last recorded physical position.
- Unified scheduled audits and player-transfer refreshes through one complete stockpile snapshot writer. Resource totals, stack/item counts, fingerprints, revisions and freshness now update together after a successful transfer. Partial audits still preserve the prior complete snapshot and mark it stale.
- Added 8 authored main campaign scenes / 24 persistent decisions, 8 optional stories / 24 choices and 8 quests. Totals are **64 scenes / 192 decisions, 88 side stories / 264 choices and 141 unique quests**.
- Migrated campaign progress to schema 7 while preserving prior choices, scores and ending history; the new final gathering identity prevents earlier arcs from being mistaken for the latest one.
- Added regression coverage for distant journeys split into bounded route segments, monotonic segment direction, adjacent waypoint continuity, unloaded saved-entity recovery, route expiry/replanning, and shared stockpile snapshot revision handling.
- Offline regression, source syntax, JSON/PNG/visual manifest and integration checks pass. The full Gradle build remains blocked before compilation when official distribution-host DNS resolution fails. Global path graphs, cargo-bearing transport, crash-atomic inventory/reserve accounting, the complete 100+ hour campaign and Minecraft runtime validation remain outstanding.

## 0.30.0 — physical stockpile audits, more resident recipes and campaign expansion

- Added deterministic snapshots of designated and explicitly registered settlement barrels, including resource totals, stack/item counts, order-independent fingerprints and bounded revisions.
- Added a round-robin 200-server-tick stock audit. A snapshot is replaced only after all relevant positions are naturally loaded; partial views remain marked stale and preserve the previous complete values.
- Added loaded-only invalid-registration cleanup and an immediate block-break hook for registered barrels. Added `/ancientbuilders stockpile status` for snapshot freshness, revision and inventory totals.
- Made stockpile audit scheduling restart-safe: a reopened server resets its scheduler cursor without discarding the previous complete snapshot. Added pure regression coverage for server tick reset, cadence, caps, fingerprint order and malformed null entries.
- Expanded resident input/output recipes from ten to fourteen with vanilla arrows, compasses, banners, golden apples and carpet production; corrected Weaver output to the vanilla two-wool/three-carpet recipe.
- Added eight main campaign scenes / 24 decisions, eight side stories / 24 choices and four quests. Totals are 44 scenes / 132 decisions, 68 side stories / 204 choices and 120 quest definitions.
- Migrated campaign state to schema 5 while retaining prior decisions, scores and previous ending history.
- Offline regression/source/resource checks pass. This remains a source milestone: physical/reserve exactly-once accounting, cargo-bearing terrain-aware caravans, the full 100+ hour authored story and full Minecraft runtime validation remain outstanding.

## 0.29.0 — registered stockpiles, resident production and expanded campaign

- Added player-authorised registration/removal of up to 16 additional loaded vanilla barrels per settlement; registry changes invalidate infrastructure and physical-stock snapshots.
- Added a local crafting station inside each of the eight generated homes and included those surfaces in the shared infrastructure survey.
- Added ten bounded resident recipes that consume ingredients and place vanilla outputs into a single real settlement barrel. Production has an immediate first batch, a 1,200-tick subsequent cooldown and a six-batch-per-Builder/day limit.
- Improved output-capacity planning so ingredients consumed by a recipe free slots for its result before the output capacity check.
- Moved Stoneworker production to the local crafting table: four stone become four stone bricks.
- Expanded the campaign to 36 scenes / 108 choices, the quest catalogue to 116 definitions, and optional content to 60 stories / 180 choices.
- Added source regression cases for home station coordinates, recipe mappings, time monotonicity, cooldown boundaries and daily batch limits.
- Offline source/resource validation passes. Full NeoForge compilation and Minecraft runtime remain blocked/unverified because Gradle distribution-host DNS resolution failed.

## 0.28.0 — visible caravan markers, occupation work orders and route telemetry

- Added `PhysicalCaravanService`: persisted same-dimension reserve shipments can materialize an empty vanilla minecart marker with a stable shipment ID and saved entity UUID.
- Cart route progress is derived from saved departure/arrival game times and follows a deterministic straight-line route between settlement centres. The current terrain height is sampled only after confirming the chunk is already loaded; no chunk ticket or force-load is requested.
- Added join/reload validation for tagged caravan minecarts. Markers are invulnerable, silent and cannot be ridden or attacked by players. Stale, duplicate, completed or cancelled marker entities are rejected; delivery and reserve withdrawal remove the matching loaded actor. Shipment records remain the only cargo ledger; visible minecarts carry no items.
- Expanded non-producer occupation work cycles with site-appropriate visible effects and bounded, once-per-day witnessed work-order milestones. Added the `WORK_ORDER_COMPLETED` event, `The Work of Many Hands` quest and deterministic role-to-legacy score policy. These cycles do not fabricate crafted goods or claim material production.
- Added percent-travelled and remaining in-game day telemetry to the Supply journal and `/ancientbuilders caravans`, with compatibility fallback for older day-only shipment records. Nearby players receive one persistent `CARAVAN_WITNESSED` event per visible shipment, feeding the new `Witness on the Road` quest and exploration/harmony legacy scores.
- Added route-progress/ETA, occupation-to-legacy policy and work-order regression coverage; increased the catalogue to 114 quests.
- The route marker is not rail/pathfinding/obstacle-aware transport and does not physically carry cargo. Cross-dimension gateways, owned player storage, crash-safe physical/abstract ledger reconciliation, complete 100+ hour campaign content and live in-game validation remain outstanding.
- Offline source/resource checks pass. Gradle bootstrap still cannot resolve the official distribution hosts, so NeoForge compilation and Minecraft runtime validation are not claimed.


## 0.27.0 — resident work coordination, herbalist gathering and extended campaign

- Added a bounded runtime-only worksite lease registry. Active Builder residents reserve a dimension-specific work site, renew their lease while working, and release it when their goal ends; expired leases are pruned and the registry is capped at 16,384 entries.
- Added server-session identity handling for worksite leases. Reopening a world in the same JVM clears stale reservations even when the new world's game-time counter starts below the old lease expiry; the server identity is weakly referenced so stopped worlds are not retained.
- Extended physical occupation work with Herbalist sweet-berry gathering. Ripe bushes are reset to a regrowth state before vanilla loot is emitted; the action respects `mobGriefing` and records a validated `HERB_GATHERED` event. Existing Grower harvesting remains replant-first and uses vanilla crop drops.
- Expanded the campaign from 24 to **30 authored scenes / 90 choices**, preserving the prior arc's choices and ending as history during schema-3 migration. The campaign's hidden disappearance mystery remains unresolved.
- Increased content to **112 quest definitions** and **54 optional side stories / 162 choices**, including quest and side-story support for resident gathering and agriculture.
- Added regression coverage for owner exclusivity, same-owner renewal, dimension isolation, expiration, bulk cleanup, session reset and the Herbalist quest event.
- Updated project status, remaining-work checklist, roadmap, release checklist, README and handoff notes.
- Offline verification passes: pure-Java smoke tests, Java syntax parsing, JSON/PNG checks, generated visual manifest and source integration guards. Full Gradle/NeoForge compilation and in-game testing remain unverified because the Gradle distribution hosts are not DNS-resolvable in the current environment.

## 0.26.0 — physical civilisation loop, long-form campaign expansion and infrastructure-aware production

- Added bounded physical surveys of authored farms, workstations, archive/forge sites and designated storage barrels. Surveys inspect only naturally loaded chunks, process at most one settlement per scheduler call, retry incomplete surveys and rescan completed sites every three in-game days.
- Physical site condition now influences faction production. Unsurveyed settlements remain neutral until their physical facilities are actually observed; physical barrel items are displayed separately from abstract reserves and caravan cargo.
- Added `/ancientbuilders infrastructure` plus a shared coordinate contract used by the settlement prefab, survey and physical storage interaction. Corrected the four market-barrel offsets to match the blocks actually generated by the prefab.
- Added `/ancientbuilders stockpile deposit|withdraw <resource> <amount>`. Transfers are proximity-gated, server-authoritative and move real item stacks between the player's ordinary inventory slots and loaded designated settlement barrels. They do not mutate abstract reserves or caravan cargo; inventory remainders and barrel capacity are respected.
- Active Grower Builders now harvest mature crops using vanilla loot tables, respect `mobGriefing`, replant the crop and emit a witnessed event keyed to the actual crop block. The wheat-specific `the_growers_harvest` quest advances only for wheat. Worksite scans check chunk availability before block access and use a loaded-position fallback.
- Expanded the main campaign from 12 to **24 authored scenes / 72 decisions** and expanded campaign progression through all 24 chapter requirements. The 100-hour gate and final mandatory gathering remain in place; this is a longer authored spine, not a claim of 100 hours of bespoke scenes.
- Increased the catalog to **109 quest definitions** and **52 event-triggered side stories / 156 choices**. Added source guards for the chapter count, one-based decision commands, physical prefab coordinates, physical stockpile transfers and witnessed crop harvesting.
- Added pure-Java regression checks for site metrics, coordinate counts and bounded policy calculations. Existing offline release checks still cannot replace NeoForge type-checking or in-game testing.
- Full Gradle/NeoForge compilation, client/server launch, save migration, GameTests and 8 GB target-PC profiling remain mandatory. This is a source milestone, not a verified playable release or installable JAR.

## 0.24.0 — journal completion, durable AI memory and campaign expansion (30 December 2026)

- Expanded the J-key journal to **20 server-synchronised sections**, adding a discovered-information-only local atlas, interactive relationship web, equipment snapshot, diplomacy dashboard, journey milestones and a realm-specific regional market.
- Added compact-window section controls, left/right and PageUp/PageDown navigation, Home/End scrolling, reload shortcut, high-contrast mode, larger-text mode and responsive multi-row action layouts.
- Added direct server-validated quest starts from the Quests page. Campaign and discovered side-story decisions remain server validated; new Supply actions donate up to eight available items and new Market actions buy or sell one item at a time.
- Added `MemoryRetentionPolicy` to protect promises, betrayals, family events, major losses/help, identity revelations, boundaries, corrections, warnings, quest choices and relationship changes when the 64-memory per-Builder store reaches capacity. Low-priority ordinary notes are evicted first; lower-priority incoming notes are rejected when only more valuable records remain.
- Expanded memory retrieval to a maximum of **12 context records**, selected using significance, recency, current-message topic relevance and category diversity. Added regression tests that preserve critical categories through ordinary-chat floods and verify deterministic selection.
- Added per-provider circuit breakers with bounded exponential cooldowns (15–180 seconds), recovery on success, concurrency diagnostics and a journal health summary that does not reveal keys or custom endpoint URLs.
- Added distinct offline replies for durable memory types and expanded source guards for memory storage, provider health reporting and all 20 journal sections.
- Expanded narrative content to **102 quest definitions** and **50 event-triggered optional stories with 150 choices**. The 12 main campaign scenes and their 36 decisions remain unchanged; the full 100+ hour authored narrative is still not complete.
- Fixed market selling at stock capacity so the player is charged only for items the market can actually accept; leftover inventory is never consumed.
- Updated the handoff, status, roadmap, provider setup, build and release-check documentation for 0.24.0.
- Offline suite passes: pure-Java smoke tests, Java syntax parsing for 124 source files, 79 JSON resources, 32 PNG headers, the 71-output visual manifest and 0.24.0 integration guards. Syntax parsing is not a Minecraft/NeoForge type-check.
- A real Gradle bootstrap/build remains blocked in this environment by DNS resolution to the official Gradle distribution hosts. No installable JAR, client launch or dedicated-server launch is claimed.

## 0.23.0 — autonomous off-screen residents and persistent caravan transit (30 December 2026)

- Added deterministic daily personal-goal planning for unloaded Builder residents, seeded by world, resident identity and in-game day.
- Added a rotating 256-resident daily processing budget, bounded personal decision history, goal streak tracking and saved goal/event memories. Loaded residents are excluded; missing dimensions are skipped; no unloaded chunk is loaded to run the planner.
- Added rare deterministic off-screen social exchanges, persistent relationship adjustments and selected memories for both participants.
- Added bounded faction consequences from off-screen research, diplomacy, defence and stewardship focus. Prosperity gains require a stable supply state.
- Added per-settlement reserve ledgers and population-weighted redistribution of existing reserve units. Pending inbound cargo now counts as committed destination stock without becoming dispatchable source stock, preventing duplicate shipments on long routes.
- Replaced instantaneous reserve teleportation with saved abstract caravan shipments. Routes take 1–7 in-game days, pending cargo is included in aggregate faction reserves, arrivals persist route history, and stock totals are conserved across dispatch/arrival.
- Connected successful player donations to the nearest settlement ledger. Donations now accept only whole items that fit the remaining reserve capacity; full reserves consume no inventory.
- Added `/ancientbuilders autonomy` and `/ancientbuilders caravans`; expanded the journal's Supply page with settlement ledgers, visible pending route endpoints and arrival days. Increased the bounded society-record ceiling to support per-resident goal history alongside existing household records.
- Expanded optional content to **37 event-triggered side stories (111 decisions)** and the quest catalog to **78 multi-stage definitions**. Added six event-specific story branches and six multi-stage quest chains using existing server-recorded milestones.
- Fixed a duplicate side-story ID that prevented the long-distance variant from ever storing an independent decision; release checks now enforce unique side-story and quest IDs.
- Hardened crisis priorities so urgent food/security needs cannot be replaced by optional personal-interest decisions.
- Expanded pure-Java smoke tests to verify deterministic autonomy, cargo limits, nonnegative transfers, exact stock conservation and bounded travel times.
- Updated milestone metadata and release guards. Full NeoForge compilation and in-game behavior remain unverified until a Gradle build can run.

## 0.22.0 — canon synchronization and release re-audit (30 December 2026)

- Added the complete user-confirmed Canon Decisions v0.4 document to `docs/`.
- Synchronized project decisions, status and engineering handoff with the Round 5 Builder-civilisation decisions and explicit Rigvedic non-Deva inclusion/exclusion rules.
- Preserved unresolved canon rather than inferring political structures or divine mechanics.
- Reaffirmed the strict secrecy rule around the Builders' disappearance: no design document, prompt, comment, log or user-facing output may reveal or settle its underlying truth.
- Re-ran the offline release suite: Java syntax parsing, JSON/PNG validation, visual manifest and integration guards passed.
- Retried Gradle 8.12.1 bootstrap; both official distribution hosts remained unresolvable by DNS, so NeoForge compilation and runtime remain unverified.


## 0.22.0 — server-synchronised journal, narrative decisions and visual roster expansion

- Replaced the J-key command launcher with a page-based journal that requests bounded snapshots from the logical server and displays campaign, quest, bond, discovery, faction, family, ability, research, supply, history, legacy, travel, conversation and discovered side-story records.
- Added direct journal action buttons for the first pending, unlocked campaign decision and the first pending, already-discovered side-story decision. The server validates unlock state and exact option identifiers; decisions are one-time and preserve the existing choice/consequence records.
- Added a journal decision request payload with page-whitelist normalization, server-side request throttling and a refreshed page response after the decision is handled.
- Moved server payload work onto the logical server thread and journal/dialogue GUI updates onto the client thread before accessing SavedData or screen widgets.
- Expanded the optional event-triggered catalog to **31 authored stories**, each with three choices (93 optional decisions). Locked story names and content remain hidden until discovery.
- Expanded Builder memory classification for player preferences, interests, boundaries and corrections; conservative consolidation reinforces only highly similar entries and never merges promises, betrayals or family events.
- Reworked the dialogue composer into a persistent conversation panel with a bounded transcript, immediate player message display, reply delivery and timeout recovery; Minecraft chat remains a fallback.
- Fixed an atomicity issue in settlement donations: validate a settlement and its faction ledger before consuming inventory items.
- Added deterministic off-screen household life events (gatherings, mentorship, shared work, craft exchange, disagreement/reconciliation and remembrance), bounded per-household history, individual family memories and persistent relationship changes. These are explicit ledger events, not simulated physical NPC actions.
- Added sixteen profession-specific Blockbench resident geometry variants and strengthened texture atlases with additional shading, cloth details, regalia seams and profession emblems. The generator now verifies a 71-output SHA-256 manifest.
- Added safer final-gathering placement: all required named/regular Builder participants must be placed at safe positions, with delayed retry rather than partial success; no chunks are force-loaded.
- Added standalone integration guards for the journal marker-to-button flow, server validation, thread handoff, roster geometry, textures and migration constraints.
- Indra, Vajra and Airavata are intentionally deferred for a later user-led design session and are not present in this milestone.
- Full Gradle/NeoForge compilation and in-game acceptance remain outstanding; this is still a source milestone, not an installable JAR.


## 0.21.0 — dialogue request safety and context isolation

- Added an atomic per-player dialogue cooldown gate; rejected attempts no longer move the accepted timestamp.
- Added in-flight request exclusion, logout cleanup and synchronous setup-error cleanup.
- Prevented overlapping pending AI requests per player and released the gate on completion or server shutdown errors.
- Serialized stored memories, prior conversation turns, world-journal events and active objectives as bounded JSON data in the AI context.
- Restricted custom-provider plain HTTP to loopback hosts; remote endpoints require HTTPS and URL-embedded credentials are rejected.
- Added offline smoke tests for cooldown semantics, in-flight request exclusion, endpoint transport policy and gate cleanup.
- Optimized render-time animation sampling to avoid per-channel vector allocations and per-frame sorting of generated keyframes.
- Added source guards for server-synchronized guardian attack animation state and AI context isolation.

## 0.20.0 — Blockbench runtime playback

- Added a reusable Blockbench/Bedrock JSON animation player for native Minecraft `ModelPart` hierarchies.
- Added linear xyz keyframe interpolation, clip looping/clamping, degree-to-radian rotation conversion, relative position transforms, and bounded multiplicative scale transforms.
- Connected the four named Builder animation files to their runtime models: idle, walk, and periodic signature gestures.
- Connected all six guardian animation files to their runtime models: idle, advance, and strike.
- Added a server-synchronised 18-tick guardian attack-animation timeline. The visual attack is triggered by server combat state rather than client-side target guessing; damage remains server authoritative.
- Added independent smoke tests for interpolation, loop wrap, non-loop clamping, single-keyframe clips, and non-finite-value rejection.
- Added source integration guards requiring both native model classes to consume the exported clips.



## 0.19.0 — expanded campaign, specialist roster and RPG progression

- Expanded the main authored campaign from eight to **twelve chapters**, with twelve in-game scenes and 36 persistent decisions. The last gate now requires broader three-realm exploration, social history, research, diplomacy, trials and at least 100 hours of recorded play.
- Expanded optional event-triggered narratives from twelve to **24 side stories**, each with three choices (72 persistent optional decisions total).
- Expanded the journal catalog from 51 to **72 multi-stage quest definitions**, including household travel, rescue, rivalry, community restoration, diplomacy, private language and three-realm archive chains.
- Expanded active RPG progression from three to **13 unlockable abilities** spanning exploration, defence, recovery and combat; each has an individual persistent cooldown.
- Added ten specialist Builder occupations, bringing the generated roster to **16 professions**. Profession now selects the matching texture and regalia layer and informs work-site behaviour and signature projects; the original six saved occupation identifiers remain compatible.
- Added deterministic tests confirming all 16 occupations map one-to-one to visual layers and generated residents use the full roster.
- Updated the chapter command to support all twelve numbered scenes and added source integration guards for abilities, roles, quests, side stories and campaign choices.
- Full Gradle/NeoForge compilation and in-game acceptance remain outstanding; this is still a source milestone, not an installable JAR.


## 0.18.0 — AI transport, privacy, animation and asset pipeline hardening

- Migrated the Gemini request adapter to the Interactions API endpoint. Each turn re-sends the server-authored system instruction and bounded character context, uses the documented API-key header, requests a bounded 220-token response, and explicitly sets `store: false`.
- Added Interactions `model_output` step parsing while retaining response parsing compatibility for existing user-configured transitional deployments.
- Hardened off-screen migration handling for malformed member records without stable UUIDs.
- Extended source integration guards to verify Gemini stateless storage settings, response parsing and migration record safety.
- Added a one-command asset pipeline orchestrator, SHA-256 manifest, geometry/UV/animation-reference validation and activity-driven runtime Builder animations.
- Updated AI provider setup and release docs with the new stateless Gemini request behavior.


## 0.17.0 — authored decisions, physical migration, market accounting and runtime models

- Added eight authored campaign scenes with three choices each; choices are persistent, journalled and affect legacy scoring. The final conclusion waits for the last chapter decision.
- Added twelve event-triggered side stories, each with three player choices and persistent one-time resolution.
- Added a J-key journal hub for campaign, story, side stories, quests, relationships, abilities, research, civilizations, households, history, legacy, supply and migration.
- Added safe physical migration materialization for household members when their original source chunk naturally loads and the destination spawn chunk is already loaded. No chunk is force-loaded; household members migrate independently.
- Connected daily market allocation/restocking to faction resource reserves, with bounded stock transfers and reserve-scarcity pricing; removed free inventory inflation.
- Added sixteen profession-specific Builder regalia silhouettes and six distinct guardian runtime armor silhouettes/proportions with procedural movement accents.
- Bounded provider HTTP response bodies to 64 KiB before JSON parsing.
- Extended offline release validation to guard the new campaign, side-story, UI, migration, market, art and AI integrations.
- Full Gradle/NeoForge compilation and Minecraft runtime verification remain outstanding; this is not an installable JAR.

## 0.16.0 — economy, household travel records, authored quests and expanded art export

- Added daily production/consumption stockpiles for five resource classes across civilization factions.
- Added scarcity/shortage tracking and connected market restocking to faction logistics; full reserve-backed accounting was completed in 0.18.0.
- Added `/ancientbuilders supply` and `/ancientbuilders migration` inspection commands.
- Added deterministic off-screen household travel-route records; physical materialization was completed in 0.18.0.
- Expanded the quest catalog to 51 entries.
- Expanded Blockbench exports with per-special-character and per-guardian silhouette rigs, environment props, and 30 editable named-character/boss animation clips.
- Extended release validation for geometry existence, skeleton structure and unique identifiers.
- Full Gradle/NeoForge build remained blocked by unresolved Gradle distribution DNS; no playable release was claimed.

## 0.15.0 — gameplay integration, AI memory and visual asset pipeline

- Added rescue/quest integration, ranked durable dialogue memories, provider cooldowns and generated character/boss visual assets.


## 0.25.0 — route resilience and recovery

- Added deterministic per-day caravan route incidents, bounded delays and recovery states across the three realms.
- Preserved all cargo through route incidents; delayed cargo remains included in inbound and aggregate reserve accounting.
- Exposed route status and delay counts in the Supply journal and caravan status output.
- Added deterministic settlement scarcity responses: conserve food during shortages and record aid requests during sustained critical scarcity.
- Exposed crisis response state in the Supply journal; aid is not counted as received until reserve transfers arrive.
- Added pure-Java regression coverage for deterministic route outcomes, delay limits, recovery, scarcity policy selection and bounded consumption.
