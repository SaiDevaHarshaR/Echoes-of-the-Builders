# Local release acceptance checklist

This package is **source milestone 0.36.0**, not a verified installable mod. A real Minecraft/NeoForge type-check and runtime test are still mandatory.

## 1. Build environment
- Windows 10/11 64-bit or supported Linux/macOS.
- JDK 21 selected (`java -version`, `javac -version`).
- Network access to Gradle and Minecraft/NeoForge artifact repositories.
- Keep 10–15 GB free during initial setup if possible.

## 2. Offline source/resource checks
```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\release-check\release-check.ps1 -SkipGradleBuild
```

Or on Linux/macOS:
```sh
SKIP_GRADLE_BUILD=1 ./scripts/release-check/release-check.sh
```

A Java syntax parse is not a Java type-check against Minecraft/NeoForge.

## 3. Build and launch
```powershell
.\gradlew.bat clean build
.\gradlew.bat runClient
.\gradlew.bat runServer
```

Confirm title screen, registries, render layers, model textures and dedicated-server startup are clean.

## 4. In-game acceptance
- Use **J** to open all 20 journal sections. Test compact and wide windows, keyboard navigation, high-contrast/larger-text modes, atlas and relationship-node selection, refresh and scrolling. Verify all controls in survival and on a dedicated server.
- Test all 72 chapter scenes and their three choices through both journal buttons and commands; confirm deferred decisions, one-time selection, journal records, legacy score and final gate.
- Trigger each of the 88 side stories and test all three choices; confirm they unlock once and persist after reload.
- Test all thirteen abilities, including unlock requirements, effect duration, individual cooldowns, dimension changes and death/reload persistence.
- Test the 20-character canon roster, Indra's three-stage questline, Airavata's four-tusk model and Indra-only riding rule, the Vajra's creative-only no-power boundary, Reuben's pig follow behaviour, and all Story Mode / Order character models.
- Complete the campaign gate before testing the Herobrine–Dreadlord war; inspect both nine-division / ten-general ledgers, supply/morale/loyalty updates, player stances, paired combat targeting and Dreadlord's seven-day return after a tracked defeat.
- Test every one of the 147 quests, including ordered objective progression, rewards and repeated event handling.
- Test household migration after long off-screen travel: unload source chunks, wait for arrival, revisit source chunks, ensure destination chunks are already loaded, and verify UUIDs, family count and safe spawn positions. Also test unavailable/blocked destination chunks and interrupted save/reload.
- Verify resident worksite leases expire after Builder removal/reload, prevent two residents using the same site, allow the site to be reclaimed after lease expiry, and clear all runtime leases when a world is reopened with a reset game-time counter. Test real Grower crop harvest/replant and Herbalist sweet-berry harvest/regrowth with mobGriefing enabled/disabled. Test all non-production station-work cycles and confirm they emit progress events without creating items. Test the fourteen resident recipe occupations with valid/missing inputs, full stockpiles, multiple barrels, the per-Builder cooldown, six-batch daily limit and chunk unload. Confirm inputs are consumed and outputs appear exactly once in one physical barrel. Confirm vanilla loot is emitted once and plants remain able to regrow.
- Verify registered stockpiles: only designated/explicitly registered vanilla barrels are included; registration/unregistration refreshes the survey, non-registrants cannot unregister, and unregistered nearby chests remain excluded. Break and replace a registered barrel, then confirm the registry is removed only when the position is loaded. Move items with a hopper and verify the next complete audit changes fingerprint/revision; unload any referenced stockpile chunk and confirm the prior complete snapshot is retained and marked stale. Reopen the world with its tick counter reset and confirm auditing resumes rather than waiting for the old server tick value. Check `/ancientbuilders stockpile status`. Verify visible caravans: a saved shipment should materialize one empty tagged minecart only when its route sample is naturally loaded; reload the chunk to test UUID validation, remove/cancel/deliver the shipment to test cleanup, and confirm no cargo is duplicated and no chunk is force-loaded. The current local A* route must follow adjacent waypoints, split distant journeys into successive bounded segments, detour around sampled obstacles, wait when terrain is unloaded/unsafe and defer replacement while a saved actor chunk is unloaded. The abstract reserve marker is not itself cargo transport. Separately test physical cargo: list destinations, stand beside a source barrel, dispatch an exact item count, verify only the source items are removed, verify the chest minecart contains that exact manifest, follow safe loaded waypoints, and confirm the destination barrel receives the full manifest only after arrival. Fill the destination barrel to force a wait; move source/destination items with hoppers; unload/reload the cart chunk; test actor removal; and interrupt saves before/after source debit and each destination/cargo endpoint update. Confirm mixed states lock the affected endpoint and never auto-create/delete items. Physical cargo currently remains same-dimension/same-faction and does not provide a global rail/bridge graph or gateways.
- Verify supply-market accounting: initial allocation, daily transfer from reserve, shortage-driven pricing, journal donation limits, buy/sell, full-market capacity handling and no negative/duplicated resource balances.
- Inspect all 16 occupation-linked resident skins/regalia and 16 profession-specific geometry exports, twenty named-character skins and six visibly distinct guardian silhouettes across lighting conditions and render distances.
- Test AI enabled/disabled, missing key, provider 4xx/5xx, timeout, malformed JSON, oversized response, concurrency cap, per-provider circuit-breaker cooldown/recovery, configured fallback and offline dialogue. Confirm durable memories survive a long session and no AI output can perform world actions.
- Verify `keepInventory` and death-position restore in Overworld, Nether and End, including blocked/unsafe positions.
- Run long sessions with varied Builder counts; track CPU, RAM, TPS, SavedData size and chunk load/unload behaviour.

## 5. Report build failures

Copy the **first** compiler `error:` diagnostic and about 20 surrounding lines. Do not report only the final `BUILD FAILED` summary. A successful installable JAR should appear under `build\libs\` after a real Gradle build.

- Verify stockpile player transfers with partial stacks, full barrels, component-bearing items, a full player inventory and simultaneous external hopper movement. Confirm one operation touches only one barrel and excludes armour/offhand. Inspect `/ancientbuilders stockpile journal`, interrupt/reload during a transfer and verify that both-before, both-after and mixed states are classified correctly. Confirm mixed states block another transfer and operator acknowledgement does not move items. Fill the persistent record map to its test boundary and confirm that a transfer is cancelled before mutation when no journal slot can be saved. For resident production, test a prepared journal against unchanged, after-state, changed-again and unavailable barrel states; verify idempotent counter replay and capacity preflight. The journal is conservative recovery, not atomicity across separate Minecraft save files.

## 6. Physical cargo transaction acceptance

- Confirm `/ancientbuilders stockpile destinations` returns stable indices for settlements in the current dimension.
- Stand within six blocks of a designated/registered source barrel and run `/ancientbuilders stockpile dispatch <index> minecraft:iron_ingot 12`. Confirm the exact 12 items are debited and the spawned entity is a chest minecart with the matching manifest.
- Verify another barrel near the player is not selected unless it contains the exact requested quantity; verify unresolved PREPARED/reviewed source journals lock their source.
- Confirm source selection filters out the destination settlement and settlements of other factions before choosing the nearest eligible barrel. Confirm destination selection prefers a loaded barrel that fits the complete manifest, otherwise a naturally unloaded endpoint, and never selects a review-locked endpoint.
- Alter a chest-minecart inventory with a hopper or test mod during travel. Confirm its saved manifest fingerprint changes, the shipment enters `CARGO_REVIEW_REQUIRED`, and no partial/mutated cargo is reported as a complete delivery. Confirm the service still classifies a PREPARED delivery journal before running the ordinary manifest comparison after a crash during handoff.
- During an unresolved endpoint review, right-click the affected source/destination barrel and verify manual player inventory edits are blocked; also test hopper activity because redstone automation is outside the player-interaction event.
- Confirm no player can open, ride, attack or extract cargo from the carrier.
- Travel with the route through naturally loaded terrain; verify hazardous terrain is excluded, adjacent waypoints are followed, and the cart pauses rather than force-loading an unloaded segment.
- Verify the physical cart's saved A* waypoint cursor survives save/reload, remains aligned with the cart's previous position, reuses a fresh segment, and invalidates/replans when the next cell unloads or its surface changes. Confirm every executed step remains adjacent and the 200-tick plan age bound is respected.
- Fill the destination barrel so the complete manifest cannot fit; verify no partial delivery occurs. Free space and confirm all items arrive exactly once.
- Interrupt and reload at each point: before source debit, after source debit before actor creation, after actor UUID persistence before entity add, after destination PREPARED, after destination insert before cargo clear, after cargo clear before journal commit, and after commit before actor discard. Verify only known both-before/both-after states auto-classify; unknown/mixed states require manual review.
- Create two shipments to the same destination; verify a review-required delivery freezes subsequent deliveries to that barrel. Confirm a delivery event advances the originating player's cargo quest only once under normal operation.
- The current endpoint journals are conservative; these tests must be run on a real Minecraft server because source-level tests cannot prove NeoForge entity persistence or file-save ordering.
