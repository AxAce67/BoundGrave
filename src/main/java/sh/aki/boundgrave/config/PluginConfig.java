package sh.aki.boundgrave.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

/** The parsed and validated config. Problems become warnings instead of failing the load. */
public record PluginConfig(String language, Tier normal, List<Tier> tiers, ExpireAction onExpire, XpMode xp, int searchRadius,
                           boolean deathMessage, boolean hologram,
                           List<String> hologramLines, boolean keepLeftovers, Set<String> disabledWorlds,
                           Set<String> ignoredItems, boolean respectProtection, String block, int deathLogKeep,
                           Compass compass, Pvp pvp, boolean featherMap, boolean updateCheck, List<String> warnings) {

    public record Compass(boolean enabled, boolean onRespawn) {
    }

    /**
     * What a group of players gets. The values under {@code grave} and {@code teleport} are for everyone else.
     *
     * @param name the last part of the permission, or "" for everyone else
     */
    public record Tier(String name, long expireSeconds, long publicAfterSeconds, int maxPerPlayer, Teleport teleport) {
        public String permission() {
            return "boundgrave.tier." + name;
        }
    }

    public record Teleport(boolean enabled, int costLevels, double costMoney, long waitSeconds, long cooldownSeconds,
                           boolean cancelOnMove, boolean cancelOnDamage) {
    }

    /**
     * Deaths by another player.
     *
     * @param grave         false: no grave, the items drop as usual
     * @param killerCanOpen the killer need not wait until the grave is open to everyone
     */
    public record Pvp(boolean grave, boolean killerCanOpen) {
    }

    private enum OnPvp { GRAVE, DROP }

    private static final Set<String> TIER_SETTINGS = Set.of("expire-after", "public-after", "max-per-player", "teleport",
            "teleport.enabled", "teleport.cost-levels", "teleport.cost-money", "teleport.wait", "teleport.cooldown",
            "teleport.cancel-on-move", "teleport.cancel-on-damage");

    public enum ExpireAction { DROP, DELETE }

    public enum XpMode { DROPPED, ALL, NONE }

    public static PluginConfig parse(ConfigurationSection c, Predicate<String> validItem, Predicate<String> validBlock) {
        List<String> warnings = new ArrayList<>();
        Tier normal = tier("", section(c, "grave"), section(c, "teleport"), "grave.", "teleport.",
                new Tier("", 1800, 900, 5, new Teleport(false, 5, 0, 0, 0, true, true)), warnings);
        List<Tier> tiers = tiers(c, normal, warnings);
        ExpireAction onExpire = choice(c, "grave.on-expire", ExpireAction.DROP, warnings);
        XpMode xp = choice(c, "grave.xp", XpMode.DROPPED, warnings);
        int radius = c.getInt("grave.search-radius", 5);
        if (radius < 0 || radius > 16) {
            warnings.add("grave.search-radius must be 0-16, got " + radius);
            radius = Math.clamp(radius, 0, 16);
        }
        List<String> lines = c.getStringList("grave.hologram.lines");
        if (lines.isEmpty()) {
            lines = List.of("<gold>{player}", "<gray>{contents}", "<yellow>{time}");
        }
        // The default up to 0.1.1, which was English in every language.
        lines = lines.stream().map(l -> l.equals("<gray>{items} items · {xp} XP") ? "<gray>{contents}" : l).toList();
        Set<String> ignored = new HashSet<>();
        for (String m : c.getStringList("grave.ignored-items")) {
            String name = m.trim().toUpperCase(Locale.ROOT);
            if (validItem.test(name)) {
                ignored.add(name);
            } else {
                warnings.add("grave.ignored-items: unknown item " + m);
            }
        }
        String block = c.getString("grave.block", "PLAYER_HEAD").trim().toUpperCase(Locale.ROOT);
        if (!validBlock.test(block)) {
            warnings.add("grave.block: not a placeable block: " + block);
            block = "PLAYER_HEAD";
        }
        int keep = c.getInt("death-log.keep", 10);
        if (keep < 0) {
            warnings.add("death-log.keep must be 0 or more, got " + keep);
            keep = 0;
        }
        Set<String> disabled = new HashSet<>();
        c.getStringList("grave.disabled-worlds").forEach(w -> disabled.add(w.toLowerCase(Locale.ROOT)));
        return new PluginConfig(c.getString("language", "auto"), normal, tiers, onExpire, xp, radius,
                c.getBoolean("grave.death-message", true), c.getBoolean("grave.hologram.enabled", true),
                List.copyOf(lines), c.getBoolean("grave.keep-leftovers", true), Set.copyOf(disabled),
                Set.copyOf(ignored), c.getBoolean("grave.respect-protection", true), block, keep,
                new Compass(c.getBoolean("compass.enabled", true), c.getBoolean("compass.on-respawn", true)),
                new Pvp(choice(c, "pvp.on-death", OnPvp.GRAVE, warnings) == OnPvp.GRAVE,
                        c.getBoolean("pvp.killer-can-open", false)), c.getBoolean("map.feathermap", false),
                c.getBoolean("update-check", true), List.copyOf(warnings));
    }

    /** The first tier in the config that the player has the permission for. */
    public Tier tierFor(Predicate<String> hasPermission) {
        return tiers.stream().filter(t -> hasPermission.test(t.permission())).findFirst().orElse(normal);
    }

    /** The tier of that name. One that is no longer in the config counts as none. */
    public Tier tier(String name) {
        return tiers.stream().filter(t -> t.name().equals(name)).findFirst().orElse(normal);
    }

    private static ConfigurationSection section(ConfigurationSection c, String path) {
        ConfigurationSection s = c.getConfigurationSection(path);
        return s != null ? s : new MemoryConfiguration();
    }

    private static List<Tier> tiers(ConfigurationSection c, Tier normal, List<String> warnings) {
        List<Tier> tiers = new ArrayList<>();
        ConfigurationSection all = section(c, "tiers");
        for (String key : all.getKeys(false)) {
            String path = "tiers." + key + ".";
            ConfigurationSection s = all.getConfigurationSection(key);
            if (s == null || !key.matches("[A-Za-z0-9_-]+")) {
                warnings.add("tiers." + key + (s == null ? ": has no settings" : ": use only letters, digits, - and _ in the name"));
                continue;
            }
            for (String setting : s.getKeys(true)) {
                if (!TIER_SETTINGS.contains(setting)) {
                    warnings.add(path + setting + ": not a setting of a tier");
                }
            }
            tiers.add(tier(key.toLowerCase(Locale.ROOT), s, section(s, "teleport"), path, path + "teleport.", normal, warnings));
        }
        return List.copyOf(tiers);
    }

    private static Tier tier(String name, ConfigurationSection grave, ConfigurationSection tp, String gravePath, String tpPath,
                             Tier or, List<String> warnings) {
        Teleport t = or.teleport();
        return new Tier(name, duration(grave, gravePath, "expire-after", or.expireSeconds(), true, warnings),
                duration(grave, gravePath, "public-after", or.publicAfterSeconds(), true, warnings),
                (int) amount(grave, gravePath, "max-per-player", or.maxPerPlayer(), warnings),
                new Teleport(tp.getBoolean("enabled", t.enabled()),
                        (int) amount(tp, tpPath, "cost-levels", t.costLevels(), warnings),
                        amount(tp, tpPath, "cost-money", t.costMoney(), warnings),
                        duration(tp, tpPath, "wait", t.waitSeconds(), false, warnings),
                        duration(tp, tpPath, "cooldown", t.cooldownSeconds(), false, warnings),
                        tp.getBoolean("cancel-on-move", t.cancelOnMove()),
                        tp.getBoolean("cancel-on-damage", t.cancelOnDamage())));
    }

    private static double amount(ConfigurationSection c, String path, String key, double fallback, List<String> warnings) {
        double value = c.getDouble(key, fallback);
        if (value >= 0 && value <= Integer.MAX_VALUE) {
            return value;
        }
        warnings.add(path + key + " must be 0 or more, got " + c.getString(key));
        return 0;
    }

    private static long duration(ConfigurationSection c, String path, String key, long fallback, boolean mayBeNever,
                                 List<String> warnings) {
        String raw = c.getString(key);
        if (raw == null) {
            return fallback;
        }
        try {
            long seconds = Durations.parse(raw);
            if (seconds != Durations.NEVER || mayBeNever) {
                return seconds;
            }
            warnings.add(path + key + " cannot be never (use e.g. 5s or 10m)");
        } catch (IllegalArgumentException e) {
            warnings.add(path + key + ": " + e.getMessage() + " (use e.g. 30m, 2h" + (mayBeNever ? " or never)" : ")"));
        }
        return fallback;
    }

    private static <E extends Enum<E>> E choice(ConfigurationSection c, String path, E fallback, List<String> warnings) {
        String raw = c.getString(path, fallback.name());
        try {
            return Enum.valueOf(fallback.getDeclaringClass(), raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            warnings.add(path + ": unknown value " + raw);
            return fallback;
        }
    }
}
