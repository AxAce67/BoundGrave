package sh.aki.boundgrave.grave;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.CompassMeta;
import org.bukkit.persistence.PersistentDataType;
import sh.aki.boundgrave.BoundGravePlugin;
import sh.aki.boundgrave.config.Durations;
import sh.aki.boundgrave.text.Text;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** A compass that points to one grave and disappears with it. */
public final class Compasses implements Listener {

    private final BoundGravePlugin plugin;
    private final NamespacedKey key;

    public Compasses(BoundGravePlugin plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "grave_compass");
    }

    public boolean isCompass(ItemStack item) {
        return graveOf(item) != null;
    }

    private UUID graveOf(ItemStack item) {
        if (item == null || item.getType() != Material.COMPASS || !item.hasItemMeta()) {
            return null;
        }
        String id = item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
        return id == null ? null : UUID.fromString(id);
    }

    /** False when the inventory is full or the grave's world is gone. */
    public boolean give(Player player, Graves.Grave g) {
        Location target = plugin.graves().location(g);
        if (target == null) {
            return false;
        }
        forget(player, g.record().id());
        ItemStack compass = new ItemStack(Material.COMPASS);
        compass.editMeta(CompassMeta.class, meta -> {
            meta.setLodestone(target);
            meta.setLodestoneTracked(false);
            meta.displayName(Text.item(plugin.messages().get(player, "compass.name", g.record().ownerName())));
            meta.lore(List.of(Text.item(plugin.messages().get(player, "compass.lore"))));
            meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, g.record().id().toString());
        });
        return player.getInventory().addItem(compass).isEmpty();
    }

    /** Removes the compasses of a grave that is gone from everyone online. */
    public void forget(UUID graveId) {
        plugin.getServer().getOnlinePlayers().forEach(p -> forget(p, graveId));
    }

    private void forget(Player player, UUID graveId) {
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            if (graveId.equals(graveOf(inv.getItem(i)))) {
                inv.setItem(i, null);
            }
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (event.getRespawnReason() != PlayerRespawnEvent.RespawnReason.DEATH // not when leaving the End
                || !plugin.settings().compass().enabled() || !plugin.settings().compass().onRespawn()) {
            return;
        }
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            List<Graves.Grave> own = plugin.graves().of(player.getUniqueId());
            if (player.isOnline() && !own.isEmpty()) {
                give(player, own.getLast());
            }
        });
    }

    /** Graves that ended while the player was away leave no compass behind. */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        PlayerInventory inv = event.getPlayer().getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            UUID id = graveOf(inv.getItem(i));
            if (id != null && plugin.graves().byId(id).isEmpty()) {
                inv.setItem(i, null);
            }
        }
    }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        UUID id = graveOf(event.getItem());
        if (id == null) {
            return;
        }
        Player player = event.getPlayer();
        Optional<Graves.Grave> grave = plugin.graves().byId(id);
        if (grave.isEmpty()) {
            player.getInventory().setItem(event.getHand(), null);
            return;
        }
        Graves.Grave g = grave.get();
        Location at = plugin.graves().location(g);
        long left = plugin.graves().secondsLeft(g);
        String time = left == Durations.NEVER ? "∞" : Durations.format(left);
        if (at == null || !at.getWorld().equals(player.getWorld())) {
            player.sendActionBar(plugin.messages().get(player, "compass.other-world",
                    plugin.messages().world(player, at == null ? null : at.getWorld()), time));
        } else {
            player.sendActionBar(plugin.messages().get(player, "compass.info", g.record().x(), g.record().y(),
                    g.record().z(), Math.round(at.distance(player.getLocation())), time));
        }
    }
}
