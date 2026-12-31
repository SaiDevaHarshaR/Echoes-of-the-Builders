# Round 11 — optional story and quest expansion (0.23.0)

## Added

- Expanded event-triggered optional narratives from 31 to **37 side stories**, adding six branches triggered by existing Builder-contact, Builder-help, puzzle, dimension-travel and boss milestones.
- Each new side story has three persistent choices, bringing the total to **111 optional decisions**. All options continue through the existing journal/command flow and server-side one-time decision validation.
- Expanded the quest catalog from 72 to **78 multi-stage quest definitions**, adding longer chains around return journeys, puzzle study, household craft cooperation, inter-realm records, mediation and post-encounter community care.
- Fixed a duplicate persistent ID in the pre-existing side-story catalog; the long-distance rivalry variant now has its own record key and can unlock independently.
- Added release guards for unique side-story IDs, unique quest IDs and the expected optional-choice count.

## Verification

- Source release check finds 78 quest definitions, 37 side stories and 111 choices, with no duplicate quest/story IDs.
- Java syntax parsing, JSON/PNG validation, visual manifest checks and pure-Java smoke tests pass.
- Full NeoForge compilation and in-game story/quest playthroughs remain unverified until the Gradle distribution and dependencies can be retrieved.

The expansion adds authored optional content but does not complete the requested 100+ hour campaign, all branch-specific dialogue, bespoke boss arcs or full playthrough validation.
