# Round 14 implementation — 0.26.0 physical civilisation systems

## Physical settlement infrastructure

- Added a shared `SettlementInfrastructureLayout` coordinate contract for the four generated farm plots, twelve workstation positions and seven designated storage barrels. World generation, surveys and physical transactions use the same storage offsets.
- Added bounded server-side surveys that inspect only naturally loaded chunks. No tickets, force-loading, block modification or resident teleportation are used.
- Surveyed fields, crops, workstations, forge/archive facilities and actual barrel contents are persisted as observed infrastructure metrics.
- Faction production factors are derived from a bounded average of surveyed site quality. Unsurveyed locations do not receive an invented infrastructure bonus.
- Incomplete scans retry; fully observed snapshots refresh on the in-game schedule. Partial stockpile reads preserve the last complete snapshot and mark it stale.

## Physical inventory interaction

- Added proximity-gated `/ancientbuilders stockpile deposit|withdraw <resource> <amount>` server commands.
- Transfers move real item stacks between ordinary player inventory slots and loaded designated barrels. Armor/offhand items are not taken; partial barrel/inventory capacity is respected.
- Physical stock observations remain separate from abstract reserves and caravan cargo. No automatic ownership conversion occurs.
- Stockpile interactions emit quest milestones and update the Supply journal after a successful transaction.

## Resident work

- Grower Builders can harvest mature crops in the authored farm area using vanilla loot, provided `mobGriefing` is enabled; the crop is replanted before drops are emitted.
- Nearby player quest milestones use the actual crop block ID, so a wheat quest cannot advance from a carrot or beetroot harvest.
- Occupation worksite scans now check that chunks are loaded before reading candidate blocks; an unavailable preferred target falls back to the Builder's current loaded position.

## Main campaign expansion

- Added 12 further authored chapter scenes, bringing the main campaign to 24 scenes and 72 persistent choices.
- Added chapter progression requirements using recorded discoveries, settlement surveys, stockpile use, Builder contact, family events, research, world events, diplomacy, boss milestones and three-realm exploration.
- Campaign save migration preserves the previous arc ending marker and avoids applying legacy faction-ending effects a second time. The expanded final-gathering identity does not duplicate an old gathering group.
- The 100-hour playtime threshold remains a progression gate, not a claim that the campaign already contains 100 hours of fully authored dialogue.

## Content and verification

- Catalog totals: 109 quest definitions and 52 event-triggered stories with 156 choices.
- Offline release checks verify Java syntax for all source files, pure-Java regression tests, JSON and PNG resources, asset-manifest integrity and source integration guards.
- A successful Gradle/NeoForge type-check, client/server launch, GameTests, old-save migration run and target-PC performance profile remain release gates. This source milestone is not an installable JAR.
