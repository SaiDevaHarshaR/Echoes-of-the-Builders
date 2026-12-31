# Locked project decisions

These choices were supplied and confirmed by the user. Do not ask for them again.

## Gameplay and identity
1. Hybrid vanilla survival, RPG elements and deep exploration.
2. Builders roam independently; random encounters may happen anywhere. A final Builder encounter is mandatory after the adventure.
3. Single-player only.
4. The player creates their own identity; there is no preset protagonist role.
5. English-only text.
6. Target length: 100+ hours, with extensive optional exploration.

## Ancient Builder civilization
7. Population is dynamically determined by the world.
8. Builders have individual personalities, routines, motivations, knowledge, memories and opinions.
9. Complex social structures: households/families, friendships, rivalries, alliances and shared history.
10. Builders can die naturally, in combat or through world events.
11. Their relationship to the player develops through the player's actions; they remember help and harm.
12. Their schedules and lives should be independent, including activities, travel and interactions.

## World and adventure
13. Vanilla world generation remains, with ancient structures, dynamic events and discoveries layered on top.
14. Overworld, Nether and End are all included.
15. Main, side, hidden and random encounter quests.
16. Simple and complex multi-stage puzzles/investigations.
17. Include 3–6 major bosses with unique mechanics/lore; adventure and puzzle-solving should be as important as combat.
18. Multiple conclusions with different consequences, but all paths must reach the required final Builder meeting.

## AI and dialogue
19. AI conversation and conventional prewritten/offline dialogue are both selectable.
20. AI mode may use internet APIs; local-model mode is optional; offline dialogue must remain available.
21. Multiple configurable providers and automatic fallback. Prioritize free/low-cost options where available, but never promise permanent free quotas.
22. Built-in provider list excludes OpenAI-hosted and Claude-hosted services. Preferred choices include Gemini, OpenRouter free models, Cohere trial access, compatible local models and custom endpoints.
23. AI memory includes individual Builder memories, shared historical records and evolving relationships.
24. AI may only generate dialogue or structured suggestions; server-side game logic validates all consequences. AI never executes arbitrary game actions.
25. Optional configurable text-to-speech/voice effects.
26. Both Minecraft chat and a custom RPG dialogue UI are desired, with configurable settings.

## Survival and progression
27. `keepInventory = true` is mandatory.
28. Respawn at the exact death position and dimension. Death can still affect other systems. Test unsafe/collision/void cases and document engine edge cases.
29. Vanilla XP and RPG ability progression are combined.
30. Combat combines vanilla mechanics and advanced abilities.

## Persistence
31. Every world is an independent adventure.
32. Save core state in the world; also support a separate adventure-history/archive layer.
33. Backups, export/import and recovery are required.

## Technical choices
- Minecraft Java 1.21.1, NeoForge 21.1.268, Java 21, ModDevGradle 2.0.150.
- Use server-authoritative simulation and bounded persistent data.
- Keep all narrative content, identities, quest chains, locations, boss identities, twists and endings secret from the user. The user wants to experience the story unspoiled. Public docs and handoff prompts must remain spoiler-neutral.

## Implementation checkpoint 0.5.0
- Added Builder needs, stable UUID-derived names/occupations, household UUID and home-anchor data, age/lifespan fields, daily activity decisions and basic nearby social relationship updates. These are simulation prototypes, not a mature economy/family system.
- Added a persistent starter quest journal with three sample quest templates and quest triggers for contact, discovery, dimension travel, puzzle completion and boss death.
- Added small procedural surface ruin features in all three dimensions, a clue block and persistent two-stage rune sequence puzzle.
- Added one boss entity archetype with six prototype combat patterns and a native boss bar; it is not six distinct completed bosses.
- Added persistent RPG points/unlocks/cooldowns and three command-based ability prototypes.
- Added rare natural Builder spawns in the Overworld, Nether and End.
- Standalone Java tests and JSON parsing tests pass; full NeoForge build and in-game runtime remain unverified because Gradle distribution download cannot resolve in this authoring environment.

## Earlier implementation checkpoints
- 0.1.0: project scaffold, basic SavedData, death rules hooks and provider-neutral dialogue foundation.
- 0.3.0: player interaction, chat dialogue, bounded memory and relationship updates.
- 0.4.0: stable personality traits, routine selector, needs and occupation foundations.

## Implementation checkpoint 0.6.0
- Added occupation work-area navigation and local deterministic exploration/travel goals to Builders. These are movement/role prototypes, not resource production or full simulated jobs.
- Added B-key client dialogue composer; all chat still passes through the server-side `/ancientbuilders talk` range and cooldown checks.
- Added four deterministic Builder texture variants and six boss texture variants. Geometry still uses vanilla humanoid/wither-skeleton model layers.
- Registered six boss encounter entity IDs with distinct stat profiles, attack cooldowns and ranges; they share one base class and are not yet six bespoke campaigns.
- Expanded starter quest catalog to eight linear chains. Branching and hidden quest content remains pending and is not documented here.
- Added optional local OS speech playback (SAPI / macOS `say` / Linux `espeak-ng`), disabled by default.
- Added JSON adventure export/import for player quests, ability points/unlocks, discoveries and journal. Import is bounded, path-checked and monotonic. It deliberately excludes terrain and Builder memory/relationship graphs.
- Updated regression smoke tests for quest catalog and boss profile distinctness. The full Gradle/NeoForge build is still unverified due DNS failure when retrieving Gradle.


## Implementation checkpoint 0.6.1
- Added individual Builder reply memories.
- Added an explicit sneak-gift interaction (emerald/gold ingot) with bounded affinity/trust adjustment.
- Optimized cross-world archive discovery merge using a composite location index.
- Standalone Java tests and JSON/texture validation pass; full NeoForge build and runtime are still unverified due Gradle bootstrap DNS failure.


## User-added named Ancient Builder figures
The user explicitly requested these four additional roster members. Do not remove or replace any generated/procedural Ancient Builders:
- Herobrine: can be good or hostile, with disposition influenced by the player's choices and fixed per world after first encounter.
- Notch: benevolent/divine/godlike; must not be hostile.
- Entity 303: can be good, hostile or neutral. When neutral, may give deliberately poor/mischievous in-game advice during a rare encounter; advice is dialogue only, never a command or automatic destructive action.
- Pre-Herobrine: benevolent counterpart; eligibility is based on Herobrine having appeared in the player's world or on sufficiently positive gameplay choices.

## Implementation checkpoint 0.7.0
- Added the four requested names as additional variants of the existing `BuilderEntity`; no procedural Builder identities or entity type were removed.
- Added per-world/per-player conduct scores and persistent alignments. Gifts, discoveries, puzzles, quest completions and Builder harm influence the score.
- Herobrine resolves GOOD/HOSTILE from strong conduct; near-neutral conduct uses a player+world-seeded stable choice. Entity 303 resolves GOOD/HOSTILE/NEUTRAL from conduct. Notch is DIVINE and invulnerable. Pre-Herobrine is GOOD and unlocks after Herobrine is encountered or conduct reaches +24.
- Added random encounter rolls, dimension-safe spawn search near the player's current elevation, once-per-player/world encounter flags, special dialogue context and a neutral Entity 303 offline advice pool.
- Added four named textures, `/ancientbuilders/special_status` and operator command `/ancientbuilders spawn_special <character>`.
- Added pure-Java resolver/dialogue smoke checks. Full mod compile and in-game rendering/AI/hostile pathfinding remain unverified until Gradle can be bootstrapped and the client launched.


## Implementation checkpoint 0.8.0 — living society expansion
- Added persistent society records and event-driven prototypes for all 29 user-requested interactions; see `docs/SOCIETY_FEATURES.md` for precise status and caveats.
- Camps now get safe temporary markers, growth/abandonment, defence targeting and chiseled wall-carving milestones. Memory anchors surface memories offline and can illuminate significant fragments.
- Paper can be used as a project design idea; materials contribute to signature works.
- Neutral Entity 303 suggestions can be explicitly accepted/ignored through commands; this records choice only and never executes block-breaking or harm.
- Boss resolution can be combat, puzzle-discovery, Builder relationship, private language or offering. Combat/noncombat outcomes are recorded.
- Standalone tests and resource checks pass. Full Gradle build cannot begin because `services.gradle.org` does not resolve in the authoring environment; no runtime claims.

## Canon addendum — user-confirmed decisions through Round 5 (v0.4)

The complete source of truth is `docs/CANON_DECISIONS_v0.4.txt`. The following constraints are especially important for implementation:

- The Ancient Builder civilisation is older than all known Minecraft civilisations. Multiple major Builder civilisations existed across different dimensions, with technologies and political systems changing across eras.
- Ancient Builders were **rulers** as well as protectors and guides of other civilisations. The structure, reach, legitimacy and evolution of their authority remain undecided; do not invent these details.
- Builder civilisation disappearance is tied to a mysterious event/cosmic disaster. Its nature, cause, details and truth are deliberately hidden from the user and must not be settled, foreshadowed specifically or disclosed in code comments, logs, docs, prompts or dialogue during development.
- A universal Builder language is canon. Builder communities, governments, lineages, settlement life, architectural variation, restoration and technology-discovery possibilities are included as detailed in v0.4.
- Approved Rigvedic non-Deva figures may appear as divine beings below Indra and cannot be damaged or killed. Do not add Agni, Vayu, Varuna or other Devas in that category.
- Indra, Vajra and Airavata remain deferred for a later user-led design session despite their canon hierarchy notes. Do not implement or invent their mechanics before that session.
- All unconfirmed details remain unresolved. The canon document's recording rule takes precedence over assumptions in implementation notes.
