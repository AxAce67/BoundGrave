package sh.aki.boundgrave.command;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import sh.aki.boundgrave.BoundGravePlugin;
import sh.aki.boundgrave.config.Durations;
import sh.aki.boundgrave.grave.GraveRecord;
import sh.aki.boundgrave.grave.Graves;
import sh.aki.boundgrave.i18n.Messages;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class GravesCommand implements TabExecutor {

    private static final String ADMIN = "boundgrave.admin";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm").withZone(ZoneId.systemDefault());
    private final BoundGravePlugin plugin;

    public GravesCommand(BoundGravePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Messages m = plugin.messages();
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "" -> {
                if (sender instanceof Player p) {
                    list(sender, plugin.graves().of(p.getUniqueId()), null);
                } else {
                    help(sender);
                }
            }
            case "help" -> help(sender);
            case "tp" -> teleport(sender, args);
            case "deaths" -> deaths(sender, args);
            case "restore" -> restore(sender, args);
            case "compass" -> compass(sender, args);
            case "list" -> {
                if (!sender.hasPermission(ADMIN)) {
                    m.send(sender, "error.no-permission");
                } else if (args.length < 2) {
                    m.send(sender, "usage.list");
                } else {
                    list(sender, plugin.graves().ofName(args[1]), args[1]);
                }
            }
            case "reload" -> {
                if (!sender.hasPermission(ADMIN)) {
                    m.send(sender, "error.no-permission");
                    return true;
                }
                plugin.reload();
                int warnings = plugin.settings().warnings().size();
                if (warnings == 0) {
                    m.send(sender, "reload.done");
                } else {
                    m.send(sender, "reload.warnings", warnings);
                }
            }
            default -> m.send(sender, "error.unknown", args[0]);
        }
        return true;
    }

    private void list(CommandSender sender, List<Graves.Grave> graves, String owner) {
        Messages m = plugin.messages();
        if (graves.isEmpty()) {
            m.send(sender, owner == null ? "list.none" : "list.none-other", owner == null ? "" : owner);
            return;
        }
        m.send(sender, "list.header", graves.size());
        for (int i = 0; i < graves.size(); i++) {
            Graves.Grave g = graves.get(i);
            GraveRecord r = g.record();
            World w = Bukkit.getWorld(r.world());
            long left = plugin.graves().secondsLeft(g);
            m.send(sender, "list.entry", m.world(sender, w), r.x(), r.y(), r.z(), g.itemCount(), r.xp(),
                    left == Durations.NEVER ? "∞" : Durations.format(left), i + 1, buttons(sender, i + 1, owner));
        }
    }

    /** What can be done with a grave of the list: only what this player may do on this server. */
    private Component buttons(CommandSender sender, int number, String owner) {
        if (!(sender instanceof Player)) {
            return Component.empty();
        }
        Messages m = plugin.messages();
        boolean admin = sender.hasPermission(ADMIN);
        if (owner != null) {
            return m.get(sender, "button.tp-other", number, owner);
        }
        Component all = Component.empty();
        if (plugin.settings().compass().enabled()) {
            all = all.append(m.get(sender, "button.compass", number)).append(Component.space());
        }
        int cost = admin ? 0 : plugin.settings().teleport().costLevels();
        if (admin || plugin.settings().teleport().enabled()) {
            all = all.append(m.get(sender, cost > 0 ? "button.tp-cost" : "button.tp", number, cost));
        }
        return all;
    }

    /** {@code /graves tp [number]} for your own graves, {@code /graves tp <player> [number]} for admins. */
    private void teleport(CommandSender sender, String[] args) {
        Messages m = plugin.messages();
        if (!(sender instanceof Player player)) {
            m.send(sender, "error.player-only");
            return;
        }
        boolean admin = player.hasPermission(ADMIN);
        String target = player.getName();
        String number = args.length >= 2 ? args[1] : null;
        if (args.length >= 2 && !args[1].matches("\\d+")) {
            if (!admin) {
                m.send(player, "error.no-permission");
                return;
            }
            target = args[1];
            number = args.length >= 3 ? args[2] : null;
        } else if (!admin && !plugin.settings().teleport().enabled()) {
            m.send(player, "tp.disabled");
            return;
        }
        Graves.Grave g = pick(sender, target.equals(player.getName())
                ? plugin.graves().of(player.getUniqueId()) : plugin.graves().ofName(target), number, target);
        if (g == null) {
            return;
        }
        int cost = admin ? 0 : plugin.settings().teleport().costLevels();
        if (player.getLevel() < cost) {
            m.send(player, "tp.too-expensive", cost);
            return;
        }
        Location at = plugin.graves().location(g);
        if (at == null) {
            m.send(player, "tp.no-world");
            return;
        }
        at = standBy(at);
        at.setYaw(player.getLocation().getYaw());
        at.setPitch(player.getLocation().getPitch());
        if (player.teleport(at)) {
            player.setLevel(player.getLevel() - cost);
            m.send(player, cost > 0 ? "tp.done" : "tp.done-free", cost);
        }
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

    private UUID uuidOf(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online.getUniqueId();
        }
        OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);
        return cached == null ? null : cached.getUniqueId();
    }

    private void deaths(CommandSender sender, String[] args) {
        Messages m = plugin.messages();
        if (!sender.hasPermission(ADMIN)) {
            m.send(sender, "error.no-permission");
            return;
        }
        if (args.length < 2) {
            m.send(sender, "usage.deaths");
            return;
        }
        UUID id = uuidOf(args[1]);
        List<GraveRecord> log = id == null ? List.of() : plugin.deathLog().of(id);
        if (log.isEmpty()) {
            m.send(sender, "deaths.none", args[1]);
            return;
        }
        m.send(sender, "deaths.header", args[1], log.size());
        for (int i = 0; i < log.size(); i++) {
            GraveRecord r = log.get(i);
            World w = Bukkit.getWorld(r.world());
            m.send(sender, "deaths.entry", i + 1, TIME.format(Instant.ofEpochMilli(r.createdAt())),
                    m.world(sender, w), r.x(), r.y(), r.z(), r.items().size(), r.xp(),
                    sender instanceof Player && Bukkit.getPlayer(id) != null
                            ? m.get(sender, "button.restore", i + 1, args[1]) : Component.empty());
        }
    }

    private void restore(CommandSender sender, String[] args) {
        Messages m = plugin.messages();
        if (!sender.hasPermission(ADMIN)) {
            m.send(sender, "error.no-permission");
            return;
        }
        if (args.length < 3) {
            m.send(sender, "usage.restore");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            m.send(sender, "error.not-online", args[1]);
            return;
        }
        List<GraveRecord> log = plugin.deathLog().of(target.getUniqueId());
        int n;
        try {
            n = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            n = 0;
        }
        if (n < 1 || n > log.size()) {
            m.send(sender, "error.bad-number", args[2], log.size());
            return;
        }
        GraveRecord r = log.get(n - 1);
        List<ItemStack> items;
        try {
            items = r.items().stream().map(ItemStack::deserializeBytes).toList(); // all of them, before any is given
        } catch (RuntimeException e) {
            m.send(sender, "restore.failed");
            plugin.getLogger().warning("Could not restore a death of " + target.getName() + ": " + e);
            return;
        }
        int given = items.stream().mapToInt(ItemStack::getAmount).sum();
        items.forEach(item -> target.getInventory().addItem(item).values()
                .forEach(rest -> target.getWorld().dropItemNaturally(target.getLocation(), rest)));
        if (r.xp() > 0) {
            target.giveExp(r.xp());
        }
        plugin.getLogger().info(sender.getName() + " restored death #" + n + " of " + target.getName()
                + " (" + given + " items, " + r.xp() + " XP)");
        m.send(sender, "restore.done", target.getName(), given, r.xp());
        m.send(target, "restore.received", given, r.xp());
    }

    private void compass(CommandSender sender, String[] args) {
        Messages m = plugin.messages();
        if (!(sender instanceof Player player)) {
            m.send(sender, "error.player-only");
            return;
        }
        if (!plugin.settings().compass().enabled()) {
            m.send(player, "compass.disabled");
            return;
        }
        Graves.Grave g = pick(sender, plugin.graves().of(player.getUniqueId()), args.length >= 2 ? args[1] : null, null);
        if (g != null && !plugin.compasses().give(player, g)) {
            m.send(player, "compass.full");
        }
    }

    /** The grave with the given number from the list, or the newest one. Null (with a message) if there is none. */
    private Graves.Grave pick(CommandSender sender, List<Graves.Grave> graves, String number, String owner) {
        Messages m = plugin.messages();
        if (graves.isEmpty()) {
            m.send(sender, owner == null ? "list.none" : "list.none-other", owner == null ? "" : owner);
            return null;
        }
        if (number == null) {
            return graves.getLast();
        }
        int n;
        try {
            n = Integer.parseInt(number);
        } catch (NumberFormatException e) {
            n = 0;
        }
        if (n < 1 || n > graves.size()) {
            m.send(sender, "error.bad-number", number, graves.size());
            return null;
        }
        return graves.get(n - 1);
    }

    private void help(CommandSender sender) {
        Messages m = plugin.messages();
        m.send(sender, "help.header", plugin.getPluginMeta().getVersion());
        m.send(sender, "help.graves");
        if (plugin.settings().compass().enabled()) {
            m.send(sender, "help.compass");
        }
        if (plugin.settings().teleport().enabled()) {
            m.send(sender, "help.tp", plugin.settings().teleport().costLevels());
        }
        if (sender.hasPermission(ADMIN)) {
            m.send(sender, "help.tp-other");
            m.send(sender, "help.deaths");
            m.send(sender, "help.restore");
            m.send(sender, "help.list");
            m.send(sender, "help.reload");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.addAll(List.of("help", "compass"));
            if (plugin.settings().teleport().enabled() || sender.hasPermission(ADMIN)) {
                options.add("tp");
            }
            if (sender.hasPermission(ADMIN)) {
                options.addAll(List.of("list", "deaths", "restore", "reload"));
            }
        } else if (args.length == 2 && sender.hasPermission(ADMIN)
                && List.of("list", "tp", "deaths", "restore").contains(args[0].toLowerCase(Locale.ROOT))) {
            Bukkit.getOnlinePlayers().forEach(p -> options.add(p.getName()));
        }
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }
}
