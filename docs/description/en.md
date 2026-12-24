When a player dies, a grave with their head appears on the spot. Their items and experience go into it instead of scattering on the ground.

## Using a grave

### Get your items back

![A grave, with what is in it and the time left](https://shelf.aki.sh/media/33b9367ee60f2506e9dd78995e92de056999b7a74a06b3ba555476f0b374c6f1)

Right-click the grave to get everything back. Armour goes on if the slot is free, and what does not fit stays in the grave. Above the grave you can see how much is in it and the time left.

### Look inside

![Looking at what is in a grave](https://shelf.aki.sh/media/5f71c09cd60cd004f08ce9cf3fb4f91c482a0e41a96a65fb28b88d7e104a4331)

Sneak and right-click to look inside without taking anything. Break it to drop everything there.

## Features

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

## Commands

| Command | |
|---|---|
| `/graves` | A menu of your graves |
| `/graves compass [number]` | Get a compass to a grave |
| `/graves tp [number]` | Go to your grave (if turned on in the settings) |
| `/graves deaths <player>` | See what someone had when they died (admins) |
| `/graves restore <player> <number>` | Give those items back (admins) |

The other commands, the permissions and the settings are in the [README](https://github.com/AxAce67/BoundGrave#readme).

## Requirements

- Paper 1.20.6 to 26.3, or a fork such as Purpur. It does not run on Spigot or Folia
- Java 21 or newer
- Messages are in English and Japanese, in the language of each player's game
- Sends anonymous usage statistics (server version, number of players and the like) to [bStats](https://bstats.org). To turn it off, set `enabled: false` in `plugins/bStats/config.yml`

This is a beta. If something is wrong, please report it on [GitHub](https://github.com/AxAce67/BoundGrave/issues).
