# Round 23 implementation — 0.34.0

## Physical cargo caravans

This milestone adds a separate physical-item transport path. It does not reinterpret the existing abstract reserve shipments as physical stock.

### Dispatch

- A player runs `/ancientbuilders stockpile destinations` to view stable, one-based settlement indices in the player's current dimension.
- The player stands within six blocks of a loaded, designated or explicitly registered settlement barrel.
- `/ancientbuilders stockpile dispatch <destination_index> <item_id> <amount>` accepts 1–64 items. The source barrel must contain that exact registered item in sufficient quantity; the destination must be a different settlement belonging to the same faction and dimension.
- `PhysicalCargoManifestPlanner` performs an all-or-nothing, deterministic extraction plan across source slots. It rejects insufficient stock or a manifest that cannot fit into the cargo container before changing the barrel.
- A persistent dispatch journal and shipment record store the exact `ItemStack` manifest plus source before/after fingerprints before the source inventory is changed.
- The source barrel is changed, re-fingerprinted, and verified. An unknown or mixed state is frozen for review; the system does not create a cart until the source debit is verified.

### Physical carrier and route

- The carrier is a vanilla `MinecartChest`, not the prior empty visual marker. Its container is populated from the persisted, registry-aware `ItemStack` manifest.
- It receives a stable UUID, shipment tag, custom name, invulnerability and no-gravity movement. Player interactions and attacks are cancelled to prevent riders or manual extraction from bypassing the journal.
- Route segments use the existing deterministic, bounded A* planner and terrain safety/traversal policies. Samples are read only after `ServerLevel.hasChunkAt`; no chunk tickets or forced chunk loads are requested.
- The carrier advances through adjacent safe waypoints, one bounded local segment at a time. It waits when the next safe route or destination chunk is not naturally loaded.
- An unloaded saved actor is allowed to load before recovery creates a replacement. A missing actor is recreated only after the source debit has been verified against the source before/after fingerprints.

### Delivery and recovery

- Delivery is permitted only at the persisted destination position when it is still a designated/registered vanilla barrel in the recorded destination settlement.
- The full cargo manifest is planned against a copy of the destination barrel. If the entire manifest cannot fit, the carrier waits without partial insertion.
- A delivery journal records cargo and destination before/after fingerprints before either inventory is changed. The destination is updated, the carrier container is cleared, and both endpoints are classified.
- Both-after is committed; both-before can be safely retried; mixed/unknown or unavailable endpoints are not automatically repaired. The carrier and endpoint remain blocked for review where needed.
- A source barrel with an unresolved debit cannot be reused for another dispatch. A destination with an unresolved delivery review cannot accept another shipment until reviewed.
- A successful delivery advances `CARGO_DELIVERED` quest/campaign progression for the original owner when that player is online.

### Commands and journal

```text
/ancientbuilders stockpile destinations
/ancientbuilders stockpile dispatch <destination_index> <item_id> <amount>
/ancientbuilders stockpile cargo
```

The Supply journal now reports actual physical item cargo separately from abstract reserve transfers, including items in transit/awaiting handoff, completed deliveries, unresolved reviews and recent source-to-destination transfers.

## Campaign and catalogue

- Main narrative: 72 authored scenes / 216 persistent decisions.
- The eight cargo/settlement chapters are `A Cargo That Arrives`, `The People at the Receiving End`, `What Cannot Be Carried`, `A Route Kept Open`, `The Cost of Repair`, `A Ledger Everyone Can Read`, `A Meeting Beyond the Storehouse` and `The Roads We Leave Behind`.
- Campaign schema 8 preserves earlier choices, legacy scores and prior arc ending history. The disappearance mystery remains unresolved.
- Quest catalogue: 144 unique authored definitions, including `the_first_physical_delivery`, `the_long_road_courier` and `the_storehouse_between_us`.
- Optional side stories remain at 88 / 264 choices.

## Pure-Java policies and regression checks

New pure helpers:

- `PhysicalCargoManifestPlanner`: exact, stable, all-or-nothing slot extraction bounded by requested count and cargo slot capacity.
- `PhysicalCargoShipmentPolicy`: source-debit fingerprint classification and endpoint-lock policy.

The Linux and Windows regression launchers compile both helpers. Assertions cover insufficient stock, too many source slots, exact 64-item extraction, waiting for unavailable source, before/after/unknown source states, source lock lifetime and destination review locks.

## Explicit limitations

- Physical shipments are currently same-dimension and same-faction. The source and destination are designated/registered vanilla barrels.
- Routing remains bounded local A* through naturally loaded terrain. There is no world-scale graph, explicit rail/bridge building system, water navigation or cross-dimensional gateway routing.
- Chest minecarts are moved by the bounded route executor rather than vanilla rail physics; this is a physical item carrier, but not a complete railway logistics simulation.
- Minecraft persists player/entity, block-entity and SavedData through different save systems. Fingerprint journals classify known states and freeze ambiguous ones; they do not create a true cross-file atomic transaction or reconstruct arbitrary mixed states. An operator must inspect mixed/unknown states.
- No NeoForge compile, client launch, dedicated-server launch or GameTest is claimed until the full Gradle build can complete. Source syntax parsing and pure-Java policy tests are not a Minecraft API type-check.

## Validation record

The release checklist requires the pure-Java tests, Java syntax parser, JSON/PNG/visual asset validation, integration guards, ZIP integrity and SHA-256. A successful `./gradlew --no-daemon clean build`, client/server launch, cargo interruption tests and target-PC performance acceptance remain separate gates.
