package sh.aki.boundgrave.grave;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import sh.aki.boundgrave.BoundGravePlugin;
import sh.aki.boundgrave.config.Durations;
import sh.aki.boundgrave.i18n.Messages;
import sh.aki.boundgrave.text.Text;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** {@code /graves}: a player's own graves side by side. Only on the main thread. */
public final class GraveMenu implements Listener {

    private static final int PAGE = 45;
    private static final int PREVIOUS = 45;
    private static final int NEXT = 53;

    private static final class View implements InventoryHolder {
        final Player player;
        /** Which grave each slot shows, or null. */
        final UUID[] shown;
        final boolean paged;
        int page;
        Inventory inventory;

        View(Player player, boolean paged) {
            this.player = player;
            this.paged = paged;
            this.shown = new UUID[paged ? 54 : 27];
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final BoundGravePlugin plugin;
    private final Set<View> open = new HashSet<>();

    public GraveMenu(BoundGravePlugin plugin) {
        this.plugin = plugin;
    }

    /** Opens the menu; the player must have a grave. */
    public void open(Player player) {
        List<Graves.Grave> graves = plugin.graves().of(player.getUniqueId());
        View view = new View(player, graves.size() > 9);
        view.inventory = Bukkit.createInventory(view, view.shown.length, plugin.messages().get(player, "menu.title"));
        fill(view, graves);
        player.openInventory(view.inventory);
        // Another plugin may not have allowed it; the menu must not close other screens later then.
        if (view.inventory.getViewers().contains(player)) {
            open.add(view);
        }
    }

    /** Called every second: the time left goes on, and graves come and go. */
    public void tick() {
        for (View view : List.copyOf(open)) {
            List<Graves.Grave> graves = plugin.graves().of(view.player.getUniqueId());
            if (graves.isEmpty()) {
                view.player.closeInventory();
            } else if (!view.paged && graves.size() > 9) {
                open(view.player);
            } else {
                fill(view, graves);
            }
        }
    }

    private void fill(View view, List<Graves.Grave> graves) {
        int pages = view.paged ? Math.max(1, (graves.size() + PAGE - 1) / PAGE) : 1;
        view.page = Math.min(view.page, pages - 1);
        int from = view.page * PAGE;
        int count = Math.min(graves.size() - from, view.paged ? PAGE : 9);
        int first = view.paged ? 0 : 9 + (9 - count) / 2; // the middle of the middle row
        for (int slot = 0; slot < view.shown.length; slot++) {
            int i = slot - first;
            Graves.Grave g = i >= 0 && i < count ? graves.get(from + i) : null;
            view.shown[slot] = g == null ? null : g.record().id();
            view.inventory.setItem(slot, g == null ? null : item(view.player, g, from + i + 1));
        }
        if (view.page > 0) {
            view.inventory.setItem(PREVIOUS, arrow(view.player, "preview.previous"));
        }
        if (view.page < pages - 1) {
            view.inventory.setItem(NEXT, arrow(view.player, "preview.next"));
        }
    }

    private ItemStack item(Player player, Graves.Grave g, int number) {
        Messages m = plugin.messages();
        GraveRecord r = g.record();
        World w = Bukkit.getWorld(r.world());
        List<Component> lore = new ArrayList<>();
        lore.add(m.get(player, "menu.contents", g.itemCount(), r.xp()));
        long left = plugin.graves().secondsLeft(g);
        lore.add(m.get(player, "menu.left", left == Durations.NEVER ? "∞" : Durations.format(left)));
        Location at = plugin.graves().location(g);
        if (at != null && w == player.getWorld()) {
            lore.add(m.get(player, "menu.distance", Math.round(at.distance(player.getLocation()))));
        }
        boolean tp = plugin.teleports().offered(player);
        boolean compass = plugin.settings().compass().enabled();
        if (tp || compass) {
            lore.add(Component.empty());
        }
        if (tp) {
            String cost = plugin.teleports().price(player);
            lore.add(m.get(player, cost.isEmpty() ? "menu.tp" : "menu.tp-cost", cost));
        }
        if (compass) {
            lore.add(m.get(player, "menu.compass"));
        }
        ItemStack item = new ItemStack(icon(w));
        item.editMeta(meta -> {
            meta.displayName(Text.item(m.get(player, "menu.name", number, m.world(player, w), r.x(), r.y(), r.z())));
            meta.lore(lore.stream().map(Text::item).toList());
        });
        return item;
    }

    /** By the look of the world, so that graves are easy to tell apart. */
    private static Material icon(World w) {
        return switch (w == null ? World.Environment.CUSTOM : w.getEnvironment()) {
            case NORMAL -> Material.GRASS_BLOCK;
            case NETHER -> Material.NETHERRACK;
            case THE_END -> Material.END_STONE;
            default -> Material.STONE;
        };
    }

    private ItemStack arrow(Player player, String key) {
        ItemStack arrow = new ItemStack(Material.ARROW);
        arrow.editMeta(meta -> meta.displayName(Text.item(plugin.messages().get(player, key))));
        return arrow;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof View view)) {
            return;
        }
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= view.shown.length) {
            return;
        }
        if (view.paged && slot >= PAGE) {
            boolean arrow = view.inventory.getItem(slot) != null;
            if (arrow) {
                view.page += slot == NEXT ? 1 : -1;
                fill(view, plugin.graves().of(view.player.getUniqueId()));
            }
            return;
        }
        UUID id = view.shown[slot];
        if (id == null || !event.isLeftClick() && !event.isRightClick()) {
            return;
        }
        boolean right = event.isRightClick();
        // The server does not allow closing a menu while it handles a click in it.
        plugin.getServer().getScheduler().runTask(plugin, () -> choose(view.player, id, right));
    }

    private void choose(Player player, UUID id, boolean right) {
        Graves.Grave g = plugin.graves().byId(id).orElse(null);
        boolean tp = plugin.teleports().offered(player);
        boolean compass = plugin.settings().compass().enabled();
        if (!player.isOnline() || (right ? !compass : !tp)) {
            return;
        }
        player.closeInventory();
        if (g == null) {
            plugin.messages().send(player, "tp.gone");
        } else if (!right) {
            plugin.teleports().to(player, g);
        } else if (!plugin.compasses().give(player, g)) {
            plugin.messages().send(player, plugin.graves().location(g) == null ? "tp.no-world" : "compass.full");
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder(false) instanceof View) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder(false) instanceof View view) {
            open.remove(view);
        }
    }
}
