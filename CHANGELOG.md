# Changelog

All notable changes to this project are documented here. Versions follow
[Semantic Versioning](https://semver.org/).

## Unreleased

## 0.1.0 - 2026-12-02

First version.

- Grave on death: the player's head with a hologram, holding the items and experience
- Right click to collect (armour is put on, leftovers stay in the grave), break to drop
- Grave compass after respawning, `/graves compass`
- `/graves tp` to your grave for experience levels (off by default), and for admins to any grave
- Disabled worlds
- Sneak and right click to look inside without taking anything (with pages for large graves)
- Ignored items that drop as usual; any block instead of the head
- Placement avoids spots where the player could not build (works with any protection plugin)
- Death log with `/graves deaths` and `/graves restore` for admins
- Owner-only at first, public after a configurable time; expiry with drop or delete
- Protection from explosions, pistons, liquids and mobs; safe placement
- Graves kept across restarts; `/graves`, `/graves list`, `/graves reload`
- BoundPack backpack contents go into the grave
- English and Japanese
- Unit tests and a bot test on real servers in CI
