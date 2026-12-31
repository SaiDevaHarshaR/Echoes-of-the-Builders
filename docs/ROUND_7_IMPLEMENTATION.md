# Round 7 implementation — 0.17.0

This milestone closes several integration gaps without claiming the remaining systems are complete. Plot and character secrets stay in the private in-game content and are not repeated in public project notes.

## Physical household migration

The route ledger now writes a migration destination intent to each living household member. A Builder is transferred only when its original entity chunk is naturally loaded and the destination spawn chunk is already loaded. Safe ground is searched within a bounded radius, with collision/solid-ground checks. The server preserves the entity UUID, updates its home/dimension record and uses a re-entry guard to prevent duplicate entity-join handling. No source or destination chunk is force-loaded. If the destination is not safely available, the member remains pending and retries on a future natural load.

This is a real physical transfer for loaded entities, not off-screen pathfinding. A household's members transfer separately as their respective source chunks are revisited. It does not yet simulate the journey's physical movement or guarantee that every unloaded member becomes materialized immediately.

## Market/resource integration

The faction's five resource reserves are now the backing ledger for market restocking. Initial market stock is allocated from reserves, daily restocking transfers only a bounded amount supported by production and reserve surplus, and scarcity contributes to trade price. This removes the prior parallel restock path that could create market inventory independently of supply. Player sales replenish market inventory; buys reduce that inventory. The economic simulation remains abstract and does not yet represent individual stockpiles in block inventories.

## Authored campaign narrative

The eight campaign chapters each contain a private in-game scene, a prompt and three named decisions. Decisions persist per player/chapter, are added to the adventure journal and contribute to the six legacy score tracks. The final conclusion is gated until the last chapter decision has been recorded.

Twelve optional event-triggered side stories provide three decisions apiece. They are unlocked by relevant world events and appear in `/ancientbuilders sidequests`. The player can defer decisions; a choice is one-time and is stored in the world save.

## Journal hub

Press **J** to open the journal hub. It routes to the server-authoritative commands for campaign, story, side stories, quest list, relationships, abilities, research, civilizations, households, history, legacy, supplies and migration. The screen is a navigation hub rather than a fully synced data panel; command output is still shown through Minecraft's chat UI.

## Runtime visual models

The Builder model now includes sixteen distinct profession regalia meshes selected by the roster's stable appearance variant. The six guardian variants retain separate textures and now have visibly different runtime torso/armor proportions and variant-specific idle motion as well as their crest/halo/wing/blade pieces. Blockbench export files remain the editable interchange source; the game currently renders the Java model layers.

## AI response safety

The provider gateway reads streaming HTTP response bodies with a 64 KiB cap before JSON parsing. Existing limits on player input, character context, history, reply text, provider cooldown and offline fallback remain. AI continues to produce text only; server-side systems decide every world action.

## Verification boundary

The release-check script validates Java syntax, standalone models, resource manifests, JSON/PNG assets and integration invariants. A real Gradle/NeoForge compile, client/server launch, dimension-transfer playtest, model inspection and long-duration performance test remain unverified because the authoring environment could not download Gradle.
