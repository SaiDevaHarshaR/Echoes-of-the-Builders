# Living Builder Society — feature tracker

This document tracks the 29 society ideas requested by the user. "Prototype" means a server-side gameplay implementation exists but is not yet a full simulation or runtime-verified feature. Story content is intentionally excluded.

| # | Requested system | Current implementation | Status |
|---:|---|---|---|
| 1 | Temporary camps that grow, can be supplied/defended, and are abandoned | Persistent camp records, bounded campfire/fence placement, growth, safe cleanup on abandonment, Builder defense near homes/camps | Prototype |
| 2 | Personal journals and wall carvings | Daily mood/activity journal entries, readable by sneaking or command; camp-growth milestones add chiseled-stone markers | Prototype |
| 3 | Builder alliances/rivalries affected by player choices | Persistent relationship edges; gifts/support can sour a nearby rival's feelings | Prototype |
| 4 | Random message/item/warning errands across dimensions | Rare errands select from known Builder profiles, can target another dimension, and can request bread | Partial: recipient must be encountered/loaded to deliver |
| 5 | Signature crafts and slow structures with player contribution | Occupation-based project progress over in-game days; planks/iron and paper design ideas contribute | Prototype |
| 6 | Slow reputation web | Nearby Builder-to-Builder rumor pulses transfer small relationship changes over time | Prototype: currently local to loaded social groups |
| 7 | Presence-linked weather/ambient effects | Rare Overworld rain/clear/thunder shifts can occur once per Builder per in-game day when a player is within 48 blocks; configurable, with particles and journal records. Nether/End retain dimension-specific ambient events. | Prototype: weather is world-wide in the Overworld (vanilla weather is not local); no custom soundtrack yet |
| 8 | Hidden Builder trails | Relationship thresholds unlock persistent marker placement | Prototype |
| 9 | Memory anchors | Blocks surface a Builder memory offline, improve language progress and can illuminate with a soul lantern for significant fragments | Prototype |
| 10 | Rare near-death rescue or refusal | Trusted, non-hostile nearby Builder may stop lethal damage once per in-game day; chance depends on trust/affinity. Rival/hostile edges sharply reduce intervention; rescue/refusal is persisted and advances related history | Prototype; survival edge cases need runtime tests |
| 11 | Player silently observes a Builder | `/ancientbuilders observe` records a session after sustained proximity and line of sight | Prototype |
| 12 | Builder watches the player and references it later | Nearby Builders occasionally record observations in their individual memories | Prototype |
| 13 | Boss combat/puzzle/negotiation/relationship routes and permanent outcomes | Six ordered per-player trials; each has distinct combat tuning/attack pattern, two threshold phases, safe-placement arena accents, custom guardian atlas textures and six armor silhouettes, with combat/non-combat outcome records | Partial: one guardian rig is shared; bespoke animation sets, cinematic sequences and deep boss-specific quest arcs remain |
| 14 | Temporary marks noticed by other Builders | Short-lived trail-marker blocks are placed and remembered by nearby Builders | Prototype |
| 15 | Builder goes missing for days | Rare two-in-game-day absence, last-known clue and `/ancientbuilders missing`; family/faction records advance off-screen | Partial: an unloaded Builder entity does not physically travel or search; only its persistent records advance |
| 16 | Real-time Builder arguments | Low-compatibility pairs can argue; both retain memories, and nearby players receive a message | Prototype |
| 17 | Faint music near selected Builders/choices | Low-volume ambient chimes and sound motifs | Partial: original music/audio assets are not yet included |
| 18 | Neutral Entity 303 offers a questionable idea | Neutral dialogue can plant advice; `/ancientbuilders idea accept|ignore` records the player's declared response. No automatic destructive action occurs | Prototype |
| 19 | Pre-Herobrine warns about hostile Builders | First relevant meeting can issue a persisted warning when hostile special Builders are loaded nearby | Partial: does not detect unloaded or distant threats |
| 20 | Meetings with Builder groups/servants/commanders; player can spy/join | Groups of four or more can meet; `/ancientbuilders meeting spy|join` records player choice | Partial: separate servant/commander entity classes are not yet implemented |
| 21 | Builder leaves stories about the player in chests | Rare paper story notes can be placed in a chest near a Builder home after observation memories | Prototype: story text is currently templated |
| 22 | Dimension trauma/refusal | Trauma memories can bias the Builder to rest instead of explore/travel in the affected dimension | Partial: cross-dimension navigation is not implemented, so actual entry refusal is not yet possible |
| 23 | Builders exchange gifts; player intercepts/facilitates | Rare bread/poppy drops between compatible Builders; player may pick them up or contribute gifts/materials | Prototype |
| 24 | Private Builder language and gestures | Rare language-progress gains, observation/anchor learning, and targeted coded notes with `/ancientbuilders decode` | Partial: no custom gesture animations or glyph grammar yet |
| 25 | Long-distance rivalries advanced by visiting both Builders | Visit history advances rivalry records only after both Builder IDs have been visited | Prototype |
| 26 | Coded note addressed to a specific Builder | Scholar can write a coded note addressed to another Builder; sufficient language progress allows `/ancientbuilders decode` | Prototype |
| 27 | Temporary family/mentor relationships lasting weeks | Persistent household trees support up to five generations and twelve records per household; descendants can be created/materialized when the household loads; mentorship expires after 14 in-game days | Partial: bounded record simulation, not a complete demographic or marriage system |
| 28 | Spouses/partners, children, grandchildren and friends | Stable named partner/child/descendant records, age/lifespan, occupation, needs/activity, death/memorials and family-loss memories; up to five generations | Partial: no full migration, cross-household marriage, child-care, inheritance or physical off-screen work simulation |
| 29 | Some Builders live normal NPC lives but are identifiable | All procedural Builders run daily life; `/ancientbuilders identify` reveals/labels the nearest Builder | Prototype |

## Important implementation boundaries

- The current simulation is event-driven and bounded. Six faction ledgers and household/family ledgers progress by in-game day while chunks are unloaded; unloaded entities do not physically navigate, work, fight or place blocks. City generation materializes only eight residents per activated site; wider faction populations and resource flows remain abstract records. There is no full food-chain economy, migration system, cross-dimension pathfinding or thousands of active agents.
- AI outputs are dialogue only. No LLM can directly place/break blocks, damage entities, grant items, trigger quests or modify world data.
- Player-facing text and this tracker avoid all plot, identity, location, quest and ending spoilers.
- A full NeoForge Gradle build and in-game test are required before treating these prototypes as release-ready.


## 0.15.0 integration note
Relationship-gated near-death rescue/refusal is now connected to persistent memories, relationship state, journal history and quest objectives. Builder-linked weather, witnessed rivalry, gifts and project contributions also feed quest progression. This remains a source-level prototype pending full damage-event and gameplay acceptance.

## 0.14.0 integration note
Generated civilization sites now use a larger 49×49 district plan with eight homes and eight stable-UUID residents. Family records support bounded five-generation trees and off-screen age/needs/activity updates. A server-level scheduler advances faction ledgers independently of nearby players. Six boss trials and a long-form campaign tracker now connect exploration, social choices, research, puzzles, combat/peaceful resolutions and persistent faction consequences. These are source-level systems pending a full NeoForge build and in-game acceptance.

## 0.13.0 integration note
Builder culture ticks are now wired into the entity tick event using UUID-staggered schedules. Personal ambition progress, villager fear/worship/ignorance reactions, powerful-player recognition and settlement defence therefore execute instead of remaining unused service methods. A config toggle controls rare Builder-linked weather influence.

## 0.11.0 integration note
The society prototypes now emit quest milestones for camp discovery and contributions, observation, memory-anchor study, language learning, decoded notes, errand acceptance/delivery, gatherings, Builder assistance and peaceful boss resolution. This connects existing systems into player-facing multi-stage objectives. It does not change the status of cross-dimension pathfinding, unloaded-chunk simulation, complete family trees, economy simulation or bespoke story campaigns: those remain partial/not implemented and require further development.
