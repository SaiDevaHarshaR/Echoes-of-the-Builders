# Round 10 — Off-screen autonomy and settlement logistics (0.23.0)

## Added

- `OffscreenDecisionPlanner`: pure deterministic daily personal-goal selection using world seed, resident UUID, day, occupation/personality and faction snapshot.
- `OffscreenAutonomyService`: server-saved personal goals, activity/category/reason, goal streak, bounded recent history, 256 decisions per in-game day and rotating fairness cursor. Loaded entities and missing dimension levels are skipped.
- Off-screen social events update an existing relationship edge and selected memories for both residents; faction research, diplomacy, defence and stable-supply stewardship focus can affect bounded faction records.
- `SettlementCaravanPlanner`: deterministic population-weighted stock balancing with hard cargo limits and 1–7 in-game-day travel times. Committed inbound cargo counts toward destination stock, but only physical ledger stock can be dispatched.
- `CivilizationSettlementLogisticsService`: settlement-local reserve ledgers, saved in-transit shipments, delayed arrivals, bounded history and aggregate reserve accounting that includes pending cargo.
- Successful inventory donations update the nearest settlement ledger only for the accepted, capacity-fitting whole-item quantity.
- `/ancientbuilders autonomy`, `/ancientbuilders caravans` and expanded journal Supply information, including up to four pending route endpoints per faction with arrival days. Society record capacity is 60,000 to accommodate resident decision records beside the wider living-world state.

## Safety and scope boundaries

- No off-screen chunk loads, entity spawns, block edits, physical travel, harvesting, crafting or combat are simulated.
- Caravan shipments are abstract SavedData records. They are not visible carts or NPCs and do not touch physical inventories.
- Shipment travel time is deterministic and bounded; route ambushes/loss, interruption/recovery and player escort behaviour are not implemented.
- All resource movement debits one reserve and credits the same cargo on arrival; cargo in transit remains included in the faction aggregate to avoid duplication or disappearance.

## Verification

- The pure-Java smoke runner now checks deterministic decision results, hard food/security priority under adversarial personality traits, travel bounds, route limits, pending-inbound anti-duplication, physical dispatch limits, nonnegative balances and exact reserve conservation after applying planner output.
- The offline release suite parses all Java files, validates JSON and PNG assets, checks generated asset manifests and runs source-level integration guards.
- Minecraft/NeoForge compilation and runtime behaviour are not claimed until `./gradlew clean build` and client/server acceptance tests pass.
