# Changelog

All notable changes to this project are documented here. Versions follow
[Semantic Versioning](https://semver.org/).

## 0.3.1 - 2026-12-25

- Fixed: `/graves reload` with a mistake in `config.yml` put every setting back to its default. Now the settings stay as
  they were, and the console says where the mistake is

## 0.3.0 - 2026-12-24

- `/graves` opens a menu of your graves side by side, with the place, the time left, the number of items and the
  distance. Left click teleports, when that is allowed, and right click gives a compass. The list in the chat is now
  `/graves list`
- Graves can be shown on the map of [FeatherMap](https://github.com/AxAce67/FeatherMap): `map.feathermap: true`. It is
  off by default, because everyone who can open the map sees where the graves are

## 0.2.0 - 2026-12-24

- `/graves tp` can have a wait (`teleport.wait`), called off by moving or being hurt, a time between two teleports (`teleport.cooldown`) and a price in money (`teleport.cost-money`, through Vault). All are off by default
- Tiers: players with the permission `boundgrave.tier.<name>` can have graves that last longer, more graves, and their own rules for `/graves tp`
- Deaths by another player: `pvp.on-death: drop` makes no grave, and `pvp.killer-can-open` lets the killer open it right away
- New look for the chat: a mark shows whether something worked, lists and help are easier to read, and commands can be clicked
- The list of graves has buttons for the compass and for teleporting, and `/graves deaths` one for giving the items back
- The Overworld, the Nether and the End are called by their names instead of `world`, `world_nether` and `world_the_end`
- Messages you changed in `lang/` keep working
- If you go back to an older version: it cannot read graves of a tier or of a player killed by another player. Their files are not deleted

## 0.1.3 - 2026-12-23

- Time the server is stopped no longer counts for `expire-after` and `public-after`
- Fixed: dying again on the way back made graves with nothing but the grave compass in them, which pushed out the real grave at `max-per-player`
- Fixed: a death that another plugin called off late, or for which it kept the inventory, duplicated the items
- Fixed: a grave whose block was removed, for example on the platform in the End, could not be opened any more. The block and the text come back
- Fixed: no grave was made when dying deep under water
- Fixed: collecting a grave put on pumpkins, heads and armour with the curse of binding
- Fixed: graves with more than 1024 stacks could not be read after a restart
- Fixed: `/graves tp` could put you inside a block under a low ceiling, or at the grave of someone who used your name before
- Fixed: `/graves restore` gave a part of the items when one of them could not be read, and too little experience with `xp: all`
- Fixed: after changing `grave.block`, the old blocks of existing graves stayed in the world
- Fixed: leaving the End gave a grave compass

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
