# Round 13 implementation — 0.25.0

This round advances the settlement logistics layer without claiming that abstract routes are physical NPC transport.

## Caravan route incidents and recovery

- Each shipment stores its stable sequence ID, source/destination, realm, resource, cargo amount, departure/arrival day, route distance, delay count, route status and last processed day.
- Route incidents are derived from the world seed, shipment ID, in-game day, realm and distance. Reloading a world therefore does not reroll the same day.
- The Overworld has the lowest base delay chance; Nether and End routes are riskier. Long routes add a bounded risk modifier.
- A shipment can be delayed at most twice. A delayed route can recover on a later day; otherwise it continues to wait without destroying or duplicating cargo.
- Delayed cargo remains part of inbound and aggregate supply totals, so the planner does not dispatch replacement stock merely because a shipment is late.
- When a destination cannot accept all cargo, the remaining cargo stays in the saved shipment and retries after one in-game day.
- No route incident force-loads chunks, spawns fake caravans or moves unloaded NPCs.

## Scarcity response policies

- Added a pure deterministic scarcity policy selector: NORMAL, CONSERVE or SEEK_AID.
- Settlements conserve food during early scarcity and reduce consumption with bounded integer arithmetic.
- Sustained critical shortages record an aid request and its in-game day. The existing same-faction caravan planner can then move available stock; no stock is conjured.
- The Supply journal shows the current response policy. The system does not claim that aid was received until real reserve transfers arrive.

## Player-facing status

- The Supply journal displays shipment state and delay count.
- `/ancientbuilders caravans` reports the same saved route status and expected arrival day.

## Regression checks

- Pure-Java tests verify deterministic results, the two-delay cap, and the existence of both delay and recovery outcomes across a deterministic seed sample.
- Full offline release checks parse all Java sources, validate JSON/PNG assets, verify the 71-output visual manifest, and enforce integration guards.

## Remaining gates

- Physical producer sites, real container-backed storage, and visible caravan entities remain future work.
- Full NeoForge compilation, client/server launch, GameTests, save migration and performance profiling still require a network-enabled Minecraft build environment.
