# Round 18 implementation — 0.30.0

## Scope

This milestone targets physical stockpile observability and wider occupation-linked production. It does not claim crash-safe inventory transactions, cargo-bearing caravans, terrain-aware pathfinding, or a complete 100+ hour story.

## Physical stockpile audit

- Added `StockpileSnapshotPlanner`, a pure deterministic reducer for designated barrel contents. It records item identifiers, stack counts, resource classification, aggregate totals and an order-independent FNV-1a fingerprint.
- Resource totals are capped at 4,096 each, observed stack count at 100,000 and aggregate item count at 1,000,000. Non-resource items still contribute to total observed items and fingerprint.
- Added `SettlementStockpileAuditService`, which audits one settlement per scheduler pass at a 200-tick cadence. It inspects designated/registered containers only after `hasChunkAt` succeeds.
- A snapshot is replaced only when all relevant positions are loaded. Partial scans retain the prior complete totals and mark the observation stale.
- Fingerprint changes increment a bounded revision. A changed snapshot can record `STOCKPILE_AUDITED:changed` for nearby players, which connects to campaign and optional-story progression.
- Added a status view under `/ancientbuilders stockpile status` and supply-journal physical stock information.
- Added an immediate registry-removal hook for registered barrel break events. A subsequent loaded-position prune removes registrations whose block has been replaced. Unloaded positions are retained rather than guessed empty.
- Added a server-session-aware audit clock. Reopening a world resets the audit scheduler without discarding the last known complete snapshot. The server reference is weak to avoid retaining stopped server instances.

## Production and content

- Expanded the pure production planner from ten to fourteen occupation recipes, all using vanilla ingredient/output identifiers.
- Added Scout arrow production, Scholar compass production, Envoy banner production and Trader golden-apple production; Weaver output now matches the vanilla three-carpet recipe from two wool.
- The production transaction plans input deductions and output capacity against private stack copies, then commits all slot changes to one loaded barrel. It remains bounded per Builder/day and does not mutate abstract reserves or caravan records.
- Added eight main campaign scenes / 24 decisions, eight optional side stories / 24 choices and four quests. Totals are 44 scenes / 132 decisions, 68 side stories / 204 choices and 120 quests.
- Campaign schema 5 migrates previous progress without deleting chapter choices/scores, retaining the previous ending as history while opening the expanded arc.

## Regression and release checks

- Added stockpile snapshot order-independence, changed-contents detection, resource-cap, total-item and null-entry tests.
- Added audit clock tests for new-session reset, same-session cadence, tick rollback and invalid intervals.
- Added integration guards for 200-tick cadence, stale partial views, block break/replacement cleanup, quest/story wiring, status command and recipe count.
- Linux and Windows smoke-test runners compile the pure planners.
- Offline release check reports 140 Java files parsed, 79 JSON resources, 32 PNGs and 71 visual manifest outputs validated.

## Explicit remaining limits

- Barrel snapshots are observations, not a transaction protocol with abstract reserves. Hoppers and external inventory changes are detected at the next complete audit; no automatic reserve conversion occurs.
- A crash between container and SavedData persistence has not been proven exactly-once. Do not call this crash-safe accounting.
- Visible caravans remain empty route markers; cargo is still the persisted shipment record.
- The campaign is still a structured 44-scene spine rather than the complete 100+ hour branching narrative.
- Gradle/NeoForge build and Minecraft runtime acceptance remain mandatory.
