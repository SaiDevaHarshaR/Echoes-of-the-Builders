# Round 8 implementation — 0.18.0

This release note describes code and source assets only. Narrative secrets, identity revelations, hidden locations and story outcomes remain in the private in-game data and are intentionally not exposed here.

## Gemini dialogue transport

The Gemini adapter now calls `POST /v1beta/interactions`. Every request carries the bounded server-authored `system_instruction`, the current player line, a 220-token output budget and `store: false`; the API key is sent in the `x-goog-api-key` header rather than a query parameter. The adapter parses text from `model_output` steps. It does not use provider-side conversation IDs: local Minecraft world data remains authoritative for per-Builder memories and dialogue continuity.

The selected Gemini model remains configurable. `gemini-3.8-flash` appears in the current Interactions API supported-model table. The endpoint/API request has not been tested with a live API key in this build environment. See the official [Interactions API overview](https://ai.google.dev/gemini-api/docs/interactions-overview).

## Activity-driven Builder animation

The Java runtime model now selects a procedural pose from each Builder's current daily activity:

- Rest: breathing, small head/arm idle movement.
- Work: repeated working arm motion and downward attention.
- Socialize: alternating conversational hand gestures and head movement.
- Travel: forward lean and satchel movement layered over locomotion.
- Explore: scanning head motion and a cautious stance.
- Seek shelter: protective arm placement and a lowered posture.

A deterministic per-UUID phase keeps a group from moving in perfect synchrony. The four named Builder identities receive small signature gesture variations without bypassing the shared activity system. These are visual-only client model poses; AI dialogue and movement logic do not control them.

## Reproducible art pipeline

Run `python scripts/build_asset_pipeline.py` from the repository root. The script regenerates roster textures, guardian atlases, Blockbench geometry and animation interchange files, then writes a SHA-256 file manifest. The validation phase checks:

- all referenced texture files and required atlas dimensions;
- unique geometry identifiers and bone names;
- geometry parent references, cube dimensions and UV origins;
- animation clip duration, referenced bones, track names and keyframe time bounds;
- each generated output's recorded byte count and SHA-256 hash.

The 0.18.0 manifest records 32 PNG textures, 13 geometry files and 10 animation files (30 clips), 55 generated files in total. The exported Blockbench animation clips remain editable interchange assets; current runtime Java models use their procedural animation code rather than loading a generic clip player.

## Final source checks

The non-Gradle release suite passed for 104 Java source syntax files, 63 JSON resources, 32 PNG assets, 55 generated asset hashes, 51 quest definitions, eight campaign scenes, 24 campaign choices, twelve optional side stories and their choice persistence, migration safety guards, market resource accounting, journal navigation, AI memory wiring and the standalone record/simulation smoke suite.

The official Gradle 8.12.1 bootstrap was attempted but failed before compilation because DNS could not resolve `downloads.gradle.org` or `services.gradle.org`. Thus 0.18.0 is not a type-checked NeoForge build, not an installable JAR and not an in-game tested release.
