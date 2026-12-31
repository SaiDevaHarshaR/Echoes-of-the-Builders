# Round 24 implementation — 0.35.0

## Cargo source and destination correctness

- Source selection now receives the requested destination before scanning candidates. It filters out the destination settlement and every settlement in another faction before applying proximity and exact-item quantity checks. A nearby but ineligible barrel can no longer mask a farther eligible source.
- Destination selection inspects only loaded designated/registered barrels through `SettlementStockpileRegistry.containers`, while retaining unloaded registered locations without opening their chunks.
- The pure `PhysicalCargoDestinationPolicy` chooses a loaded barrel that can accept the complete manifest first, then an unloaded endpoint, and only then a loaded endpoint that may gain capacity. Review-locked endpoints are excluded; stable position keys break ties.
- A destination with no eligible endpoint refuses dispatch before the source barrel is changed.

## Manifest integrity during physical transport

- When a persisted manifest is materialised into a chest minecart, the complete cargo-container fingerprint is saved with the shipment.
- Every active travel pulse compares the loaded cart container with that fingerprint. A hopper or external-mod mutation changes the fingerprint and moves the shipment to `CARGO_REVIEW_REQUIRED`; mutated cargo is never silently reported as the original full manifest.
- Delivery repeats the integrity check before planning the destination insertion.
- A PREPARED delivery journal is handled first. This exception is essential: if the server stopped after the destination was updated or the cart was cleared, the recorded cargo/destination before/after states must decide whether the transfer committed or needs review. The live manifest check must not misclassify that legitimate interrupted handoff.
- If a missing entity has to be reconstructed, the restored manifest must match the persisted cargo fingerprint. A mismatch is frozen for operator inspection.

## Endpoint interaction protection

- Direct player right-click interaction with a source barrel whose debit is unresolved is blocked.
- Direct player right-click interaction with a destination barrel whose delivery journal is PREPARED or in review is blocked.
- The route safety policy treats hopper blocks as unsafe route surfaces to reduce automatic extraction from a chest minecart.
- Physical cargo carts now persist the bounded local A* waypoint list and cursor. The next step is reused for up to 200 ticks only when the cursor's previous cell still matches the actor, the waypoint is adjacent, its chunk remains loaded and the current surface still matches the saved height. A changed/unloaded next step invalidates the segment and triggers bounded replanning. This avoids resampling the full local route window at every movement pulse.
- A unified endpoint-lock check prevents a barrel with an unresolved source debit from being selected as another shipment's destination, and prevents a barrel with a prepared/reviewed destination handoff from being selected as a source. Invalid loaded prefab positions are not treated as unloaded endpoints.
- Vanilla redstone/hopper automation and arbitrary modded container mutation cannot be universally intercepted by this event guard. Their effects are detected by fingerprints and may require manual review; no claim of full atomicity is made.

## Regression and integration coverage

- `PhysicalCargoDestinationPolicy` tests loaded-capacity preference, unloaded fallback, full-loaded fallback, deterministic ties and review-lock exclusion.
- `PhysicalCargoShipmentPolicy.manifestMatches` tests exact match, changed inventory and missing fingerprints.
- Existing manifest extraction, source-debit classification, source/destination lock, route and transaction-journal tests remain in the pure-Java suite.
- Release guards verify same-faction/different-settlement filtering, destination policy integration, persisted manifest fingerprints, PREPARED journal bypass and player barrel interaction protection.

## Current package limitations

- Same-dimension/same-faction endpoints only; no world-scale transport graph, rails/bridges/water simulation or cross-dimensional gateways.
- Chest minecarts carry real items but are moved by bounded waypoint execution, not vanilla rail physics.
- Journals classify known inventory fingerprints; Minecraft still persists player, entity, block-entity and SavedData state separately. Arbitrary mixed states require review.
- No full NeoForge build/runtime acceptance is claimed until Gradle can bootstrap and the client/server/GameTests run successfully.
