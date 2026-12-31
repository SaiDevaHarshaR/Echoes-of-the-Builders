# Round 19 implementation — 0.31.0

## Scope

This round closes three connected gaps in the v0.30.0 source: local terrain-aware route following, safer player-to-stockpile transfer planning, and a larger authored campaign/quest set. It does not claim global pathfinding, physical cargo delivery, crash-atomic accounting or the complete 100+ hour story.

## Local terrain-aware caravan routing

- Added `CaravanTerrainRoutePlanner`, a pure deterministic A* planner over safe terrain cells already sampled by its caller.
- Planner tie-breaking is stable; orthogonal/diagonal costs are explicit; height changes are penalised and bounded; diagonal corner cutting is forbidden.
- Expansion count and stored waypoint count are capped. The pure regression suite covers a wall requiring a detour, repeatability, blocked corners, unsafe elevation jumps and search-budget exhaustion.
- `PhysicalCaravanService` samples a maximum 289 columns in a local segment and checks `hasChunkAt` before heightmap access. Unloaded/unknown cells are not treated as traversable. If a safe route cannot be found, an existing marker waits and retries.
- The local segment is stored in shipment NBT. It is not a global route graph; it cannot plan through unloaded regions, build bridges, navigate water networks or use rails.
- The marker remains an empty minecart. Cargo remains exclusively in the abstract shipment record.
- Per-level actor work was reduced from 48 to 24 per pulse to leave additional headroom for the local A* sampling pass.

## Safer stockpile transfer planning

- Player deposit/withdraw now selects the nearest eligible designated/registered vanilla barrel.
- Both the player's ordinary 36-slot inventory and the selected barrel are copied before any mutation.
- A complete transfer is simulated, including component-aware stacking and slot capacity. The plan is then applied to one barrel and the player inventory.
- Armour/offhand are never eligible. One operation no longer spans multiple independently saved barrel block entities.
- This improves in-process consistency and prevents ordinary partial-loop updates, but Minecraft's player inventory and block-entity data are separate persistence boundaries. It is not claimed to be crash-atomic or exactly-once across disk interruption.

## Campaign and content

- Added twelve main campaign scenes / 36 decisions. Totals are 56 scenes / 168 decisions.
- Added twelve event-triggered optional stories / 36 choices. Totals are 80 side stories / 240 choices.
- Added thirteen quest definitions. The catalogue now contains 133 unique IDs.
- Requirements connect new chapters to existing route witness, structure contribution, diplomacy, family, production, stockpile, puzzle, archive and boss events.
- Campaign save schema advances to 6; previous decisions/scores and previous ending history are retained. The final gathering receives a new stable identity so the prior arc's gathering is not mistaken for the new one.
- The new story content does not reveal or settle the Builders' disappearance mystery.

## Regression and release checks

- Added the A* planner to Linux and Windows pure-Java smoke runners.
- Added regression cases for detour finding, deterministic path choice, diagonal corner blocking, elevation bounds and search expansion budget.
- Added source integration guards for loaded-only terrain sampling, bounded path planning, stockpile plan-before-commit semantics, campaign/quest/story counts and schema 6 migration.
- Latest offline checks: pure-Java regression passed; syntax parser covered 142 Java files; 79 JSON resources, 32 PNG textures and 71 generated visual outputs validated.

## Explicit remaining limits

- No world-scale route graph, cargo-bearing minecart, rails/bridges or cross-dimensional gateway travel.
- No crash-atomic exactly-once journal spanning player inventory, block-entity inventories and abstract reserve records.
- The campaign is a 56-scene authored spine, not the complete 100+ hour fully branching adventure.
- No successful Gradle/NeoForge build or in-game runtime acceptance is claimed until those commands and tests pass.
