# Round 21 implementation — 0.32.0

## Scope

This release improves execution correctness for physical route markers and unifies physical stockpile snapshot writes. It deliberately does not claim cargo-bearing transport, world-scale routing, crash-atomic resource accounting, full campaign completion or Minecraft runtime acceptance.

## Caravan movement: execute, do not just plan

- The planner retains every adjacent safe waypoint. The physical service moves the marker to the next waypoint only, and calculates yaw from its current cell toward that next step.
- Distant targets are divided into local goals with a maximum Chebyshev span of 12 blocks. Each local A* query remains within the 289-cell sample budget, and after reaching a segment the next segment is computed from the cart's actual position.
- Route plans are reused only while the saved path is fresh, the target has not drifted beyond the configured bound and waypoints remain. Changed, unloaded or unsafe waypoints invalidate the saved segment.
- A blocked route uses a 100-tick retry cooldown. A server-session tick reset triggers an immediate retry rather than treating a saved future tick as a valid cooldown.
- Safe-column sampling also rejects known contact hazards: fire, soul fire, cactus, sweet-berry bushes, wither roses, magma blocks, campfires, powder snow and pointed dripstone. This supplements collision/fluid checks; it is not a complete danger model for every modded block or environmental effect.
- If the shipment's previous actor UUID cannot be found and its recorded position is in an unloaded chunk, no replacement is spawned. Minecraft is allowed to load the old entity first. If the recorded chunk is loaded and the entity is actually missing, a replacement is created from the last physical position and the route resumes. Recovery count is saved.
- The actor is still an empty vanilla minecart. It does not carry items, run on rails or form a global route graph. Unloaded terrain is never force-loaded or assumed safe.

## Stockpile snapshot consistency

- `SettlementStockpileAuditService.recordCompleteSnapshot` is the shared write path for a scheduled audit and a successful player transfer refresh.
- Resource totals, stack count, total item count, stale status, observation tick, revision, fingerprint and previous fingerprint update together.
- Fingerprint changes increment a capped revision; unchanged observations retain the current revision.
- Any incomplete scan preserves the last complete snapshot and marks it stale. This improves observability but does not make player and barrel saves a crash-atomic transaction.

## Content and compatibility

- Content remains at **141 unique quests**, **64 campaign scenes / 192 persistent decisions**, **88 optional stories / 264 choices**, and **14 physical production recipes**.
- Campaign save schema 7 preserves earlier choices, legacy scores and ending history. No lore truth about the Builders' disappearance is introduced.

## Verification

- Pure-Java tests cover deterministic A* detours, adjacent waypoint continuity, blocked corners, height limits, search budget, a long 100×50-block route divided into bounded segments, monotonic progression, target drift, route expiry, unloaded-entity deferral and the hazardous-block exclusion policy.
- Release checks: 144 Java files syntax-parsed; 79 JSON resources; 32 PNG textures; 71 generated visual outputs; quest/story/campaign/recipe integration guards passed.
- Asset pipeline validates 30 clips, 10 animation files, 29 geometry files, six guardian variants, four named residents and 16 regular residents.

## Remaining limits

- Physical minecarts remain empty visual markers. Actual cargo transport needs a durable handoff design that prevents duplication/loss when entities unload, players interrupt saves or destination storage is full.
- No world-scale route graph, rail/bridge/water network or cross-dimensional gateway travel.
- Player-to-stockpile transfers are planned in memory and committed to one barrel, but are not crash-atomic across player and block-entity saves. A durable write-ahead/recovery journal is still required before claiming exactly-once accounting.
- The authored campaign remains below the complete 100+ hour branching adventure; bespoke boss arcs and exhaustive path/ending tests remain.
- NeoForge compilation, JAR inspection, client/server launch, GameTests, save migration and performance profiling on the 8 GB target PC remain unverified because Gradle bootstrap DNS failed before compilation.
