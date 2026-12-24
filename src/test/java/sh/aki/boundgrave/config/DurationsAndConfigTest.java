package sh.aki.boundgrave.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import sh.aki.boundgrave.grave.Experience;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DurationsAndConfigTest {

    private static final java.util.function.Predicate<String> ITEMS = java.util.Set.of("TOTEM_OF_UNDYING", "STONE")::contains;
    private static final java.util.function.Predicate<String> BLOCKS = java.util.Set.of("PLAYER_HEAD", "STONE")::contains;

    @Test
    void durations() {
        assertEquals(45, Durations.parse("45s"));
        assertEquals(1800, Durations.parse("30m"));
        assertEquals(1800, Durations.parse("30"));
        assertEquals(7200, Durations.parse(" 2H "));
        assertEquals(86400, Durations.parse("1d"));
        assertEquals(0, Durations.parse("0s"));
        assertEquals(Durations.NEVER, Durations.parse("never"));
        for (String bad : new String[]{"", "x", "-5m", "5w", "m"}) {
            assertThrows(IllegalArgumentException.class, () -> Durations.parse(bad), bad);
        }
        assertEquals("4:09", Durations.format(249));
        assertEquals("1:05:09", Durations.format(3909));
        assertEquals("0:00", Durations.format(0));
    }

    @Test
    void experience() {
        assertEquals(0, Experience.forLevel(0));
        assertEquals(352, Experience.forLevel(16));
        assertEquals(1395, Experience.forLevel(30));
        assertEquals(1507, Experience.forLevel(31));
        assertEquals(7, Experience.toNext(0));
        assertEquals(42, Experience.toNext(16));
        assertEquals(352 + 21, Experience.total(16, 0.5f));
    }

    @Test
    void bundledConfigLoadsCleanly() throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("config.yml")) {
            PluginConfig c = PluginConfig.parse(YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8)), ITEMS, BLOCKS);
            assertEquals(List.of(), c.warnings());
            assertEquals(1800, c.normal().expireSeconds());
            assertEquals(900, c.normal().publicAfterSeconds());
            assertEquals(PluginConfig.ExpireAction.DROP, c.onExpire());
            assertEquals(PluginConfig.XpMode.DROPPED, c.xp());
            assertEquals(3, c.hologramLines().size());
            assertTrue(c.keepLeftovers());
            assertTrue(c.disabledWorlds().isEmpty());
            assertTrue(c.compass().enabled() && c.compass().onRespawn());
            assertEquals(false, c.normal().teleport().enabled());
            assertEquals(new PluginConfig.Teleport(false, 5, 0, 0, 0, true, true), c.normal().teleport());
            assertEquals(new PluginConfig.Pvp(true, false), c.pvp());
            assertEquals(List.of(), c.tiers());
            assertEquals("PLAYER_HEAD", c.block());
            assertTrue(c.respectProtection());
            assertEquals(10, c.deathLogKeep());
        }
    }

    @Test
    void badValuesFallBack() throws Exception {
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString("grave: {expire-after: soon, on-expire: burn, xp: lots, max-per-player: -2, search-radius: 99, public-after: never, block: NOPE, ignored-items: [totem_of_undying, NOPE]}");
        PluginConfig c = PluginConfig.parse(y, ITEMS, BLOCKS);
        assertEquals(1800, c.normal().expireSeconds());
        assertEquals(PluginConfig.ExpireAction.DROP, c.onExpire());
        assertEquals(PluginConfig.XpMode.DROPPED, c.xp());
        assertEquals(0, c.normal().maxPerPlayer());
        assertEquals(16, c.searchRadius());
        assertEquals(Durations.NEVER, c.normal().publicAfterSeconds());
        assertEquals(7, c.warnings().size());
        assertEquals("PLAYER_HEAD", c.block());
        assertEquals(java.util.Set.of("TOTEM_OF_UNDYING"), c.ignoredItems());
        assertTrue(c.hologram());
    }

    @Test
    void tiersFillInWhatTheyLeaveOut() throws Exception {
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString("""
                grave: {expire-after: 10m, max-per-player: 3}
                teleport: {cost-levels: 4, cost-money: 12.5, wait: 5s, cooldown: 10m}
                pvp: {on-death: drop, killer-can-open: true}
                tiers:
                  VIP: {expire-after: 2h, teleport: {enabled: true, cost-levels: 0}}
                  plus: {public-after: never, max-per-player: 9}
                """);
        PluginConfig c = PluginConfig.parse(y, ITEMS, BLOCKS);
        assertEquals(List.of(), c.warnings());
        assertEquals(new PluginConfig.Pvp(false, true), c.pvp());
        PluginConfig.Tier vip = c.tierFor(java.util.Set.of("boundgrave.tier.vip", "boundgrave.tier.plus")::contains);
        assertEquals(new PluginConfig.Tier("vip", 7200, 900, 3,
                new PluginConfig.Teleport(true, 0, 12.5, 5, 600, true, true)), vip);
        PluginConfig.Tier plus = c.tierFor("boundgrave.tier.plus"::equals);
        assertEquals(600, plus.expireSeconds());
        assertEquals(Durations.NEVER, plus.publicAfterSeconds());
        assertEquals(9, plus.maxPerPlayer());
        assertEquals(c.normal(), c.tierFor(p -> false));
        assertEquals(vip, c.tier("vip"));
        assertEquals(c.normal(), c.tier("removed"));
    }

    @Test
    void badTiersAreReported() throws Exception {
        YamlConfiguration y = new YamlConfiguration();
        y.loadFromString("teleport: {wait: never, cost-money: -1}\ntiers: {vip: {expire-afer: 2h}, 'a b': {expire-after: 1h}, x: 5}");
        PluginConfig c = PluginConfig.parse(y, ITEMS, BLOCKS);
        assertEquals(5, c.warnings().size(), c.warnings().toString());
        assertEquals(0, c.normal().teleport().waitSeconds());
        assertEquals(0, c.normal().teleport().costMoney());
        assertEquals(List.of("vip"), c.tiers().stream().map(PluginConfig.Tier::name).toList());
    }
}
