# Round 9 implementation — 0.20.0

## Campaign expansion

The main campaign has twelve chapter slots and twelve authored scene/decision sets. Each scene contains three choices; each recorded choice contributes to a persistent legacy path. Late progression now checks more than elapsed playtime: it asks for a broader history of Builder contact, discoveries, social exchanges, rescues, family experience, research, coded notes, world events, settlement diplomacy, trade, boss outcomes and structural contributions. The final threshold still requires at least 100 hours of recorded world play. The main arc remains an authored framework rather than a finished 100-hour cinematic story.

## Optional stories and quest journal

There are now 24 optional event-triggered side stories. Each unlocks once per player/world and exposes three choices; the chosen option is saved, contributes to legacy scoring and is recorded in the adventure journal. The catalog contains 72 ordered multi-stage quest definitions. Existing quest advancement continues to use server-validated event types and targets, so dialogue text cannot directly complete a quest.

## RPG progression

The active ability catalog now contains 13 abilities: movement, night vision, water breathing, slow falling, jump boost, resistance, fire resistance, regeneration, absorption, haste, strength and combined defensive/recovery effects. Each has an independent cooldown record, checks unlock state before casting and uses server-side effects only. The original three ability IDs remain stable for saved worlds.

## Sixteen linked Builder professions

The first six occupation identifiers remain in the enum so existing entity save data still deserializes. Ten specialist roles were added, giving sixteen generated occupations. Every occupation has a stable visual index that selects the matching texture and regalia layer. That same occupation now selects relevant work sites and its signature project/structure. Newly generated Builders no longer receive an unrelated appearance roll, so their visible profile and simulated work agree.

The generated roster is deterministic by Builder UUID and personality. A pure-Java smoke test samples 500 generated IDs; source integration guards verify the 16 occupations, 16 visual indices, renderer roster, work-site branches and the chapter command's 1–12 range.

## Validation

`SKIP_GRADLE_BUILD=1 ./scripts/release-check/release-check.sh` passes:

- 104 Java source files parsed for syntax (not Minecraft/NeoForge type-checking).
- 63 JSON resources parsed, 32 PNG headers/dimensions validated.
- 55 generated art outputs checked against SHA-256 manifest.
- Standalone simulation/model/quest/offline-dialogue smoke tests passed, including all sixteen profession-to-visual mappings.
- Integration guards passed for 72 quests, twelve campaign scenes, 24 side stories, 13 abilities, occupation-linked appearance/work behaviour, migration safety, market reserve accounting, J-key journal and AI-memory wiring.

The Gradle 8.12.1 bootstrap still fails before compilation when the environment cannot resolve the official distribution hosts. No JAR or live Minecraft runtime result is claimed.
