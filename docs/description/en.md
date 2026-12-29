When you die, a grave marked with your character’s head holds your items and experience. Follow the compass you get when you respawn, then right-click the grave to collect them.

## Using a grave

### From respawn to wearing your armour again

![Following the compass, inspecting the grave and getting the chestplate back](../images/grave-en.gif)

Follow the compass back after respawning. Right-click the grave while standing to collect your gear. Here the chestplate goes straight into the empty armour slot.

### When your inventory is full

![Checking the contents before collecting gear](../images/recover-en.gif)

Sneak and right-click to look inside. Items that do not fit stay in the grave, so make room and right-click again while standing. Breaking the grave drops the remaining items on the ground.

### Find your graves

![The menu with your graves](../images/graves-en.webp)

`/graves` shows where your graves are, the time left and how much is in each one. Right-click one for a compass that points to it.

### Died again on the way back?

`/graves compass` points to your latest grave. To recover the first set of gear, open `/graves` and right-click the older entry.

## Features

### Keeping the items safe

- For the first 15 minutes, only the owner can open the grave
- After 30 minutes it expires and the items drop. Both times can be changed
- Explosions, pistons, water, lava and mobs do not break it. It is still there after a restart
- If you die in lava or the void, the grave goes to a free spot nearby

### Finding your grave

- After respawning you get a compass that points to the grave
- Players can teleport to their graves if you turn it on. You can set a wait and a price

### For admins

- See what a player had when they died, and give it back
- With permissions, some players can get graves that last longer or free teleports
- When a player is killed by another, there can be no grave, or one the killer may open

### With other plugins

- [BoundPack](https://shelf.aki.sh/en/p/boundpack): with `on-death: drop`, the backpack goes into the grave too
- [FeatherMap](https://shelf.aki.sh/en/p/feathermap): graves can be shown on the map (off by default)
- WorldGuard and others: places where the player could not build are avoided if possible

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

## Troubleshooting

### No grave appears

There is no grave when one of these is true:

- The game rule `keepInventory` (`keep_inventory` from 1.21.11) is on
- The player died in a world listed in `grave.disabled-worlds`
- `pvp.on-death` is `drop` and another player killed them
- They had no items and no experience

### I cannot find my grave

`/graves` shows where it is and the time left. If nothing is listed, the grave has expired, someone has opened it, or there was none.

### The grave expired and the items are gone

When a grave expires, its items fall to the ground and disappear after a while, like any dropped item. Admins can see what a player had with `/graves deaths <player>` and give it back with `/graves restore <player> <number>`, while that player is online. The list also has what the player already got back, so ask them first.

### Someone else opened my grave

By default, anyone can open a grave after 15 minutes. With `grave.public-after: never`, only the owner and admins can.

### `/graves tp` does not work

By default, only admins can use it. Set `teleport.enabled: true` to let everyone use it. It costs 5 levels each time; set `teleport.cost-levels: 0` to make it free.

## Requirements

- Paper 1.20.6 to 26.3, or a fork such as Purpur. It does not run on Spigot or Folia
- Java 21 or newer
- Messages are in English and Japanese, in the language of each player's game

### Connections to other sites

- Sends anonymous usage statistics (server version, number of players and the like) to [bStats](https://bstats.org). To turn it off, set `enabled: false` in `plugins/bStats/config.yml`
- Asks [CraftShelf](https://shelf.aki.sh) twice a day whether a new version is out. It sends only the versions of this plugin and of Minecraft. To turn it off, set `update-check: false` in `config.yml`

This is a beta. If something is wrong, please report it on [GitHub](https://github.com/AxAce67/BoundGrave/issues).
