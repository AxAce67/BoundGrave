package sh.aki.boundgrave.config;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

/** The parsed and validated config. Problems become warnings instead of failing the load. */
public record PluginConfig(String language, long expireSeconds, ExpireAction onExpire, long publicAfterSeconds,
                           int maxPerPlayer, XpMode xp, int searchRadius, boolean deathMessage, boolean hologram,
                           List<String> hologramLines, boolean keepLeftovers, Set<String> disabledWorlds,
                           Set<String> ignoredItems, boolean respectProtection, String block, int deathLogKeep,
                           Compass compass, Teleport teleport, List<String> warnings) {

    public record Compass(boolean enabled, boolean onRespawn) {
    }

    public record Teleport(boolean enabled, int costLevels) {
    }

    public enum ExpireAction { DROP, DELETE }

    public enum XpMode { DROPPED, ALL, NONE }

    public static PluginConfig parse(ConfigurationSection c, Predicate<String> validItem, Predicate<String> validBlock) {
        List<String> warnings = new ArrayList<>();
        long expire = duration(c, "grave.expire-after", "30m", warnings);
        long publicAfter = duration(c, "grave.public-after", "15m", warnings);
        ExpireAction onExpire = choice(c, "grave.on-expire", ExpireAction.DROP, warnings);
        XpMode xp = choice(c, "grave.xp", XpMode.DROPPED, warnings);
        int max = c.getInt("grave.max-per-player", 5);
        if (max < 0) {
            warnings.add("grave.max-per-player must be 0 or more, got " + max);
            max = 0;
        }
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
        int cost = c.getInt("teleport.cost-levels", 5);
        if (cost < 0) {
            warnings.add("teleport.cost-levels must be 0 or more, got " + cost);
            cost = 0;
        }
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
        return new PluginConfig(c.getString("language", "auto"), expire, onExpire, publicAfter, max, xp, radius,
                c.getBoolean("grave.death-message", true), c.getBoolean("grave.hologram.enabled", true),
                List.copyOf(lines), c.getBoolean("grave.keep-leftovers", true), Set.copyOf(disabled),
                Set.copyOf(ignored), c.getBoolean("grave.respect-protection", true), block, keep,
                new Compass(c.getBoolean("compass.enabled", true), c.getBoolean("compass.on-respawn", true)),
                new Teleport(c.getBoolean("teleport.enabled", false), cost), List.copyOf(warnings));
    }

    private static long duration(ConfigurationSection c, String path, String fallback, List<String> warnings) {
        String raw = c.getString(path, fallback);
        try {
            return Durations.parse(raw);
        } catch (IllegalArgumentException e) {
            warnings.add(path + ": " + e.getMessage() + " (use e.g. 30m, 2h or never)");
            return Durations.parse(fallback);
        }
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
