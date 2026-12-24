package sh.aki.boundgrave;

import org.bukkit.Material;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import sh.aki.boundgrave.bstats.Metrics;
import sh.aki.boundgrave.command.GravesCommand;
import sh.aki.boundgrave.config.PluginConfig;
import sh.aki.boundgrave.grave.Compasses;
import sh.aki.boundgrave.grave.DeathLog;
import sh.aki.boundgrave.grave.GraveMap;
import sh.aki.boundgrave.grave.GraveMenu;
import sh.aki.boundgrave.grave.GraveStore;
import sh.aki.boundgrave.grave.Graves;
import sh.aki.boundgrave.grave.Preview;
import sh.aki.boundgrave.grave.Teleports;
import sh.aki.boundgrave.i18n.Messages;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;
import java.util.stream.Stream;

public final class BoundGravePlugin extends JavaPlugin {

    private volatile PluginConfig settings;
    private volatile Messages messages;
    private Graves graves;
    private Compasses compasses;
    private Preview preview;
    private GraveMenu menu;
    private DeathLog deathLog;
    private Teleports teleports;

    @Override
    public void onEnable() {
        if (!load()) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        deathLog = new DeathLog(getDataFolder().toPath().resolve("deaths"), getLogger());
        graves = new Graves(this, new GraveStore(getDataFolder().toPath().resolve("graves"), getLogger()));
        try {
            graves.loadAll();
        } catch (IOException e) {
            getLogger().severe("Could not read the graves folder: " + e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        Path running = getDataFolder().toPath().resolve("graves").resolve("running");
        graves.addStoppedTime(running);
        getServer().getScheduler().runTaskTimer(this, () -> graves.touch(running), 1L, 1200L);
        compasses = new Compasses(this);
        preview = new Preview(this);
        teleports = new Teleports(this);
        menu = new GraveMenu(this);
        getServer().getPluginManager().registerEvents(menu, this);
        getServer().getPluginManager().registerEvents(teleports, this);
        getServer().getPluginManager().registerEvents(preview, this);
        getServer().getPluginManager().registerEvents(graves, this);
        getServer().getPluginManager().registerEvents(compasses, this);
        GravesCommand command = new GravesCommand(this);
        PluginCommand cmd = Objects.requireNonNull(getCommand("graves"));
        cmd.setExecutor(command);
        cmd.setTabCompleter(command);
        getServer().getScheduler().runTaskTimer(this, () -> {
            graves.tick();
            menu.tick();
        }, 20L, 20L);
        if (getServer().getPluginManager().isPluginEnabled("FeatherMap")) {
            getServer().getScheduler().runTaskTimer(this, new GraveMap(this)::draw, 20L, 100L);
        }
        getServer().getPluginManager().registerEvents(new Updates(this), this);
        new Metrics(this, 36197);
        // Economy plugins may start after this one.
        getServer().getScheduler().runTask(this, this::checkEconomy);
    }

    @Override
    public void onDisable() {
        if (graves != null) {
            graves.hideAll();
            graves.writeAgain();
            graves.touch(getDataFolder().toPath().resolve("graves").resolve("running"));
        }
    }

    private void checkEconomy() {
        if (Stream.concat(Stream.of(settings.normal()), settings.tiers().stream())
                .anyMatch(t -> t.teleport().enabled() && t.teleport().costMoney() > 0) && Teleports.noEconomy()) {
            getLogger().warning("config.yml: teleport.cost-money needs Vault and an economy plugin; until then "
                    + "/graves tp does not work for players who have to pay");
        }
    }

    /**
     * Makes the permissions of the tiers known, so that nobody has them unless they are given: the server would
     * otherwise count operators in.
     */
    private void registerTiers(PluginConfig before) {
        PluginManager pm = getServer().getPluginManager();
        if (before != null) {
            before.tiers().forEach(t -> pm.removePermission(t.permission()));
        }
        for (PluginConfig.Tier t : settings.tiers()) {
            if (pm.getPermission(t.permission()) == null) {
                pm.addPermission(new Permission(t.permission(), "The tier " + t.name() + " in config.yml", PermissionDefault.FALSE));
            }
        }
    }

    /** Reloads config and messages. On failure the previous state is kept. */
    public boolean load() {
        try {
            saveDefaultConfig();
            if (settings != null) {
                // reloadConfig would take a file with a mistake in it for an empty one.
                new YamlConfiguration().load(new File(getDataFolder(), "config.yml"));
            }
            reloadConfig();
            PluginConfig parsed = PluginConfig.parse(getConfig(), BoundGravePlugin::isItem, BoundGravePlugin::isBlock);
            Messages loaded = Messages.load(parsed.language(), getDataFolder().toPath().resolve("lang"));
            parsed.warnings().forEach(w -> getLogger().warning("config.yml: " + w));
            PluginConfig before = settings;
            settings = parsed;
            messages = loaded;
            registerTiers(before);
            return true;
        } catch (InvalidConfigurationException e) {
            getLogger().warning("Not reloaded, config.yml has a mistake: " + e.getMessage());
            return false;
        } catch (IOException | RuntimeException e) {
            getLogger().severe("Could not load the configuration: " + e);
            return false;
        }
    }

    public static boolean isItem(String name) {
        Material m = Material.matchMaterial(name);
        return m != null && m.isItem() && !m.isAir();
    }

    public static boolean isBlock(String name) {
        Material m = Material.matchMaterial(name);
        return m != null && m.isBlock() && m.isSolid() || m == Material.PLAYER_HEAD;
    }

    /** False if the settings could not be read; the ones before stay. */
    public boolean reload() {
        graves.hideAll();
        Material before = graves.graveBlock();
        boolean ok = load();
        graves.changeBlocks(before);
        graves.showAll();
        checkEconomy();
        return ok;
    }

    public PluginConfig settings() {
        return settings;
    }

    public Messages messages() {
        return messages;
    }

    public Graves graves() {
        return graves;
    }

    public Compasses compasses() {
        return compasses;
    }

    public Preview preview() {
        return preview;
    }

    public GraveMenu menu() {
        return menu;
    }

    public Teleports teleports() {
        return teleports;
    }

    public DeathLog deathLog() {
        return deathLog;
    }
}
