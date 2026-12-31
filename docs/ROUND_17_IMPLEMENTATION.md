# Round 17 implementation — 0.29.0

## Scope

This round targets the physical-economy gap between abstract faction reserves and settlement objects. It adds explicitly registered physical stockpiles and bounded resident work orders while preserving the existing separation between physical container contents and abstract reserve/caravan ledgers. It also adds campaign/quest coverage for the new interactions.

## Registered settlement storage

`SettlementStockpileRegistry` stores registration by dimension and packed block position, with a stable settlement-record key. A registration is accepted only when:

- the player is within six blocks of the target;
- the target chunk is already loaded;
- the block is a vanilla barrel with a `Container` block entity;
- a known settlement in the same dimension is within 64 blocks;
- the barrel is not already an authored prefab stock site or assigned to another settlement;
- the settlement has fewer than sixteen extra registered barrels.

Only the registering player or a server operator can unregister the barrel. A registry change invalidates the settlement's cached infrastructure survey and marks the physical-stock snapshot stale. It does not move, empty or alter the barrel's contents. Nearby unregistered containers remain outside the settlement stockpile.

Commands:

```text
/ancientbuilders stockpile register <x> <y> <z>
/ancientbuilders stockpile unregister <x> <y> <z>
/ancientbuilders stockpile deposit <food|timber|stone|metal|arcane> <1..64>
/ancientbuilders stockpile withdraw <food|timber|stone|metal|arcane> <1..64>
```

The registration command explicitly designates a barrel for settlement use. The registration owner controls unregistering; the stockpile itself is shared settlement storage, not a private lockbox.

## Home workstations

All eight generated houses now receive a supplementary crafting table at a separate interior coordinate. Existing central beds and designated barrels are not overwritten. The coordinate contract in `SettlementInfrastructureLayout` lists the eight new stations, so the loaded-chunk infrastructure survey and worksite search agree with world generation. Resident searches remain local and bounded rather than scanning a large settlement radius.

## Resident production

`ResidentProductionPlanner` defines ten occupation-specific input/output recipes. Each recipe uses vanilla item identifiers and a vanilla-compatible ingredient/output combination. `ResidentProductionService` only executes when:

- the Builder is in the appropriate work role;
- the current block matches the recipe's required station;
- a same-dimension settlement can be found;
- a designated stockpile barrel is already loaded;
- all recipe ingredients are present in that one barrel;
- the Builder's cooldown and daily batch limit allow a work order.

The production operation snapshots a single barrel into copies, calculates input deductions, then computes output capacity against the post-deduction slot plan. Only after all checks pass are the planned slots applied to the same container and `setChanged()` called. This avoids partial multi-container recipes and avoids rejecting a full barrel when the ingredients themselves free the required output slots.

The first batch is eligible immediately. Later batches need at least 1,200 server game ticks since the previous successful batch; each Builder is capped at six batches per in-game day. A nearby player receives a server-validated `ITEM_PRODUCED` event. Persistent per-settlement and per-role production totals are shown by `/ancientbuilders infrastructure` and in the journal Supply page. This is a mod-defined bounded work order executed against a vanilla barrel; it is not the player opening a crafting grid and is not a claim that the vanilla crafting screen was operated.

Growers and Herbalists retain their physical vanilla crop/berry harvest and regrowth behaviours. The remaining social, exploration and diplomacy roles keep their non-item work cycles where a real item recipe would not be meaningful.

## Campaign/content integration

- 36 main campaign scenes and 108 persistent chapter decisions.
- 116 quest definitions, including registered-stockpile and resident-workshop objectives.
- 60 optional side stories and 180 choices.
- Campaign schema version 4 preserves previous choices/scores and the earlier arc's ending history.

The long-form 100+ hour authored campaign, bespoke branch-specific boss arcs and exhaustive path testing are still unfinished. The Builders' disappearance mystery remains unresolved.

## Verification

Passed in this source environment:

- `./scripts/model-record-smoke-test/run.sh`
- `SKIP_GRADLE_BUILD=1 ./scripts/release-check/release-check.sh`
- `python3 scripts/build_asset_pipeline.py --validate-only`

The checks cover production input/output policies, cooldown boundaries, daily limits, home worksite coordinate contracts, survey invalidation, integration events, Java syntax parsing, JSON/PNG resources and the generated visual asset manifest.

The parser does not type-check Minecraft/NeoForge APIs. A full `./gradlew --no-daemon clean build` attempt failed before compilation because DNS could not resolve the official Gradle distribution hosts. No installable JAR or in-game behaviour is claimed as verified.

## Deliberate remaining boundaries

- Physical stockpiles remain separate from abstract reserve ledgers. There is no crash-safe accounting bridge, no automatic reconciliation of external hopper movement, and no ownership/locking model for container contents.
- Production is bounded to one already-loaded barrel per batch. It does not coordinate a multi-barrel recipe transaction.
- The visible caravan minecart remains an empty route marker. Cargo is still held in the saved shipment ledger; route movement is not a terrain graph, rail system or cross-dimensional gateway.
- NeoForge compilation, client/server launch, GameTests, save migration and target-PC performance profiling remain release gates.
