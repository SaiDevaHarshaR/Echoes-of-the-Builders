# Build and test commands

Run from the project root with JDK 21 and a network connection:

```powershell
.\gradlew.bat build
.\gradlew.bat runClient
```

On macOS/Linux, use `./gradlew` instead of `gradlew.bat`. The included bootstrap script downloads Gradle 8.12.1 from the official Gradle distribution service on first use; it is not the standard Gradle wrapper JAR.

For the development server:

```powershell
./gradlew.bat runServer
```

Accept the EULA only in the generated development run directory if you intend to test a local dedicated server.

The current 0.35.0 source milestone has not been compiled in this environment because DNS resolution to the official Gradle distribution hosts failed during bootstrap. Pure-Java smoke tests and syntax/resource checks pass, but NeoForge API compatibility still requires a successful Gradle build.

After launch, test the entity and early dialogue milestone with:

```powershell
/ancientbuilders status
/ancientbuilders spawn_test_builder
/ancientbuilders talk What do you remember?
/ancientbuilders archive export
/ancientbuilders archive list
/ancientbuilders spawn_boss 1
/ancientbuilders voice test
```

The spawn command requires permission level 2 (use cheats/operator permissions in a test world). Right-click the Builder with an empty main hand for a greeting; the `talk` command requires a nearby Builder. Test damage-based relationship changes and persistence after saving/reloading. Observe the Builder during a full day: it should rest at night, periodically explore based on its traits, look toward nearby Builders during social periods, and react to thunder or low health. You can use `/time set day`, `/time set midnight`, and `/weather thunder` in a test world with cheats enabled.

The B key opens the custom dialogue composer. Voice tests require `[voice] enabled = true` and a local system speech engine. The archive importer expects a `.json` file already placed inside the current save's `ancientbuilders_adventures` folder.


## 8 GB machine notes
- The Gradle daemon is configured for a 2 GB heap and non-parallel tasks. This affects development builds only.
- For Minecraft runtime, start with a 4 GB maximum heap in the launcher, 6–8 render distance and 4 simulation distance. See `docs/PERFORMANCE_8GB.md`.
- On Windows, optionally run `powershell -ExecutionPolicy Bypass -File .\client-performance\install-performance-mods.ps1` to install pinned Sodium/ModernFix/FerriteCore/ImmediatelyFast versions for the selected NeoForge 1.21.1 profile.


## Full local release check

Windows PowerShell:
```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\release-check\release-check.ps1
```

macOS/Linux:
```sh
./scripts/release-check/release-check.sh
```

The scripts run the model smoke tests, parse Java syntax, validate JSON/PNG resources and then run `clean build`. If the Gradle download or a compiler task fails, do not treat the project as a verified release.


The 0.35.0 source includes 72 authored campaign scenes with 216 choices, 88 optional side stories with 264 choices, 144 quest definitions, 13 active abilities and sixteen occupation-linked resident profiles, reserve-backed markets and delayed/recoverable caravans with bounded route incidents, deterministic scarcity responses and loaded-chunk physical settlement surveys that influence production, proximity-gated physical barrel transfers and witnessed Grower crop harvest/replant and Herbalist sweet-berry harvest/regrowth actions, player-registered vanilla-barrel stockpiles with periodic deterministic fingerprints, stale-on-partial audit protection, server-session-safe scheduling and loaded-only break/replacement cleanup, eight surveyed home crafting stations, fourteen ingredient-consuming occupation recipes with post-input output capacity checks and bounded per-Builder cooldowns, bounded expiring worksite reservations, remaining role-specific station-work cycles with daily witnessed work orders and deterministic legacy scoring, visible empty minecart route markers for abstract reserve shipments, plus player-authorised physical chest-minecart cargo shipments with exact ItemStack manifests, source/destination PREPARED journals, both-endpoint fingerprints, conservative recovery, endpoint locks, exact all-or-nothing extraction, destination-capacity-aware endpoint selection, persisted cargo-manifest fingerprints checked during transit and before delivery, locked-barrel player-interaction protection, persisted/reused bounded A* waypoint segments with actor/cursor/terrain revalidation and stale-plan invalidation, terrain-weighted adjacent-waypoint movement over already-loaded safe terrain and Supply-journal cargo telemetry, safe physical household transfer when chunks naturally load, a 20-section journal with atlas/relationship views and validated quest/supply/market controls, durable-memory retention and 12-record topic-aware recall, per-provider circuit breakers and health diagnostics, activity-driven Builder poses, resource-backed Blockbench clip playback, boss attack motion and a reproducible visual asset manifest. Run `python scripts/build_asset_pipeline.py` to rebuild and verify art assets, then run the complete release-check before attempting the full Gradle build.


## Gradle bootstrap result for this package

A real wrapper bootstrap was attempted for Gradle 8.12.1. DNS resolution failed for `downloads.gradle.org` and `services.gradle.org`, so no NeoForge type-check or Minecraft run could be completed here. Retry `gradlew.bat clean build` on the user's Windows machine with the configured JDK 21 and normal internet access.

## Visual asset pipeline

```bash
python scripts/build_asset_pipeline.py
python scripts/build_asset_pipeline.py --validate-only
```

This produces the roster skin atlases, guardian textures, Blockbench geometry and animation clips, plus a SHA-256 asset manifest under `assets/ancientbuilders/roster/`.
