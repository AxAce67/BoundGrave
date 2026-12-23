# Changelog

All notable changes to this project are documented here. Versions follow
[Semantic Versioning](https://semver.org/).

## Unreleased

## 0.1.2 - 2026-12-23

- The text above a grave is in the owner's language, also with the default lines of an existing config; new placeholder `{contents}`

## 0.1.1 - 2026-12-23

- Sends anonymous usage statistics to bStats; turn it off in `plugins/bStats/config.yml`
- Fixed: horse armour, saddles and other animal gear in a grave could be lost when collecting it
- Fixed: with `on-expire: DROP`, graves in a world that is not loaded were deleted; they now wait for it
- Fixed: items could come back a second time after a restart when the disk refused to change a grave's file
- Fixed: `xp: ALL` gave the experience twice to players who keep their level
- Fixed: spectators could collect graves; a death cancelled by another plugin could still make one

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
