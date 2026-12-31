# Round 25 implementation — 0.36.0

Date: 31 December 2026. Source package only; full NeoForge type-check and Minecraft runtime acceptance are not verified.

## Canon-aware named cast

- Expanded `SpecialBuilderCharacter` from the original four to twenty canon-aligned entries: Herobrine, Notch, Entity 303, Pre-Herobrine, Indra, Dreadlord, Jesse, Petra, Olivia, Axel, Lukas, Gabriel, Ellegaard, Magnus, Soren, Ivor, Apām Napāt, Trita Āptya, Ahi Budhnya and the Ṛbhus.
- Added explicit character-type helpers and character-specific dialogue guidance. Jesse is not classified as an Order member. The excluded major Devas are not registered.
- Generated the expanded named-character texture/geometry/animation resources and corrected the legacy `BUILDER` entity reference to alias `ANCIENT_BUILDER`.

## Indra, Airavata and Vajra

- Added Indra's very rare encounter classification, invulnerable divine treatment, dialogue hierarchy guardrails and a three-stage questline. It starts from actual contact; Airavata observation records only when the entity is nearby and visible.
- Added a separate persistent Airavata entity, dedicated four-tusk model/texture and owner UUID. It hovers near Indra; only that exact Indra can ride it. It has no combat AI yet, and it is not made invulnerable because canon does not define that trait.
- Registered Vajra as a one-stack item with model/icon and Combat creative-tab testing access. No powers, survival recipe or automatic gift are implemented because canon leaves those choices to Indra and the user.

## Final war

- Connected the final Herobrine–Dreadlord conflict to the final main-campaign gate: all 72 scenes, 100 active hours and the last recorded choice.
- Added player stances: Herobrine, Dreadlord, neutral, spy, observe and independent. Pairing uses persistent entity UUIDs and retries safe spawn locations without forcing chunks. Nearby existing named leaders are reused instead of creating duplicates.
- Added war combatant target persistence and a tracked Dreadlord defeat/return after seven in-game days; the return clock and spawn dimension remain tied to the defeat realm even if the player changes dimensions.
- Added `/ancientbuilders war`, `/ancientbuilders war choose`, `/ancientbuilders war influence` and `/ancientbuilders war inspect`.

## Abstract military structure

- Both factions have nine authored divisions with distinct troop specialities and starting strength/morale.
- Each has twelve generated, world-persistent general identities with unique command roles, temperaments, specialties, division assignments and loyalty.
- Daily world-time updates alter abstract recruitment/troop strength, food/iron/coin supplies, division morale and general loyalty.
- The ledger is a strategic foundation. It does not yet spawn physical armies, generals, fortresses/strongholds or simulate territorial movement, sieges and infiltration.

## Minecraft: Story Mode, Order and Reuben

- Added Season 1 main-group roster entries (Jesse, Petra, Olivia, Axel and Lukas) and all five Order of the Stone entries (Gabriel, Ellegaard, Magnus, Soren and Ivor), with profile guidance and generated visuals.
- Added Petra, Olivia, Axel and Lukas as four separate persistent characters that spawn with Jesse and store his UUID in their follower relationship; a dedicated server-side follow goal keeps them together. Added Reuben as a separate pig entity with persistent Jesse owner UUID, vanilla pig renderer and follow goal.
- Recreated Story Mode locations, biome-separated bases, autonomous expedition schedules, Jesse's mission board, optional relationship arcs and Ivor's independent reunification decision remain future work. Airavata is intentionally not given invulnerability because canon v0.4 does not specify that property.

## Validation

- Pure-Java smoke runner: passed, including the new 20-character roster, divine/Story Mode/Order classification, Indra quest objectives, final-war stance/return policies and both factions' nine divisions / twelve general profiles.
- Java syntax parser: passed for 168 Java sources. This is not a Minecraft/NeoForge API type-check.
- Asset and integration checks: passed for generated JSON/PNG resources, named cast assets, entity/item registration paths, campaign gate wiring and source-level war/faction ledger structure.
- Full Gradle build attempted but did not reach compilation: DNS could not resolve `downloads.gradle.org` or `services.gradle.org`. No installable JAR, client/server launch, GameTest or live AI acceptance is claimed.

## Explicitly unfinished

- Complete 100+ hour branching campaign and bespoke boss arcs.
- Dreadlord fortress/kingdom and Herobrine strongholds; physical armies, general AI, troop movement, small wars, siege, stealth/disguise, sabotage, territorial/Atlas intelligence and independent battle outcomes.
- Story Mode original locations, all character bases, autonomous expedition/quest system and relationship arcs.
- Indra's full questline/attendants/domains/blessings and user-defined Vajra powers/gifting behaviour.
- World-scale/cross-dimensional civilisation logistics, robust cross-file atomic inventory recovery, live AI/UI acceptance, runtime testing and 8 GB profiling.

The Ancient Builders' disappearance mystery remains unresolved.
