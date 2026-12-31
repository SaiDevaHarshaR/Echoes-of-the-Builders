# Round 3 — Civilization, technology and legacy systems

All Round 3 choices selected **D / all options**. These systems are added as an extensible first implementation; some are persistent simulations rather than completed bespoke structures, animations or faction questlines.

## Included in 0.12.0–0.13.0

- **Ancient technology:** mixed engineering, mysticism, memory, linguistics, Nether and End research tracks. Discoveries contribute research; crouch + use a research offering at a Builder Memory Anchor to study it. Echo shards and the new relics contribute extra progress.
- **Ancient relic equipment:** Memory, Warding and Wayfinder Relics. Each has a temporary power, a cooldown, and a drawback before its discipline reaches 8 research. Repeated use and the holder's research change the effect duration/stability. These are starter relic mechanics, not the complete planned artifact catalogue. Boss combat victories and peaceful boss resolutions can each leave one relic.
- **Builder philosophies and ambitions:** persistent individual philosophy, ambition, identity style, occupation and heirloom records. Ambition progress advances with in-game days. Dialogue context receives these traits and is instructed not to reveal concealed identities without in-world conditions.
- **Villager reactions:** individual deterministic reactions to each Builder. Most villagers worship or fear; a small minority remain unaware, and a very small fraction know the Builder and maintain contact. Reactions are stored to avoid repeating every tick.
- **Civilization records:** six starter faction records across the Overworld, Nether and End, each with a philosophy, spiritual tradition, ceremony, architecture and defence style. Trade, technology, tension, faction relations and political states evolve over in-game days.
- **Player politics and reputation:** helping Builders, joining gatherings and resolving bosses peacefully can influence local faction state. Strong player histories are noticed by nearby Builders as respect, caution or a possible challenge.
- **Player legacy:** records discoveries, research, diplomacy, boss resolutions, claimed properties and days in the world. `/ancientbuilders legacy` displays the resulting standing.
- **Ancient property restoration:** `/ancientbuilders claim` registers a discovered nearby point of interest. `/ancientbuilders restore` consumes 32 stone bricks, 1 chiseled stone bricks and 4 lanterns to build a small 5×5 pavilion with four lantern pillars. It checks the footprint and never replaces non-replaceable blocks.
- **Creature contact:** crouch-interact with selected existing species (Piglins, Endermen, Guardians, Allays, Villagers and Wandering Traders) to record observations and develop a creature-contact history. This is a first contact system, not a new creature AI roster.
- **Settlement defence:** the existing Builder monster-targeting behaviour is supported by a small ward cue for populated settlements. It deliberately does not autonomously destroy blocks or let dialogue issue world actions.
- **Rare world events:** a deterministic per-dimension scheduler can produce ancient war echoes, celestial alignments, gatherings, dimensional disturbances and Nether ember surges. These alter faction records and add atmospheric particles and journal/quest milestones without griefing terrain or forcing combat. Events remain deliberately uncommon.
- **Regional trade:** `/ancientbuilders trade` exposes a dimension-specific market with persistent faction stock, daily restocking, scarcity-adjusted prices, and gold-nugget buy/sell transactions. The Overworld, Nether and End trade different item groups.
- **Conversation and relationship records:** `/ancientbuilders history` displays the last eight completed player/Builder exchanges (up to 40 saved turns per player), and `/ancientbuilders relationships` shows known Builder relationship types, affinity and trust.
- **Boss outcomes:** combat and peaceful resolutions update legacy and local faction state differently.

## Commands

- `/ancientbuilders legacy`
- `/ancientbuilders research`
- `/ancientbuilders civilizations`
- `/ancientbuilders claim`
- `/ancientbuilders restore`
- `/ancientbuilders worldevents`
- `/ancientbuilders trade` (with `buy` and `sell` subcommands)
- `/ancientbuilders history`
- `/ancientbuilders relationships`

## Known gaps

Full autonomous off-screen simulation, generated temples and faction capitals, full multi-village supply chains and complex trade inventories, real faction diplomacy screens and branching political quests, trap/guardian construction, bespoke intelligent creature entities, full artifact lineage/transfer, full seasonal/weather control, and long-duration event balancing remain future work. These are not represented as finished features.

- **Generated civilization outposts:** rare dimension-specific surface sites in the Overworld, Nether and End, with plazas, watchtowers, central halls, archives, workshops and market stalls. These are unpopulated starter outposts, not full cities/capitals.
- **Builder-linked weather:** culture updates now run through the UUID-staggered tick schedule. When a player is near a Builder, a rare daily roll can start rain/thunder or clear weather in the Overworld. Toggle with `builderWeatherInfluence`; vanilla weather is dimension-wide, not local to that Builder.


## Later expansion
The 0.14.0 settlement, family-generation, off-screen ledger, boss-trial and long-campaign additions are documented in `ROUND_4_IMPLEMENTATION.md`.
