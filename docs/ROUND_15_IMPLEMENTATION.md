# Round 15 implementation — 0.27.0

## Scope

Round 15 extends the 0.26.0 physical settlement and campaign baseline. It focuses on the active resident work loop, worksite ownership, Herbalist activity, longer-form authored chapters, and save/runtime regression safeguards.

## Resident worksite ownership

`WorksiteReservationRegistry` is a bounded, runtime-only lease registry keyed by dimension and packed block position. A Builder may claim an open site, renew its own lease, and release its lease when its work goal ends. Another Builder cannot claim an active lease. Expiry cleanup prevents a removed resident or interrupted goal from owning a site forever. The registry is capped at 16,384 entries.

A weak server-session identity is tracked separately from world game time, so the registry does not keep a stopped server or its world reachable. When a different `MinecraftServer` instance begins using the registry, all prior runtime-only leases are cleared. This matters because a world reopened in the same JVM can restart its game-time counter below the expiry timestamp from the previous session. The lease data is intentionally not persisted; residents reacquire sites from naturally loaded world state.

## Physical occupation work

Growers continue to harvest mature vanilla crop blocks by resetting the crop before vanilla loot is emitted. Herbalists now harvest ripe sweet-berry bushes, reset the bush to age one before emitting vanilla loot, and notify nearby players through the `HERB_GATHERED` quest event. Both loops require `mobGriefing`, use real block state and vanilla loot, and do not synthesize inventory items.

The work goal avoids probing unloaded chunks and chooses nearby occupation-relevant work sites. Expiring leases prevent multiple residents from converging on the same active workstation or producer site.

## Campaign and content

The main campaign expands from 24 to 30 authored scenes and from 72 to 90 persistent decisions. Campaign schema 3 preserves existing chapter choices and scores, stores the prior arc ending as history, and uses a new final-gathering identity so the earlier gathering record does not suppress the expanded arc's final sequence. The content catalogue now contains 112 quests and 54 optional side stories with 162 choices.

The six new chapter scenes broaden settlement life, shared work, relationships, long-distance return, exploration and unresolved questions. The disappearance mystery remains unresolved; no implementation detail or public documentation defines its cause or nature.

## Regression coverage

The pure-Java smoke suite now covers:

- Worksite owner exclusivity and same-owner renewal.
- Dimension isolation for identical block coordinates.
- Non-owner release rejection and owner release.
- Lease expiry and bounded bulk cleanup.
- Same-session stability and stale lease clearing when a new server session starts at a lower game-time value.
- Presence of the new Herbalist event and supporting quest definitions.

The release validator checks 0.27.0 metadata, 30 campaign scenes / 90 decisions, 112 quests, 54 side stories / 162 choices, campaign schema migration, worksite lease integration and the Herbalist physical harvest path.

## Verification boundary

Offline smoke tests, Java syntax parsing, JSON/PNG validation, the visual asset manifest and source integration guards pass. The Gradle 8.12.1 distribution bootstrap cannot resolve `downloads.gradle.org` or `services.gradle.org` in this environment, so NeoForge type compilation, JAR generation, client/server launch, GameTests and in-game acceptance remain unverified. The ZIP is a source milestone, not an installable mod.
