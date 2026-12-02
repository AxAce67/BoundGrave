package sh.aki.boundgrave.grave;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import sh.aki.boundgrave.BoundGravePlugin;
import sh.aki.boundgrave.text.Text;

import java.util.List;

/** A read-only look into a grave. Items shown are copies; every click is cancelled. */
public final class Preview implements Listener {

    private static final int PAGE = 45;

    static final class View implements InventoryHolder {
        final List<ItemStack> items;
        final String title;
        int page;
        Inventory inventory;

        View(List<ItemStack> items, String title) {
            this.items = items;
            this.title = title;
        }

        int pages() {
            return Math.max(1, (items.size() + PAGE - 1) / PAGE);
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final BoundGravePlugin plugin;

    public Preview(BoundGravePlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player player, Graves.Grave g) {
        List<ItemStack> copies = g.items.stream().map(ItemStack::clone).toList();
        View view = new View(copies, g.record.ownerName());
        show(player, view);
    }

    private void show(Player player, View view) {
        boolean paged = view.items.size() > 54;
        int size = paged ? 54 : Math.max(9, (view.items.size() + 8) / 9 * 9);
        view.inventory = Bukkit.createInventory(view, size, plugin.messages().get(player, "preview.title",
                view.title, view.page + 1, view.pages()));
        int from = paged ? view.page * PAGE : 0;
        int to = paged ? Math.min(view.items.size(), from + PAGE) : view.items.size();
        for (int i = from; i < to; i++) {
            view.inventory.setItem(i - from, view.items.get(i));
        }
        if (paged) {
            if (view.page > 0) {
                view.inventory.setItem(45, button(player, "preview.previous"));
            }
            if (view.page < view.pages() - 1) {
                view.inventory.setItem(53, button(player, "preview.next"));
            }
        }
        player.openInventory(view.inventory);
    }

    private ItemStack button(Player player, String key) {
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
        if (!(event.getWhoClicked() instanceof Player player) || view.items.size() <= 54) {
            return;
        }
        if (event.getRawSlot() == 45 && view.page > 0) {
            view.page--;
            plugin.getServer().getScheduler().runTask(plugin, () -> show(player, view));
        } else if (event.getRawSlot() == 53 && view.page < view.pages() - 1) {
            view.page++;
            plugin.getServer().getScheduler().runTask(plugin, () -> show(player, view));
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder(false) instanceof View) {
            event.setCancelled(true);
        }
    }
}
