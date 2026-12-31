# Round 22 implementation — 0.33.0

## Scope

This milestone prioritises transaction safety and route quality over adding more catalogue counts. It follows source milestone 0.32.0 and keeps the existing story canon, chapter save schema and resource counts unchanged.

## 1. Bounded SavedData capacity is now observable

`LivingSocietyData.put` previously returned `void` and silently ignored a new key when the 60,000-record map was full. That made it possible for an item transaction to mutate a barrel/player inventory after the supposed PREPARED record had not actually been stored.

The API now returns `boolean`, and the store exposes `canPut`, `canFitNewRecords`, `contains`, `recordCount`, `remainingCapacity` and `maximumRecordCount`. A pure `BoundedRecordCapacityPolicy` is covered by the smoke suite. Existing callers may continue to ignore the return value, but critical inventory mutation paths check it.

## 2. Player transfer recovery journal

Before applying a deposit/withdrawal plan, the server stores one PREPARED journal record containing:

- player UUID, dimension, settlement and exact barrel position;
- operation, resource and item amount;
- slot-order fingerprints for player inventory and barrel before the transfer;
- planned after-state fingerprints for both endpoints;
- fingerprint format version and creation tick.

On reconnect or a repeated transfer touching the same player/barrel pair, the current endpoint fingerprints are compared with the recorded before/after states. Both-before is safely aborted; both-after is recovered committed; unavailable endpoints remain waiting; mixed or unknown states become REVIEW_REQUIRED and block another transfer. `/ancientbuilders stockpile journal` shows unresolved history and record-store capacity. Operators can acknowledge a reviewed entry, but acknowledgement changes no items.

## 3. Resident production recovery journal

Each recipe batch now reserves a PREPARED journal and a settlement-production idempotency marker before consuming ingredients. The capacity preflight reserves the new journal, marker and any missing Builder/settlement records together. If those records cannot fit, production does not mutate the barrel.

After a restart, a loaded barrel matching its recorded before-state marks the batch aborted. A barrel matching the planned after-state allows the Builder progress and settlement production counters to be replayed at most once through the idempotency marker. A changed-again, unknown or unavailable inventory never triggers speculative repair; unknown states require operator review and unavailable inventories defer recovery. Terminal journal and marker entries are pruned together so the idempotency map remains bounded.

## 4. Terrain-weighted local A*

Each sampled route cell carries a non-negative traversal cost from `CaravanTerrainTraversalPolicy`. Prepared dirt paths, gravel and selected stone surfaces are cheaper than difficult terrain such as soul sand, mud or honey. A* adds the surface penalty to each step. Its octile heuristic remains a lower bound because all added traversal costs are non-negative. The route remains bounded to naturally loaded local terrain and retains hazard exclusion, diagonal corner checks, elevation limits, adjacent waypoint execution and local segment reuse.

## 5. Validation

The full offline release check passes:

- Pure-Java regression tests, including transaction classification, idempotency policy and record capacity;
- Java syntax parsing for 148 source files (not a Minecraft API type-check);
- 79 JSON resources, 32 PNG textures and 71 generated visual outputs;
- integration guards for stockpile/production journals, fail-closed capacity, terrain-weighted A* and existing feature counts.

The full Gradle bootstrap still fails before compilation because DNS cannot resolve `downloads.gradle.org` or `services.gradle.org`. No JAR or in-game validation is claimed.

## Explicit limitations

- Minecraft player inventory, chunk block entities and SavedData are stored through separate persistence paths. The journal classifies recoverable states but does not make them one atomic disk transaction.
- Mixed/unknown states require an operator to inspect the inventories. The mod does not automatically create, delete or move items during acknowledgement.
- Caravan minecarts remain empty visual route markers. Physical cargo, world-scale routing, rail/bridge/water semantics and cross-dimensional gateways are still unfinished.
- The 64-scene story is not the complete 100+ hour branching campaign; bespoke boss arcs and full path acceptance remain unfinished.
