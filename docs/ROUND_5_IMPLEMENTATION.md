# Round 5 implementation — 0.15.0

This milestone focuses on three connected deliverables: raise the practical core-systems implementation toward the 70–75% source target, bring dialogue/memory toward the 90% source target, and put a regeneratable character/boss visual pipeline into the project. Narrative content remains spoiler-protected.

## Core gameplay integration

- Added a rare nearby Builder rescue path for lethal player damage. Eligibility is based on a persistent relationship edge; hostile Builders are excluded, rival/low-affinity relationships strongly suppress intervention, and the outcome is stored in individual memory and the adventure journal. A successful rescue adjusts trust/affinity and advances the rescue quest objective.
- Added rescue, social rivalry, gift, signature project and cross-realm progression hooks to the multi-stage quest system. Builder-linked weather shifts now count as world events rather than remaining cosmetic-only journal records.
- Kept world actions server-authoritative. AI text does not decide whether a rescue occurs, change a relationship, place a block or grant an item.

## AI dialogue and memory

- Repeated identical Builder memories are consolidated instead of creating duplicate records.
- Retrieval combines significance, recency and overlap with the current player topic. It selects a bounded context and then restores chronological order for readability.
- Important player statements are classified conservatively. Ordinary greetings do not become long-term memory; promises, betrayal, help, preferences and family-related statements receive durable categories and significance weights.
- Conversation continuity is scoped to the same player and Builder ID. It cannot pull a transcript from another Builder into the current character context.
- AI provider requests separate server-authored system instructions from the player's user message. Responses are length-bounded and control-character filtered. A provider cooldown/circuit breaker reduces repeated retry storms before configured fallback/offline dialogue is used.

## Character roster and visual pipeline

- `roster/characters.json` is the data source for 16 ordinary resident archetypes and four named Builder figures.
- `roster/bosses.json` is the source for six guardian variants, palettes, silhouette names and signature-attack labels.
- `scripts/generate_visual_assets.py` deterministically generates 16 resident skins, four named skins, six guardian texture atlases and two geometry interchange files.
- Java `BuilderModel` and `AncientSentinelModel` are the runtime models. Builders receive modular robe/mantle/ornament pieces; guardian variants select different armor silhouettes and animation accents.
- Blockbench geometry JSON is provided for iterative model/UV editing. Keep geometry source and runtime model definitions aligned when making future rig changes.
- `scripts/release-check/validate_assets.py` checks roster counts, texture references, geometry skeletons and registered runtime model layers.

## Validation performed

- Standalone record/simulation/quest/offline-dialogue tests pass, including new memory-importance assertions.
- Java syntax parsing passes for all source files.
- JSON/PNG/resource/model roster checks pass.
- These checks do not type-check Minecraft/NeoForge APIs. The authoring environment could not download the Gradle distribution, so Gradle `clean build`, client/server startup, renderer inspection and gameplay testing remain outstanding.

## Scope deliberately left open

This is not a claim that the complete game is finished. The largest remaining engineering items are physical off-screen NPC movement/work, cross-dimension travel and migration, connected supply chains, more deeply authored quest/campaign text, finished quest/relationship/skill/diplomacy panels, character-specific animation rigs and in-game model/texture QA.
