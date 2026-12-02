package sh.aki.boundgrave.command;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import sh.aki.boundgrave.BoundGravePlugin;
import sh.aki.boundgrave.config.Durations;
import sh.aki.boundgrave.grave.GraveRecord;
import sh.aki.boundgrave.grave.Graves;
import sh.aki.boundgrave.i18n.Messages;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class GravesCommand implements TabExecutor {

    private static final String ADMIN = "boundgrave.admin";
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
        for (Graves.Grave g : graves) {
            GraveRecord r = g.record();
            World w = Bukkit.getWorld(r.world());
            long left = plugin.graves().secondsLeft(g);
            m.send(sender, "list.entry", w == null ? "?" : w.getName(), r.x(), r.y(), r.z(), g.itemCount(), r.xp(),
                    left == Durations.NEVER ? "∞" : Durations.format(left));
        }
    }

    private void help(CommandSender sender) {
        Messages m = plugin.messages();
        m.send(sender, "help.header", plugin.getPluginMeta().getVersion());
        m.send(sender, "help.graves");
        if (sender.hasPermission(ADMIN)) {
            m.send(sender, "help.list");
            m.send(sender, "help.reload");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.add("help");
            if (sender.hasPermission(ADMIN)) {
                options.addAll(List.of("list", "reload"));
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("list") && sender.hasPermission(ADMIN)) {
            Bukkit.getOnlinePlayers().forEach(p -> options.add(p.getName()));
        }
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }
}
