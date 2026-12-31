# Round 16 implementation — 0.28.0

## Scope

Round 16 connects persistent reserve shipments to a visible, best-effort in-world route actor, extends the resident work loop for non-producer professions, and improves route telemetry. It does not claim fully physical cargo delivery, rail/pathfinding simulation, or a completed 100+ hour campaign.

## Visible caravan actors

`PhysicalCaravanService` reads the saved `settlement_logistics_transit:global` shipment ledger. For a shipment in the currently loaded dimension, it derives route progress from persisted departure and arrival game times and samples a deterministic straight-line X/Z position between saved settlement centres. It checks `ServerLevel.hasChunkAt` before reading the terrain heightmap. It never requests a chunk ticket or accesses terrain in an unloaded chunk.

The service creates an empty vanilla minecart as a visible marker, names it with faction/resource/amount context, and saves its UUID in the shipment record before adding the entity to the level. The entity is tagged with the stable shipment sequence ID, made invulnerable/silent, and player interaction/attacks are rejected so the marker cannot be ridden or farmed for minecart drops. On entity join (including natural chunk reload), a validation hook compares the marker tag and UUID against the current shipment. Stale, duplicated, completed, cancelled or compacted actors are discarded. Delivery and reserve withdrawal also discard the matching loaded cart.

Important boundaries:

- The minecart is empty. The persistent shipment record is the sole cargo ledger, so the cart cannot duplicate or independently deliver resources.
- Route motion is a straight-line interpolation between settlement centres, with the current loaded terrain's heightmap supplying Y. It is not terrain-aware A*, a rail network, bridge construction, obstacle avoidance or a horse/NPC caravan.
- A cart is created or repositioned only when its current route sample lies in an already loaded chunk. Unloaded route portions are not force-loaded; a marker may be recreated when its route naturally becomes loaded.
- The current route system is same-dimension only. No Nether/End gateway semantics are inferred.
- Actor physics/rendering and duplicate rejection still require an actual NeoForge client/server test.

## Route telemetry

The Supply journal and `/ancientbuilders caravans` now display percent travelled and estimated remaining in-game days using the saved departure/arrival game-time values. A player within 24 blocks of a visible marker receives a one-time persistent `CARAVAN_WITNESSED` event per shipment; this advances the `Witness on the Road` quest and contributes to exploration/harmony legacy scores. Old records without those fields fall back to their day-based ETA. The pure route helper clamps invalid/out-of-range progress and exposes deterministic progress, remaining ticks and remaining days for regression tests.

## Resident occupation work

Non-producer occupations now perform a visible, non-destructive station-work cycle at an occupation-compatible site. The cycle uses a bounded set of particles and hand animation; it does not create items, claim that crafting/smelting occurred or debit materials. Scouts may use their waypoint fallback. Worksite lease renewal prevents simultaneous Builders crowding the same work position.

Each Builder/occupation records at most one witnessed work-order milestone per in-game day. The saved record includes occupation, dimension, position, last game time and bounded total count. Nearby players receive the `WORK_ORDER_COMPLETED` event, supporting the `The Work of Many Hands` quest. Existing Grower and Herbalist loops remain real block modifications with vanilla loot and `mobGriefing` checks.

## Regression coverage

The pure-Java smoke suite covers:

- Persisted-time route progress at start, midpoint and arrival.
- Clamping before departure and after arrival.
- Percentage and remaining in-game day calculations.
- Straight-line sample geometry and horizontal distance.
- The new work-order quest objectives and event filtering.
- Deterministic mapping of each known occupation to a campaign legacy score, with unknown-role rejection.

The release validator checks persistent actor IDs, stable shipment tags, chunk check ordering, arrival/delay ETA integration, actor cleanup, once-per-shipment witness recording, station work events and `mobGriefing` boundaries.

## Verification boundary

Offline smoke tests, Java syntax parsing, JSON/PNG validation, the visual asset manifest and source integration guards pass. They do not type-check the new Minecraft/NeoForge entity/event APIs. The Gradle distribution bootstrap could not resolve the official Gradle hosts in this environment, so NeoForge compilation, JAR generation, entity rendering/physics, GameTests and in-game acceptance remain unverified. The package is source, not an installable JAR.
