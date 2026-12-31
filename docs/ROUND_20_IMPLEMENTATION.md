# Round 20 implementation — 0.31.0 continuation

## Scope

This continuation closes an execution gap in the local A* caravan path introduced in Round 19, unifies stockpile snapshot accounting, and expands the authored campaign/quest catalogue. It does not claim physical cargo delivery, a world-scale route network, crash-atomic item accounting, the full 100+ hour story or Minecraft runtime verification.

## Physical caravan route execution

- The A* planner retains every adjacent safe waypoint. `PhysicalCaravanService` advances to `waypoints().get(1)` rather than jumping directly to the final route point; yaw follows the next step.
- Distant route targets are divided into bounded local goals using `CaravanRoutePlanPolicy.nextSegmentTarget`. Each local A* sample remains inside the 289-cell limit and only reads naturally loaded terrain. After a segment ends, the next segment is planned from the cart's actual position.
- Fresh plans are reused only while their age, target drift and remaining-waypoint bounds remain valid. A terrain change/unloaded waypoint invalidates the plan. Blocked paths respect a retry cooldown, with an immediate retry when the persisted server tick is from a previous session.
- A shipment with a saved actor UUID is not re-materialized at the current abstract progress point while its previous entity chunk is unloaded. The service waits for that chunk to load. If the old chunk is loaded and the saved entity is absent, the marker is recreated from its last recorded position and route movement resumes. Recovery count is persisted.
- The actor remains an empty visual minecart. The shipment ledger remains the only abstract cargo/reserve source of truth. The route graph is local and cannot plan through unknown/unloaded regions, create bridges/rails or cross dimensions.

## Stockpile snapshot consistency

- Added a shared `recordCompleteSnapshot` path for scheduled physical audits and successful player inventory transfers.
- Physical resource totals, stack count, total item count, stale flag, observation tick, revision, fingerprint and prior fingerprint are now updated together.
- A changed fingerprint increments the revision within a bounded range; an unchanged fingerprint preserves the revision.
- Partial scans still retain the previous complete snapshot and mark it stale. Physical barrel contents remain separate from abstract reserve ledgers and in-transit shipment totals.
- This is consistent observation, not a durable write-ahead transaction across player and block-entity saves.

## Campaign/content

- Current total is **64 main campaign scenes / 192 persistent decisions**, **88 event-triggered side stories / 264 choices**, and **141 unique quest definitions**.
- Campaign schema 7 preserves earlier choices, legacy scores and previous ending history. A new final-gathering identity prevents a prior arc's gathering from satisfying the newer arc.
- New chapter requirements are connected to caravan witnesses, stockpile registration/audits/withdrawals, item production, work orders, diplomacy, boss resolutions, rescue/family and discovery milestones.
- Story text remains spoiler-neutral; the Builders' disappearance mystery is deliberately unresolved.

## Regression and release checks

- Pure-Java suite covers distant 100×50-block trip segmentation, bounded per-segment span, monotonic movement toward the target, exact short-goal retention, and saved-entity wait policy.
- Route tests cover deterministic A* detours, adjacent waypoint steps, diagonal corner rejection, elevation bounds, expansion caps, route expiry/target drift and blocked-route retries.
- Integration guards verify shared snapshot writer usage, loaded-only terrain checks, saved-actor deferral and current campaign/story/quest catalogue sizes.
- Offline release check: pure-Java regression passed; Java syntax parser covered 143 files; 79 JSON resources, 32 PNG textures and 71 generated visual outputs validated.

## Explicit remaining limits

- Minecart markers carry no physical cargo. Implementing cargo must include a robust handoff/recovery design that cannot duplicate items when entity chunks unload or saves are interrupted.
- No world-scale route graph, bridge/rail/water semantics or cross-dimensional gateways.
- Stockpile transfer is not crash-atomic across player inventory and block-entity persistence; a recoverable write-ahead journal is still needed before claiming exactly-once semantics.
- The 64-scene campaign remains smaller than the complete 100+ hour branching adventure; bespoke boss arcs and path/ending acceptance remain.
- The current environment could not bootstrap Gradle because official distribution hosts were unresolvable. NeoForge compilation, client/server launch, GameTests, save-migration acceptance and 8 GB performance profiling are not claimed.
