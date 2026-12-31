# Round 4 implementation — 0.14.0

All Round 3 answers were “all options”. This milestone implements the previously identified remaining systems as bounded, persistent mechanics while keeping story details spoiler-neutral.

## Generated settlements
- Expanded the civilization feature to a 49×49 footprint with a central civic hall, four civic buildings, eight homes, four farms, market stalls, ring walls and four watchtowers.
- Uses separate Overworld, Nether and End block palettes.
- Adds eight stable-UUID Builder residents when a settlement is first approached. Resident yards are paved and use ground-level spawn checks rather than placing NPCs on rooftops.
- Population activation retries across unloaded site chunks; generated resident counts and settlement totals are added to their faction ledger.

## Family generations
- Household member records persist role, generation, age, lifespan, occupation, home, status and last simulation day.
- Each household is capped at twelve records and five generations.
- Partners/children and later descendants can materialize as Builder entities when their household is loaded.
- Unloaded family records advance age, nourishment, energy and activity once per in-game day. Deaths create memorial entries and memories for living household relatives.

## Off-screen civilization updates
- The server-level scheduler advances faction population, food, trade, prosperity, technology, defence, settlement count and relations independently of nearby players.
- Family ledgers advance while their entity chunks are unloaded.
- This is not a simulated off-screen physical world: unloaded Builders do not pathfind, place blocks, fight, or physically complete jobs until active chunks are loaded.

## Boss trials
- Six per-player boss milestones unlock in sequence when exploration, dimensions, research, relationships, language and diplomacy requirements are met.
- Each variant has separate tuning/attack behaviour, an awakened threshold phase and a final threshold phase.
- Solved mechanisms receive a variant-themed four-pylon arena accent where safe terrain is available.
- Combat victories and non-combat resolutions both persist their result and advance the player's trial chain.
- The six variants still share one base entity and renderer. Bespoke models, skeleton animation, unique cinematic encounters and fully authored boss-specific story chapters remain future work.

## Long-form campaign and endings
- Eight spoiler-neutral chapter labels track the overall adventure without revealing hidden story content.
- The system counts active player ticks, discoveries, realm visits, Builder/family contacts, meetings, camps, research, anchors, world events, diplomacy and six boss resolutions.
- The last threshold requires 100 active in-game hours in addition to campaign milestones.
- The ending is selected from six legacy paths, with a balanced conclusion possible on a tie. The selected path changes persistent faction statistics, records a world-journal event and grants a keepsake.
- Completion attempts a final gathering of persistent Builder entities; if the spawn area is unsafe, it retries on later campaign ticks.
- This is a progression/consequence framework, not yet a fully authored 100-hour narrative with complete cutscenes, dialogue branches and every quest written.

## Commands
- `/ancientbuilders campaign`
- `/ancientbuilders family`
- `/ancientbuilders settlements`
- `/ancientbuilders civilizations`
- `/ancientbuilders trade`

## Verification boundary
The release checks validate model smoke tests, Java syntax, JSON, textures and selected 1.21.1 registration strings. They do not type-check Minecraft/NeoForge API calls. Full Gradle build and in-game tests remain mandatory; the authoring environment cannot resolve the Gradle bootstrap hosts.
