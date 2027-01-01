<div align="center">

<img src=".github/icon.png" width="96" height="96" alt="">

# BoundGrave

Puts a grave where a player dies and keeps their items and experience in it (Minecraft plugin, Paper / Purpur)

[![build](https://img.shields.io/github/actions/workflow/status/AxAce67/BoundGrave/ci.yml?branch=main&label=build)](https://github.com/AxAce67/BoundGrave/actions/workflows/ci.yml) [![release](https://img.shields.io/github/v/release/AxAce67/BoundGrave?include_prereleases&label=release)](https://github.com/AxAce67/BoundGrave/releases) [![license](https://img.shields.io/github/license/AxAce67/BoundGrave)](LICENSE)<br>
![Minecraft](https://img.shields.io/badge/Minecraft-1.20.6%E2%80%9326.3-62B47A) ![server](https://img.shields.io/badge/server-Paper%20%7C%20Purpur-1E88E5) ![Java](https://img.shields.io/badge/Java-21%2B-E76F00)

**English** | [日本語](README.ja.md)

</div>

Download: [CraftShelf](https://shelf.aki.sh/en/p/boundgrave) · [GitHub Releases](https://github.com/AxAce67/BoundGrave/releases)

When you die, a grave marked with your character’s head holds your items and experience. Follow the compass you get when you respawn, then right-click the grave to collect them.

<img src=".github/images/en/grave.jpg" width="100%" alt="A grave, with what is in it and the time left">

## Features

- Right-click to collect your gear. Armour goes straight into empty armour slots. Anything you cannot carry stays in the grave
- Sneak and right-click to look inside without taking anything. Break it to drop everything there
- For the first 15 minutes only the owner can open it, then anyone can. After 30 minutes it expires and the items drop. Both times can be changed
- Explosions, pistons, water, lava and mobs do not break it, and it is still there after a restart. If you die in lava, water or the void, the grave goes to a free spot nearby. Places where the player could not build, for example because of WorldGuard, are avoided if possible
- `/graves` shows your graves side by side, with the place, the time left and how much is in them. Right-click one for a compass that points to it. You also get one after respawning
- Players can teleport to their graves if you turn it on, with a wait, a time between two teleports and a price in levels or money
- Players with a permission can get more: graves that last longer, free teleports and so on. When a player is killed by another, there can be no grave, or one the killer may open. Admins can see what a player had when they died, and give it back
- With [BoundPack](https://github.com/AxAce67/BoundPack) set to `on-death: drop`, the backpack goes into the grave too. Graves can also be shown on the map of [FeatherMap](https://github.com/AxAce67/FeatherMap) (off by default)

## Getting started

1. Put the jar in `plugins/` and start the server. From now on, a grave appears when someone dies.
2. Change the times and other settings in `plugins/BoundGrave/config.yml`, then run `/graves reload`.

In worlds with keepInventory nothing is dropped, so there are no graves.

### Lost your compass?

1. Open `/graves` and check the location and time left for each grave.
2. Right-click the grave in the list to get a replacement compass. For your newest grave, run `/graves compass`.
3. At the grave, sneak and right-click to check the contents. Stand up and right-click to collect them.

![Checking the grave and recovering armour](docs/images/recover-en.gif)

### From respawn to wearing your armour again

Follow the compass after respawning. Sneak and right-click the grave to look inside, then stand up and right-click to collect your gear. The chestplate goes straight into the empty armour slot.

This grave held 13 items and 56 XP. Anything that does not fit stays in the grave. Check the timer, make room and right-click again.

<details>
<summary>Watch · From respawn to wearing your armour again</summary>

![Following the compass, inspecting the grave and getting the chestplate back](docs/images/grave-en.gif)

</details>

## Commands and permissions

| Command | Permission | |
|---|---|---|
| `/graves` | `boundgrave.use` | A menu of your graves. Left click to teleport (when allowed), right click for a compass |
| `/graves list` | `boundgrave.use` | The same list in the chat |
| `/graves compass [number]` | `boundgrave.use` | A compass to one of your graves (default: the newest) |
| `/graves tp [number]` | `boundgrave.use` | Teleport to your grave, when `teleport.enabled` |
| `/graves tp <player> [number]` | `boundgrave.admin` | Teleport to another player's grave |
| `/graves list <player>` | `boundgrave.admin` | Another player's graves |
| `/graves deaths <player>` | `boundgrave.admin` | What a player had in their last deaths |
| `/graves restore <player> <number>` | `boundgrave.admin` | Give those items and XP back (player must be online) |
| `/graves recover [UUID]` | `boundgrave.admin` | List graves in unloaded worlds. Supply the grave UUID to return the remaining items and XP to the online owner. |
| `/graves reload` | `boundgrave.admin` | Reload config and messages |

A world may be temporarily unloaded. Verify it was retired before recovery. If the inventory fills up, the rest stays in the grave. Recovering consumes the original contents. Do not also restore the same death from history.

`boundgrave.use` (everyone) gets a grave on death. `boundgrave.admin` (operators) can open and break any grave, and teleport for free and without a wait.

## Configuration

These are in `plugins/BoundGrave/config.yml`, with comments. Times are written as `45s`, `30m`, `2h`, `1d` or `never`.

| Option | Default | |
|---|---|---|
| `language` | `auto` | Language of the messages. `auto` is the language of each player's game |
| `update-check` | `true` | Tell admins and the console when a new version is out |
| `grave.expire-after` | `30m` | How long a grave lasts |
| `grave.on-expire` | `drop` | What happens then: `drop` the items or `delete` them |
| `grave.public-after` | `15m` | When anyone can open it. With `never`, only the owner and admins can |
| `grave.max-per-player` | `5` | Graves per player. Beyond this the oldest expires early. `0` for no limit |
| `grave.xp` | `dropped` | Experience in the grave: what Minecraft would drop (`dropped`), `all` or `none` |
| `grave.search-radius` | `5` | How far to look for a free spot, in blocks |
| `grave.death-message` | `true` | Tell the player where the grave is |
| `grave.keep-leftovers` | `true` | Keep what does not fit in the grave. With `false` it drops at the feet |
| `grave.disabled-worlds` | none | Worlds without graves |
| `grave.ignored-items` | none | Items that never go into a grave, e.g. `[TOTEM_OF_UNDYING]` |
| `grave.respect-protection` | `true` | Avoid places where the player could not build |
| `grave.block` | `PLAYER_HEAD` | The grave block |
| `grave.hologram` | on | The text above it, with `{player}`, `{contents}`, `{items}`, `{xp}` and `{time}` |
| `death-log.keep` | `10` | Deaths remembered per player. `0` for none |
| `compass.enabled`, `compass.on-respawn` | `true` | Whether there is a compass, and whether players get it on respawning |
| `teleport.enabled` | `false` | Let everyone use `/graves tp`. Admins always can |
| `teleport.cost-levels` | `5` | Levels `/graves tp` costs |
| `teleport.cost-money` | `0` | Money `/graves tp` costs. Needs Vault and an economy plugin |
| `teleport.wait` | `0s` | Time to wait before the teleport |
| `teleport.cancel-on-move`, `teleport.cancel-on-damage` | `true` | Call it off when the player moves or is hurt during the wait |
| `teleport.cooldown` | `0s` | Time until the next teleport |
| `pvp.on-death` | `grave` | When killed by another player. `drop`: no grave, the items fall as usual |
| `pvp.killer-can-open` | `false` | The killer can open the grave without waiting |
| `map.feathermap` | `false` | Show graves on the map of [FeatherMap](https://github.com/AxAce67/FeatherMap) with the owner's name, the number of items and the time left. Everyone who can open the map sees them |
| `tiers` | none | Values for players with a permission, see below |

### Other values for some players

For VIPs and the like, add a name of your choice under `tiers` and give those players the permission `boundgrave.tier.<name>`, for example with LuckPerms. Operators do not have it by themselves.

```yaml
tiers:
  vip:
    expire-after: 2h
    max-per-player: 10
    teleport:
      enabled: true
      cost-levels: 0
```

A tier can have `expire-after`, `public-after`, `max-per-player` and everything under `teleport`. What you leave out is the same as for everyone else. A player with more than one permission gets the tier that comes first.

To change messages, create `plugins/BoundGrave/lang/messages_en.properties` with only the ones you want to change.

## How items stay safe

- The grave is saved to `plugins/BoundGrave/graves/` before the items are taken from the drops. If that fails, they drop as usual.
- Right after the death the emptied inventory is saved. When a grave is collected, the player is saved before the grave file is
  deleted. So a crash in between neither duplicates the items nor loses them.
- If the world was not saved after the grave was made, the head is put back when that place loads.

Every change to the code is tried on real servers with bots: making graves, protection, collecting, restarts, expiry and more.

## Requirements

- Paper 1.20.6 to 26.3, or a fork such as Purpur. It does not run on Spigot or Folia
- Java 21 or newer
- Messages are in English and Japanese, in the language of each player's game
- Sends anonymous usage statistics (server version, number of players and the like) to [bStats](https://bstats.org). To turn it off, set `enabled: false` in `plugins/bStats/config.yml`
- Asks [CraftShelf](https://shelf.aki.sh) twice a day whether a new version is out. It sends only the versions of this plugin and of Minecraft. To turn it off, set `update-check: false` in `config.yml`

## Building

```bash
./gradlew build                     # jar in build/libs, runs the unit tests
./gradlew runServer                 # test server
scripts/e2e-test.sh 1.20.6 1.21.11  # bot test on real servers (needs Node.js)
```

Set `BOUNDPACK_JAR=/path/to/BoundPack.jar` to include the BoundPack test, and `VAULT_JAR` and `BALLAST_JAR` (Ballast Economy) to pay with money. `FEATHERMAP_JAR` includes the map.

## License

[MIT](LICENSE)
