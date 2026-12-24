package sh.aki.boundgrave.grave;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import sh.aki.boundgrave.BoundGravePlugin;
import sh.aki.boundgrave.config.Durations;
import sh.aki.boundgrave.i18n.Messages;
import sh.aki.feathermap.api.FeatherMapApi;
import sh.aki.feathermap.api.Marker;
import sh.aki.feathermap.api.MarkerGroup;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Graves on FeatherMap, when {@code map.feathermap} is on. Only loaded while FeatherMap is there. */
public final class GraveMap {

    private static final int COLOR = 0x5f6368;

    private final BoundGravePlugin plugin;
    /** What the map shows of each grave, to send only what changed. */
    private final Map<UUID, String> drawn = new HashMap<>();
    /** FeatherMap's own, which is another one after it was loaded again. */
    private FeatherMapApi drawnOn;
    private String name;

    public GraveMap(BoundGravePlugin plugin) {
        this.plugin = plugin;
    }

    /** Called every few seconds. */
    public void draw() {
        FeatherMapApi api = Bukkit.getServicesManager().load(FeatherMapApi.class);
        if (api != drawnOn) {
            drawn.clear();
            drawnOn = api;
        }
        boolean on = plugin.settings().featherMap();
        if (api == null || !on && drawn.isEmpty()) {
            return;
        }
        Messages m = plugin.messages();
        CommandSender console = Bukkit.getConsoleSender();
        String lang = m.languageOf(console);
        Map<UUID, Graves.Grave> graves = new HashMap<>();
        if (on) {
            plugin.graves().all().forEach(g -> graves.put(g.record().id(), g));
        }
        if (graves.isEmpty() && drawn.isEmpty()) {
            return;
        }
        String title = m.raw(lang, "map.group");
        MarkerGroup group = api.group(plugin, "graves", title);
        if (!title.equals(name)) {
            drawn.clear(); // another language: every text is new
            group.clear();
            name = title;
        }
        drawn.keySet().removeIf(id -> {
            boolean gone = !graves.containsKey(id);
            if (gone) {
                group.remove(id.toString());
            }
            return gone;
        });
        graves.forEach((id, g) -> {
            GraveRecord r = g.record();
            World w = Bukkit.getWorld(r.world());
            if (w == null) {
                return;
            }
            long left = plugin.graves().secondsLeft(g);
            String text = m.raw(lang, "map.contents").replace("{0}", Integer.toString(g.itemCount())).replace("{1}", Integer.toString(r.xp()));
            if (left != Durations.NEVER) {
                text += "\n" + m.raw(lang, "map.left").replace("{0}", Long.toString((left + 59) / 60));
            }
            if (!text.equals(drawn.put(id, text))) {
                group.put(id.toString(), Marker.at(w.getName(), r.x(), r.y(), r.z(), m.raw(lang, "map.name").replace("{0}", r.ownerName()))
                        .color(COLOR).text(text));
            }
        });
    }
}
