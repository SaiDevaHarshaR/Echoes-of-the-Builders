# Round 12 implementation — 0.24.0

This note records source-level engineering work without exposing hidden campaign content or resolving deferred canon.

## Journal UI

- Expanded the server-synchronised journal to 20 sections.
- Added an atlas backed only by recorded settlements and discovered sites in the current dimension, bounded to 36 points and a 1,024-block window.
- Added a relationship web backed only by persisted relationship edges, with selectable nodes.
- Added equipment, diplomacy, milestone and regional-market server snapshots.
- Added validated quest starts, donations capped at eight available items, and one-item market buys/sells.
- Added compact navigation, keyboard section paging, Home/End scrolling, reload shortcut, high contrast, larger text and responsive two-/three-column action buttons.
- The client never selects arbitrary SavedData keys; page names and action types are server allowlisted and all world mutations occur on the logical server.

## Dialogue and memory

- Dialogue retrieval is bounded to 12 memories and ranks by significance, recency and current-message relevance, while reserving category diversity for durable records.
- A priority-aware retention policy now protects durable records at both per-Builder and global storage limits. Ordinary notes are removed first; a lower-value incoming record is rejected when only more valuable records remain.
- Global eviction has a stable tie-break and preserves the currently written Builder list when the selected victim belongs to that same Builder.
- Added provider-specific exponential circuit breakers, recovery on successful calls, concurrency diagnostics and a secret-safe provider health summary in the journal.
- Offline dialogue provides category-specific acknowledgements for durable memory types. AI output remains dialogue only; all choices/actions remain server controlled.

## Content and economy

- Quest catalog now has 102 definitions; optional story catalog has 50 event-triggered stories with 150 choices. Main story remains 12 scenes / 36 persistent decisions.
- Market selling is capped by actual free stock capacity before inventory is consumed; rejected units remain with the player.
- Journal supply and market controls reuse existing reserve, proximity, inventory, price and stock validation rather than introducing a client-authoritative economy.

## Offline verification

- Pure-Java smoke tests pass for autonomy, logistics, provider cooldowns, memory selection and memory eviction.
- 124 Java source files parse; this does not replace NeoForge type-checking.
- 79 JSON resources, 32 PNG textures, the 71-output visual asset manifest, and v0.24 integration guards pass.
- A Gradle/NeoForge build, Minecraft client/server launch and in-game GameTests have not been completed in this environment because the Gradle distribution hosts were not resolvable during the prior bootstrap attempt.
