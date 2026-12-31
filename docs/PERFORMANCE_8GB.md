# Performance profile for an 8 GB computer

## Recommended launcher settings

For a Windows machine with 8 GB total system RAM, begin with:

- Maximum Java heap: **4 GB (4096 MB)**.
- Minimum Java heap: **1 GB (1024 MB)**, if the launcher exposes the setting.
- Keep the default Java 21 garbage collector flags unless there is a measured problem. Do not paste random long JVM-flag lists.
- Close memory-heavy browser tabs, video editors and other games before launching.

Do not allocate 6–7 GB to Minecraft on an 8 GB Windows machine: Windows, the launcher, drivers and background services also need memory. If the game still runs out of memory with the optimization mods, reduce render/simulation distances and inspect the crash report before raising the heap.

## In-game starting settings

| Setting | Suggested value |
|---|---:|
| Render distance | 6–8 chunks |
| Simulation distance | 4 chunks |
| Entity distance | 75% |
| Particles | Decreased |
| Clouds | Off |
| Graphics | Fast |
| Biome blend | 0–2 blocks |
| Max frame rate | 60 FPS or monitor refresh rate |
| Shaders | Off initially |

Use Sodium's video settings, then raise one setting at a time if performance is comfortable.

## Optional compatible client/runtime optimization stack

Run `client-performance/install-performance-mods.ps1` to install pinned compatible releases:

- Sodium 0.8.15 — client renderer/FPS optimizations.
- ModernFix 5.29.1 — memory, loading and bug-fix optimizations.
- FerriteCore 7.0.3 — memory-usage optimizations.
- ImmediatelyFast 1.6.15 — immediate-mode/UI rendering optimizations.

All selected release pages list Minecraft 1.21.1 and NeoForge compatibility. They are optional third-party mods, not bundled into the Ancient Builders JAR. Install incrementally if troubleshooting. Never combine Sodium with Embeddium or Rubidium.

## Ancient Builders low-memory simulation

The common config defaults to `lowMemoryProfile = true`:

- Routine decisions are staggered per Builder over 40 ticks rather than 20.
- Society updates are staggered per Builder over 2,400 ticks (2 minutes) rather than 1,200 ticks (1 minute).
- Builder directory position writes are staggered over 400 ticks (20 seconds) rather than 200 ticks (10 seconds).
- Each social check considers at most 8 nearest Builder candidates by default.
- Ambient presence effects can be disabled independently.

This does not reduce Minecraft's core mob tick cost or guarantee a specific FPS. It specifically reduces this mod's own non-essential simulation and data-write work. The full impact must be measured in an actual world after the mod compiles and is run.

## Gradle build memory

The development Gradle daemon is configured for a 2 GB heap and non-parallel task execution to avoid competing too aggressively with the OS on an 8 GB machine. This is separate from Minecraft's runtime memory allocation.
