package sh.aki.boundgrave;

import org.bukkit.Material;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import sh.aki.boundgrave.bstats.Metrics;
import sh.aki.boundgrave.command.GravesCommand;
import sh.aki.boundgrave.config.PluginConfig;
import sh.aki.boundgrave.grave.Compasses;
import sh.aki.boundgrave.grave.DeathLog;
import sh.aki.boundgrave.grave.GraveStore;
import sh.aki.boundgrave.grave.Graves;
import sh.aki.boundgrave.grave.Preview;
import sh.aki.boundgrave.i18n.Messages;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;

public final class BoundGravePlugin extends JavaPlugin {

    private volatile PluginConfig settings;
    private volatile Messages messages;
    private Graves graves;
    private Compasses compasses;
    private Preview preview;
    private DeathLog deathLog;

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
        getServer().getPluginManager().registerEvents(preview, this);
        getServer().getPluginManager().registerEvents(graves, this);
        getServer().getPluginManager().registerEvents(compasses, this);
        GravesCommand command = new GravesCommand(this);
        PluginCommand cmd = Objects.requireNonNull(getCommand("graves"));
        cmd.setExecutor(command);
        cmd.setTabCompleter(command);
        getServer().getScheduler().runTaskTimer(this, graves::tick, 20L, 20L);
        new Metrics(this, 36197);
    }

    @Override
    public void onDisable() {
        if (graves != null) {
            graves.hideAll();
            graves.writeAgain();
            graves.touch(getDataFolder().toPath().resolve("graves").resolve("running"));
        }
    }

    /** Reloads config and messages. On failure the previous state is kept. */
    public boolean load() {
        try {
            saveDefaultConfig();
            reloadConfig();
            PluginConfig parsed = PluginConfig.parse(getConfig(), BoundGravePlugin::isItem, BoundGravePlugin::isBlock);
            Messages loaded = Messages.load(parsed.language(), getDataFolder().toPath().resolve("lang"));
            parsed.warnings().forEach(w -> getLogger().warning("config.yml: " + w));
            settings = parsed;
            messages = loaded;
            return true;
        } catch (IOException | RuntimeException e) {
            getLogger().severe("Could not load the configuration: " + e);
            return settings != null;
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

    public void reload() {
        graves.hideAll();
        Material before = graves.graveBlock();
        load();
        graves.changeBlocks(before);
        graves.showAll();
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

    public DeathLog deathLog() {
        return deathLog;
    }
}
