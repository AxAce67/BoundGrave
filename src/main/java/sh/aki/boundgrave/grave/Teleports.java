package sh.aki.boundgrave.grave;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.scheduler.BukkitTask;
import sh.aki.boundgrave.BoundGravePlugin;
import sh.aki.boundgrave.config.Durations;
import sh.aki.boundgrave.config.PluginConfig.Teleport;
import sh.aki.boundgrave.i18n.Messages;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** {@code /graves tp}: the wait, what it costs and the time between two teleports. Only on the main thread. */
public final class Teleports implements Listener {

    /** A teleport, and when its cooldown ends as it was set then. */
    private record Used(long at, long until) {
    }

    private record Waiting(BukkitTask task, Teleport terms) {
    }

    private static final String ADMIN = "boundgrave.admin";
    private final BoundGravePlugin plugin;
    private final Map<UUID, Waiting> waiting = new HashMap<>();
    /** Each player's last teleport, until its cooldown is over. */
    private final Map<UUID, Used> used = new HashMap<>();

    public Teleports(BoundGravePlugin plugin) {
        this.plugin = plugin;
    }

    /** Whether the player may teleport to their own graves. */
    public boolean offered(Player player) {
        return player.hasPermission(ADMIN) || rules(player).enabled();
    }

    /** What {@link #to} costs the player, in their language, or "" when it is free. */
    public String price(Player player) {
        return player.hasPermission(ADMIN) ? "" : cost(player, rules(player));
    }

    /** By the rules for this player. */
    public void to(Player player, Graves.Grave grave) {
        if (player.hasPermission(ADMIN)) {
            now(player, grave);
        } else {
            request(player, grave, rules(player));
        }
    }

    private Teleport rules(Player player) {
        return plugin.settings().tierFor(player::hasPermission).teleport();
    }

    /** An admin: at once and free. */
    private void now(Player player, Graves.Grave grave) {
        cancel(player, null);
        go(player, grave.record().id(), new Teleport(true, 0, 0, 0, 0, false, false));
    }

    private void request(Player player, Graves.Grave grave, Teleport terms) {
        Messages m = plugin.messages();
        // A shorter cooldown, from the config or a permission given since, counts at once.
        Used last = used.get(player.getUniqueId());
        long left = last == null ? 0
                : Math.min(last.until(), last.at() + terms.cooldownSeconds() * 1000L) - System.currentTimeMillis();
        if (left > 0) {
            m.send(player, "tp.cooldown", Durations.format((left + 999) / 1000));
            return;
        }
        used.remove(player.getUniqueId());
        if (plugin.graves().location(grave) == null) {
            m.send(player, "tp.no-world");
            return;
        }
        if (!canPay(player, terms)) {
            return;
        }
        cancel(player, null);
        UUID id = grave.record().id();
        if (terms.waitSeconds() == 0) {
            go(player, id, terms);
            return;
        }
        m.send(player, terms.cancelOnMove() ? "tp.wait-still" : "tp.wait", terms.waitSeconds());
        Location from = player.getLocation();
        BukkitTask task = plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            waiting.remove(player.getUniqueId());
            Location now = player.getLocation();
            // Riding does not come as moves either.
            if (terms.cancelOnMove() && (now.getWorld() != from.getWorld() || now.distanceSquared(from) > 4)) {
                m.send(player, "tp.cancelled-move");
                return;
            }
            go(player, id, terms);
        }, terms.waitSeconds() * 20);
        waiting.put(player.getUniqueId(), new Waiting(task, terms));
    }

    private void go(Player player, UUID id, Teleport terms) {
        Messages m = plugin.messages();
        Graves.Grave grave = plugin.graves().byId(id).orElse(null);
        if (grave == null) {
            m.send(player, "tp.gone");
            return;
        }
        Location at = plugin.graves().location(grave);
        if (at == null) {
            m.send(player, "tp.no-world");
            return;
        }
        if (!canPay(player, terms)) {
            return;
        }
        Money money = terms.costMoney() > 0 ? money() : null;
        if (money != null && !money.take(player, terms.costMoney())) {
            m.send(player, "tp.failed");
            return;
        }
        at = standBy(at);
        at.setYaw(player.getLocation().getYaw());
        at.setPitch(player.getLocation().getPitch());
        if (!player.teleport(at)) {
            if (money != null && !money.give(player, terms.costMoney())) {
                plugin.getLogger().severe("Could not give " + money.format(terms.costMoney()) + " back to " + player.getName()
                        + " after a teleport that did not happen");
            }
            m.send(player, "tp.failed");
            return;
        }
        player.setLevel(Math.max(0, player.getLevel() - terms.costLevels()));
        if (terms.cooldownSeconds() > 0) {
            long now = System.currentTimeMillis();
            used.put(player.getUniqueId(), new Used(now, now + terms.cooldownSeconds() * 1000L));
        }
        if (money != null) {
            m.send(player, "tp.done-cost", cost(player, terms));
        } else {
            m.send(player, terms.costLevels() > 0 ? "tp.done" : "tp.done-free", terms.costLevels());
        }
    }

    private boolean canPay(Player player, Teleport terms) {
        Messages m = plugin.messages();
        if (player.getLevel() < terms.costLevels()) {
            m.send(player, "tp.too-expensive", terms.costLevels());
            return false;
        }
        if (terms.costMoney() > 0) {
            Money money = money();
            if (money == null) {
                m.send(player, "tp.no-economy");
                return false;
            }
            double balance = money.balance(player);
            if (balance < terms.costMoney()) {
                m.send(player, "tp.no-money", money.format(terms.costMoney()), money.format(balance));
                return false;
            }
        }
        return true;
    }

    /** What a teleport costs in the player's language, or "" when it is free. */
    private String cost(Player player, Teleport terms) {
        Messages m = plugin.messages();
        String lang = m.languageOf(player);
        String levels = m.raw(lang, "cost.levels").replace("{0}", Integer.toString(terms.costLevels()));
        Money money = terms.costMoney() > 0 ? money() : null;
        if (money == null) {
            return terms.costLevels() > 0 ? levels : "";
        }
        String amount = money.format(terms.costMoney());
        return terms.costLevels() > 0 ? m.raw(lang, "cost.both").replace("{0}", levels).replace("{1}", amount) : amount;
    }

    private static Money money() {
        return hasVault() ? Money.find() : null;
    }

    private static boolean hasVault() {
        return Bukkit.getPluginManager().isPluginEnabled("Vault") || Bukkit.getPluginManager().isPluginEnabled("VaultUnlocked");
    }

    /** For a warning after the start: money is asked for, but there is none on this server. */
    public static boolean noEconomy() {
        return money() == null;
    }

    private void cancel(Player player, String why) {
        Waiting w = waiting.remove(player.getUniqueId());
        if (w != null) {
            w.task().cancel();
            if (why != null) {
                plugin.messages().send(player, why);
            }
        }
    }

    private Teleport terms(Player player) {
        Waiting w = waiting.get(player.getUniqueId());
        return w == null ? null : w.terms();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!waiting.isEmpty() && event.hasChangedBlock()) {
            moved(event.getPlayer());
        }
    }

    /** Teleports do not come as moves. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        moved(event.getPlayer());
    }

    private void moved(Player player) {
        Teleport t = terms(player);
        if (t != null && t.cancelOnMove()) {
            cancel(player, "tp.cancelled-move");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            Teleport t = terms(player);
            if (t != null && t.cancelOnDamage()) {
                cancel(player, "tp.cancelled-damage");
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        cancel(event.getPlayer(), "tp.cancelled-damage");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cancel(event.getPlayer(), null);
        used.values().removeIf(u -> u.until() < System.currentTimeMillis());
    }

    /** On top of the grave, or beside it when a ceiling is in the way. */
    private static Location standBy(Location grave) {
        Location top = grave.clone().add(0, 1, 0);
        if (fits(top)) {
            return top;
        }
        for (int dy = 0; dy >= -1; dy--) {
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
                Location side = grave.clone().add(d[0], dy, d[1]);
                if (fits(side) && side.clone().subtract(0, 1, 0).getBlock().isSolid()) {
                    return side;
                }
            }
        }
        return top;
    }

    private static boolean fits(Location feet) {
        Block b = feet.getBlock();
        return b.isPassable() && !b.isLiquid() && b.getRelative(BlockFace.UP).isPassable();
    }
}
