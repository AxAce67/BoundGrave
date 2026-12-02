<div align="center">

<img src=".github/icon.png" width="96" height="96" alt="">

# BoundGrave

Graves for Minecraft servers (Paper / Purpur): a player's items and experience wait where they died

[![build](https://img.shields.io/github/actions/workflow/status/AxAce67/BoundGrave/ci.yml?branch=main&label=build)](https://github.com/AxAce67/BoundGrave/actions/workflows/ci.yml) [![license](https://img.shields.io/github/license/AxAce67/BoundGrave)](LICENSE)<br>
![Minecraft](https://img.shields.io/badge/Minecraft-1.20.6%E2%80%9326.3-62B47A) ![server](https://img.shields.io/badge/server-Paper%20%7C%20Purpur-1E88E5) ![Java](https://img.shields.io/badge/Java-21%2B-E76F00)

**English** | [日本語](README.ja.md)

</div>

When a player dies, their head is placed where they died with a hologram above it, and the items and
experience go into it instead of scattering on the ground.

- **Right click** the grave to get everything back. Armour goes straight onto empty armour slots, and what
  does not fit into the inventory stays in the grave.
- **Sneak and right click** to look inside without taking anything.
- **Break** it to drop everything on the spot.
- Only the owner can open it at first; after `public-after` anyone can.
- Safe from explosions, pistons, flowing water and lava, and mobs.
- Placed on a free spot: out of lava and water, beside a wall, or on solid ground after falling into the void.
  Spots where the player could not build (WorldGuard, GriefPrevention and other protection plugins) are
  avoided when there is another one nearby.
- Items you choose never go into graves. The grave block can be any block instead of the head.
- A **death log** for admins: `/graves deaths <player>` shows what they had, `/graves restore` gives it back.
- Expires after `expire-after`: the items drop where the grave was, or are deleted.
- A **grave compass** after respawning points to the grave; right click it for coordinates, distance and time
  left. It disappears when the grave is gone.
- Optional `/graves tp` to your grave for a few experience levels (off by default; admins can always).
- Kept across restarts. `/graves` lists your graves with coordinates and time left.
- Graves can be turned off in chosen worlds.
- With [BoundPack](https://github.com/AxAce67/BoundPack) and `on-death: drop`, the backpack contents go into the
  grave too.
- English and Japanese, per player

## Requirements

- Paper 1.20.6 – 26.x, or a fork such as Purpur. Spigot and Folia are not supported.
- Java 21 or newer

## Commands

| Command | Permission | |
|---|---|---|
| `/graves` | `boundgrave.use` | Your graves, coordinates and time left |
| `/graves compass [number]` | `boundgrave.use` | A compass to one of your graves (default: the newest) |
| `/graves tp [number]` | `boundgrave.use` | Teleport to your grave, when `teleport.enabled` (costs levels) |
| `/graves tp <player> [number]` | `boundgrave.admin` | Teleport to another player's grave |
| `/graves list <player>` | `boundgrave.admin` | Another player's graves |
| `/graves deaths <player>` | `boundgrave.admin` | What a player had in their last deaths |
| `/graves restore <player> <number>` | `boundgrave.admin` | Give those items and XP back (player must be online) |
| `/graves reload` | `boundgrave.admin` | Reload config and messages |

`boundgrave.use` (everyone) gets a grave on death. `boundgrave.admin` (operators) can open and break any grave.

## Configuration

```yaml
language: auto            # auto (each player's game language), en, ja

grave:
  expire-after: 30m       # 45s, 30m, 2h, 1d or never
  on-expire: drop         # drop, or delete
  public-after: 15m       # never: only the owner (and admins)
  max-per-player: 5       # the oldest grave expires early beyond this; 0 = no limit
  xp: dropped             # dropped (what Minecraft would drop), all, or none
  search-radius: 5
  death-message: true
  keep-leftovers: true    # false: what does not fit is dropped at the feet
  disabled-worlds: []
  ignored-items: []       # e.g. [TOTEM_OF_UNDYING]
  respect-protection: true
  block: PLAYER_HEAD      # or any other block
  hologram:
    enabled: true
    lines:                # {player} {items} {xp} {time}
      - "<gold>{player}"
      - "<gray>{items} items · {xp} XP"
      - "<yellow>{time}"

death-log:
  keep: 10                # deaths per player, 0 = off

compass:
  enabled: true
  on-respawn: true

teleport:
  enabled: false
  cost-levels: 5
```

With `keepInventory` nothing is put into a grave. To change messages, create
`plugins/BoundGrave/lang/messages_en.properties` (or `messages_ja`) with only the keys you want to change.

## How items stay safe

- The grave is written to `plugins/BoundGrave/graves/` before the items are taken from the death drops. If
  that fails, the items drop normally.
- Right after the death the player's emptied inventory is saved, and when a grave is collected the player is
  saved before the grave file is deleted, so a crash cannot leave the items in both places or in neither.
- If the world was not saved after a grave was made, the head is put back when its chunk loads.

CI runs bots on real servers for every change: creation, protection, collecting, breaking, restarts, public
access, expiry, and BoundPack contents.

## Building

```bash
./gradlew build                     # jar in build/libs, runs the unit tests
./gradlew runServer                 # test server
scripts/e2e-test.sh 1.20.6 1.21.11  # bot test on real servers (needs Node.js)
```

Set `BOUNDPACK_JAR=/path/to/BoundPack.jar` to include the BoundPack test.

## License

[MIT](LICENSE)
