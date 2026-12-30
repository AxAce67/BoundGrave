# Changelog

All notable changes to this project are documented here. Versions follow
[Semantic Versioning](https://semver.org/).

## 0.4.4 - 2026-12-30

### Fixed

- Included the bStats license in the plugin jar

## 0.4.3 - 2026-12-30

### Fixed

- Players could collect the same items twice if the server failed to save a change to a grave
- A grave could expire without dropping all its items or experience

## 0.4.2 - 2026-12-27

### Fixed

- The head of a grave faced away from whoever walked up to it. It now shows its face. Graves that already stand stay as they are
- A grave block that was put back, or changed in the config, turned to a fixed side. It now faces the way it did before

## 0.4.1 - 2026-12-25

### Fixed

- When another plugin did not let the menu of `/graves` open, screens the player opened later could close by themselves
- Asking for a compass to a grave in a world that is not loaded answered that the inventory is full

## 0.4.0 - 2026-12-25

### Added

- Admins and the console are told when a new version is out, with a link to what changed. `update-check: false` turns that off

## 0.3.1 - 2026-12-25

### Fixed

- `/graves reload` with a mistake in `config.yml` put every setting back to its default

## 0.3.0 - 2026-12-24

### Added

- `/graves` opens a menu of your graves, with the place, the time left, the number of items and the distance
- In the menu, left click teleports, when that is allowed, and right click gives a compass
- Graves can be shown on [FeatherMap](https://github.com/AxAce67/FeatherMap) with `map.feathermap: true`. It is off by default, as everyone who can open the map sees them

### Changed

- The list in the chat is now `/graves list`

## 0.2.0 - 2026-12-24

If you go back to an older version, it cannot read graves of a tier or of a player killed by another player. Their files are not deleted.

### Added

- `/graves tp` can have a wait, a time between two teleports and a price in money (`teleport.wait`, `teleport.cooldown`, `teleport.cost-money`). All are off by default
- Players with the permission `boundgrave.tier.<name>` can have graves that last longer, more graves, and their own rules for `/graves tp`
- For deaths by another player, `pvp.on-death: drop` makes no grave, and `pvp.killer-can-open` lets the killer open it right away
- The list of graves has buttons for the compass and for teleporting, and `/graves deaths` one for giving the items back

### Changed

- New look for the chat: a mark shows whether something worked, and commands can be clicked
- Worlds are called the Overworld, the Nether and the End instead of `world_nether` and so on

## 0.1.3 - 2026-12-23

### Changed

- Time the server is stopped no longer counts for `expire-after` and `public-after`

### Fixed

- Dying again on the way back made graves with nothing but the grave compass in them, which pushed out the real grave at `max-per-player`
- A death that another plugin called off late, or for which it kept the inventory, duplicated the items
- A grave whose block was removed, for example on the platform in the End, could not be opened any more
- No grave was made when dying deep under water
- Collecting a grave put on pumpkins, heads and armour with the curse of binding
- Graves with more than 1024 stacks could not be read after a restart
- `/graves tp` could put you inside a block under a low ceiling, or at the grave of someone who used your name before
- `/graves restore` gave a part of the items when one of them could not be read, and too little experience with `xp: all`
- After changing `grave.block`, the old blocks of existing graves stayed in the world
- Leaving the End gave a grave compass

## 0.1.2 - 2026-12-23

### Added

- New placeholder `{contents}` for that text

### Changed

- The text above a grave is in the owner's language, also in existing configs that keep the default lines

## 0.1.1 - 2026-12-23

### Added

- Sends anonymous usage statistics to bStats; turn it off in `plugins/bStats/config.yml`

### Fixed

- Horse armour, saddles and other animal gear in a grave could be lost when collecting it
- With `on-expire: DROP`, graves in a world that is not loaded were deleted
- Items could come back a second time after a restart when the disk refused to change a grave's file
- `xp: ALL` gave the experience twice to players who keep their level
- Spectators could collect graves, and a death cancelled by another plugin could still make one

## 0.1.0 - 2026-12-02

First version.

### Added

- Grave on death: the player's head with a hologram, holding the items and experience
- Right click to collect (armour is put on, leftovers stay in the grave), break to drop
- Sneak and right click to look inside without taking anything (with pages for large graves)
- A grave compass after respawning, also with `/graves compass`
- `/graves tp` to your grave for experience levels (off by default), and for admins to any grave
- Owner-only at first, public after a configurable time; expiry with drop or delete
- Protection from explosions, pistons, liquids and mobs; safe placement
- Placement avoids spots where the player could not build (works with any protection plugin)
- Graves are kept across restarts
- Death log with `/graves deaths` and `/graves restore` for admins
- Ignored items that drop as usual; any block instead of the head
- Worlds where no graves are made
- BoundPack backpack contents go into the grave
- English and Japanese
