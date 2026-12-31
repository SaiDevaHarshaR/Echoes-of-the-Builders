# Named cast and special figures — 0.36.0

The v0.4 canon roster currently contains 20 named figures. They use the persistent `BuilderEntity` foundation for profiles, memory, relationships and dialogue, except Reuben, who is correctly represented as a separate pig entity. The named roster is additive; ordinary generated Builders remain in the world.

## Roster

| Figure | Role and current implementation boundary |
|---|---|
| Herobrine | Named war leader. His alignment remains governed by the existing conduct/world-seed resolver. He is paired with Dreadlord for the final war. |
| Notch | Benevolent invulnerable divine figure. Indra remains hierarchically above him. |
| Entity 303 | Conduct-dependent alignment and mischievous dialogue rules retained. |
| Pre-Herobrine | Benevolent figure with the existing eligibility/warning behaviour. |
| Indra | Extremely rare, invulnerable, never a normal boss and cannot be defeated. Three-stage questline begins on actual contact. |
| Dreadlord | Ruthless but honor-bound named war leader. He can be defeated; a tracked defeat schedules a return after seven in-game days. |
| Jesse | Independent adventurer/leader, not an Order member. The group expedition board and recreated locations are not yet implemented. |
| Petra | Season 1 principal adventurer; bold/practical dialogue profile. |
| Olivia | Season 1 principal adventurer; engineering/technical profile. |
| Axel | Season 1 principal adventurer; energetic/loyal profile. |
| Lukas | Season 1 principal adventurer; reflective profile. |
| Gabriel | Order member; warrior role. |
| Ellegaard | Order member; engineering role. |
| Magnus | Order member; rogue role. |
| Soren | Order member; architecture role. |
| Ivor | Order member; alchemy role. His independent decision about rejoining is not yet implemented as a full questline. |
| Apām Napāt | Approved Rigvedic non-Deva divine figure; invulnerable and below Indra. |
| Trita Āptya | Approved Rigvedic non-Deva divine figure; invulnerable and below Indra. |
| Ahi Budhnya | Approved Rigvedic non-Deva divine figure; invulnerable and below Indra. |
| Ṛbhus | Approved Rigvedic non-Deva divine figures; invulnerable and below Indra. |

Agni, Vāyu, Varuṇa and other excluded Devas are not added. Story Mode is limited to the Season 1 main cast; Season 2 is not included.

## Indra, Airavata and Vajra

- Indra is exceptionally rare in natural encounter rolls and invulnerable through the named-divine classification.
- `IndraQuestService` starts the first quest only after the player speaks with Indra, advances to later stages after completion and records an Airavata observation event when the player can actually see Airavata nearby.
- Airavata is a separate, persistent entity with a four-tusk model, generated texture and hovering follower movement. Only the exact Indra UUID that owns it may ride it; players and other entities are rejected as passengers. Canon does not define Airavata as invulnerable, so the implementation does not invent that protection. It currently has no combat AI.
- Vajra is registered as a one-stack item and appears in the Combat creative tab for testing. There is no survival recipe, automatic quest grant or hard-coded power set. Indra's decision to gift it and its abilities must remain user-defined.

## Final war and military ledgers

The main war can only unlock after all 72 main campaign scenes, 100 active hours and the last campaign choice are recorded. Player stances are `herobrine`, `dreadlord`, `neutral`, `spy`, `observe` and `independent`. The two named leaders are saved as paired combatants. The service reuses nearby existing leaders where possible, persists UUIDs and retries safe spawns without force-loading chunks. A Dreadlord defeat is tracked against the saved player-war record and his return is scheduled seven in-game days later in the defeat dimension, even if the player changes realms.

Each faction has nine authored divisions and twelve general command profiles. General names are generated deterministically per world and saved; command roles, temperaments, specialties, division assignments and loyalty are authored. Daily simulation updates abstract troop totals, supply stores, morale and loyalty. Use:

```text
/ancientbuilders war
/ancientbuilders war choose <herobrine|dreadlord|neutral|spy|observe|independent>
/ancientbuilders war influence <herobrine|dreadlord>
/ancientbuilders war inspect <herobrine|dreadlord>
```

The command ledger is not physical army deployment. Dreadlord's fortress/kingdom, Herobrine's hidden strongholds, physical generals, troop AI, siege systems, smaller wars, infiltration/disguise, territorial changes and autonomous war outcomes remain unfinished.

## Story Mode, Order and Reuben

Jesse, Petra, Olivia, Axel, Lukas and the five Order members have roster entries, individual dialogue guidance, character textures and animation/geometry resources. Spawning Jesse also materialises Petra, Olivia, Axel and Lukas as separate persistent companions with saved Jesse UUIDs and a server-side follow goal. Their natural encounter chance is zero; use the operator command below for controlled testing. The geographically separated canonical bases, recreated Story Mode locations, autonomous schedules, Jesse's mission board and the full optional friendship/rivalry/romance system are not yet implemented.

Reuben is a registered custom pig type, uses the vanilla pig model/texture, saves Jesse's UUID and has a follow goal. It is spawned beside Jesse when Jesse is first created. The four human companions use the Builder model pipeline and remain distinct actors. It is not a humanoid Builder and has not been given a separate combat system.

## Encounter rules

- Original random encounters retain their low independent probabilities; Indra is exceptionally rare.
- The four approved Rigvedic figures also have very low random encounter probabilities.
- Dreadlord, the Story Mode group and Order members do not appear through random rolls; they are available to controlled/operator spawning until their world locations and quest schedules exist.
- Encounter attempts use bounded current-height safe-position searches. The service does not deliberately force-load a distant chunk.
- Existing alignment/encounter persistence remains per player/world, with named-entity profiles stored in world data.

## Operator testing

```text
/ancientbuilders spawn_special herobrine
/ancientbuilders spawn_special notch
/ancientbuilders spawn_special entity_303
/ancientbuilders spawn_special pre_herobrine
/ancientbuilders spawn_special indra
/ancientbuilders spawn_special dreadlord
/ancientbuilders spawn_special jesse
/ancientbuilders spawn_special petra
/ancientbuilders spawn_special olivia
/ancientbuilders spawn_special axel
/ancientbuilders spawn_special lukas
/ancientbuilders spawn_special gabriel
/ancientbuilders spawn_special ellegaard
/ancientbuilders spawn_special magnus
/ancientbuilders spawn_special soren
/ancientbuilders spawn_special ivor
/ancientbuilders spawn_special apam_napat
/ancientbuilders spawn_special trita_aptya
/ancientbuilders spawn_special ahi_budh_nya
/ancientbuilders spawn_special rbhus
```

This is source implementation, not runtime acceptance. A real NeoForge build, client/server launch, world save/reload, entity movement and AI tests are still required.
