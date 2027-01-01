package sh.aki.boundgrave.grave;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Skull;
import org.bukkit.block.data.Rotatable;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Display;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import sh.aki.boundgrave.BoundGravePlugin;
import sh.aki.boundgrave.config.Durations;
import sh.aki.boundgrave.config.PluginConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Graves: created on death, collected by right click, dropped when broken or expired. The grave file is
 * written before the items are taken from the death drops, so a failure keeps the normal drops instead.
 */
public final class Graves implements Listener {

    record Pos(UUID world, int x, int y, int z) {
        static Pos of(Block b) {
            return new Pos(b.getWorld().getUID(), b.getX(), b.getY(), b.getZ());
        }
    }

    public static final class Grave {
        GraveRecord record;
        final List<ItemStack> items;
        TextDisplay display;
        /** The side it faces, so that a block put back faces the same way; null until its block was seen. */
        BlockFace looks;

        Grave(GraveRecord record, List<ItemStack> items) {
            this.record = record;
            this.items = items;
        }

        public GraveRecord record() {
            return record;
        }

        public int itemCount() {
            return items.stream().mapToInt(ItemStack::getAmount).sum();
        }

        Pos pos() {
            return new Pos(record.world(), record.x(), record.y(), record.z());
        }
    }

    private final BoundGravePlugin plugin;
    private final GraveStore store;
    private final Map<UUID, GraveChange> pending = new HashMap<>();
    private final java.util.Set<Pos> reserved = new java.util.HashSet<>();
    private final Map<UUID, Boolean> retry = new HashMap<>();
    private final Map<Pos, Grave> byPos = new HashMap<>();
    /** What a death put into a grave, until no other plugin can call the death off any more. */
    private record Fresh(Grave grave, int droppedExp) {
    }

    private final Map<UUID, Fresh> fresh = new HashMap<>();
    /** Grave files the disk refused to change: what each should hold now, or null to delete it. Tried again until done. */
    private final Map<UUID, GraveRecord> unwritten = new HashMap<>();

    public Graves(BoundGravePlugin plugin, GraveStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    private PluginConfig config() {
        return plugin.settings();
    }

    public void loadAll() throws IOException {
        for (GraveRecord r : store.loadAll()) load(r);
        for (GraveChange change : store.pending()) {
            pending.put(change.id(), change);
            reserved.add(location(change));
            plugin.getLogger().warning("Waiting for player " + change.player() + " to reconcile grave " + change.id());
        }
        for (Player p : Bukkit.getOnlinePlayers()) reconcile(p);
    }

    private void load(GraveRecord r) {
        List<ItemStack> items = new ArrayList<>();
        try {
            for (byte[] b : r.items()) {
                items.add(ItemStack.deserializeBytes(b));
            }
        } catch (RuntimeException e) {
            plugin.getLogger().severe("Could not read the items of grave " + r.id() + " (" + e + "); it is left untouched");
            return;
        }
        Grave g = new Grave(r, items);
        byPos.put(g.pos(), g);
        World w = Bukkit.getWorld(r.world());
        if (w != null && w.isChunkLoaded(r.x() >> 4, r.z() >> 4)) {
            restore(g, w);
        }
    }

    private static Pos location(GraveChange change) {
        GraveRecord r = change.before() == null ? change.after() : change.before();
        return new Pos(r.world(), r.x(), r.y(), r.z());
    }

    private NamespacedKey key(GraveChange change) {
        return new NamespacedKey(plugin, "grave_" + change.receipt());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        reconcile(event.getPlayer());
    }

    private void reconcile(Player player) {
        for (GraveChange change : List.copyOf(pending.values())) {
            if (!change.player().equals(player.getUniqueId())) continue;
            boolean received = player.getPersistentDataContainer().has(key(change), PersistentDataType.BYTE);
            finish(change, received);
        }
    }

    private void finish(GraveChange change, boolean received) {
        if (pending.get(change.id()) != change) return;
        try {
            GraveRecord result = store.finish(change, received);
            retry.remove(change.id());
            pending.remove(change.id());
            reserved.remove(location(change));
            unwritten.remove(change.id());
            Player player = Bukkit.getPlayer(change.player());
            if (player != null) player.getPersistentDataContainer().remove(key(change));
            Grave existing = byId(change.id()).orElse(null);
            if (result == null) {
                if (existing != null) forget(existing);
            } else if (existing == null) {
                load(result);
            } else if (existing.record != result) {
                existing.record = result;
                existing.items.clear();
                for (byte[] bytes : result.items()) existing.items.add(ItemStack.deserializeBytes(bytes));
                if (existing.display != null && existing.display.isValid()) existing.display.text(displayText(existing));
            }
        } catch (IOException e) {
            if (retry.put(change.id(), received) == null)
                plugin.getLogger().severe("Pending change to grave " + change.id() + ": " + e);
        }
    }

    /** Recovery is explicit. A missing world might only be temporarily unloaded. */
    public List<Grave> unavailable() {
        return matching(g -> Bukkit.getWorld(g.record.world()) == null);
    }

    public boolean recover(UUID id) {
        Grave grave = byId(id).orElse(null);
        if (grave == null || Bukkit.getWorld(grave.record.world()) != null) return false;
        Player owner = Bukkit.getPlayer(grave.record.owner());
        return owner != null && owner.isOnline() && !owner.isDead() && collect(owner, grave, true);
    }

    public Optional<Grave> byId(UUID id) {
        return byPos.values().stream().filter(g -> g.record.id().equals(id)).findFirst();
    }

    /** Where to stand next to a grave, or null when its world is gone. */
    public Location location(Grave g) {
        World w = Bukkit.getWorld(g.record.world());
        return w == null ? null : new Location(w, g.record.x() + 0.5, g.record.y(), g.record.z() + 0.5);
    }

    Collection<Grave> all() {
        return Collections.unmodifiableCollection(byPos.values());
    }

    public List<Grave> of(UUID owner) {
        return matching(g -> g.record.owner().equals(owner));
    }

    public List<Grave> ofName(String name) {
        return matching(g -> g.record.ownerName().equalsIgnoreCase(name));
    }

    private List<Grave> matching(Predicate<Grave> match) {
        return byPos.values().stream().filter(match)
                .sorted(Comparator.comparingLong(g -> g.record.createdAt())).toList();
    }

    /** Seconds until the grave expires, or {@link Durations#NEVER}. */
    public long secondsLeft(Grave g) {
        return lifetime(g).remaining(config().tier(g.record.tier()).expireSeconds());
    }

    private long secondsUntilPublic(Grave g) {
        return lifetime(g).remaining(config().tier(g.record.tier()).publicAfterSeconds());
    }

    private static GraveLifetime lifetime(Grave g) {
        return new GraveLifetime(g.record.createdAt(), System.currentTimeMillis());
    }

    private boolean mayOpen(Player p, Grave g) {
        return p.getUniqueId().equals(g.record.owner()) || p.hasPermission("boundgrave.admin") || secondsUntilPublic(g) == 0
                || config().pvp().killerCanOpen() && p.getUniqueId().equals(g.record.killer());
    }

    /** Last, so that a plugin that cancels the death or keeps some of the items has had its say. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        if (event.getKeepInventory()) {
            return;
        }
        // A new compass comes after respawning. In a grave, the old one would make a grave of its own at every
        // death on the way back, and those would push out the real one.
        event.getDrops().removeIf(plugin.compasses()::isCompass);
        List<ItemStack> all = event.getDrops().stream().filter(i -> i != null && !i.getType().isAir()).toList();
        int logged = config().xp() == PluginConfig.XpMode.ALL && !event.getKeepLevel()
                ? Experience.total(player.getLevel(), player.getExp()) : event.getDroppedExp();
        plugin.deathLog().record(player, all, logged, config().deathLogKeep());
        if (!player.hasPermission("boundgrave.use")
                || config().disabledWorlds().contains(player.getWorld().getName().toLowerCase(Locale.ROOT))) {
            return;
        }
        Player killer = player.getKiller() == player ? null : player.getKiller();
        if (killer != null && !config().pvp().grave()) {
            if (config().deathMessage() && !all.isEmpty()) {
                plugin.messages().send(player, "grave.pvp-drop", killer.getName());
            }
            return;
        }
        List<ItemStack> items = all.stream().filter(i -> !ignored(i)).toList();
        int xp = switch (config().xp()) {
            case DROPPED -> event.getDroppedExp();
            // Someone who keeps their level must not get it from the grave as well.
            case ALL -> event.getKeepLevel() ? event.getDroppedExp() : Experience.total(player.getLevel(), player.getExp());
            case NONE -> 0;
        };
        if (items.isEmpty() && xp == 0) {
            return;
        }
        Optional<Block> spot = findSpot(player, player.getLocation());
        if (spot.isEmpty()) {
            plugin.messages().send(player, "grave.no-space");
            return;
        }
        Block block = spot.get();
        GraveRecord record = new GraveRecord(UUID.randomUUID(), player.getUniqueId(), player.getName(),
                block.getWorld().getUID(), block.getX(), block.getY(), block.getZ(), System.currentTimeMillis(), xp,
                items.stream().map(ItemStack::serializeAsBytes).toList(), config().tierFor(player::hasPermission).name(),
                killer == null ? null : killer.getUniqueId());
        try {
            GraveChange change = new GraveChange(UUID.randomUUID(), player.getUniqueId(), null, record);
            store.prepare(change);
            pending.put(record.id(), change);
        } catch (IOException | IllegalArgumentException e) {
            plugin.getLogger().severe("Could not save a grave for " + player.getName() + ": " + e + " (items dropped normally)");
            return;
        }
        Grave g = new Grave(record, new ArrayList<>(items.stream().map(ItemStack::clone).toList()));
        event.getDrops().removeIf(i -> i != null && !i.getType().isAir() && !ignored(i));
        fresh.put(player.getUniqueId(), new Fresh(g, event.getDroppedExp()));
        if (config().xp() != PluginConfig.XpMode.NONE) {
            event.setDroppedExp(0);
        }
        byPos.put(g.pos(), g);
        g.looks = facing(player.getLocation().getYaw());
        placeHead(g, block);
        showDisplay(g, block.getWorld());
    }

    /** A plugin that ran after the grave was made may have called the death off or kept the inventory. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void afterDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        Fresh f = fresh.remove(player.getUniqueId());
        if (f == null) {
            return;
        }
        if (event.isCancelled() || event.getKeepInventory()) {
            finish(pending.get(f.grave().record.id()), false);
            if (!event.isCancelled()) {
                event.setDroppedExp(f.droppedExp());
                // What the player does not carry came from elsewhere, for example a backpack: it drops after all.
                List<ItemStack> carried = new ArrayList<>(Arrays.asList(player.getInventory().getContents()));
                f.grave().items.stream().filter(item -> !carried.remove(item)).forEach(event.getDrops()::add);
            }
            return;
        }
        GraveRecord at = f.grave().record;
        GraveChange change = pending.get(at.id());
        player.getPersistentDataContainer().set(key(change), PersistentDataType.BYTE, (byte) 1);
        trimOldGraves(player);
        // The death is now in the grave file; save the emptied inventory too, so a crash cannot restore both.
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (player.isOnline() && pending.get(at.id()) == change) {
                player.saveData();
                finish(change, true);
            }
        });
        if (config().deathMessage()) {
            plugin.messages().send(player, "grave.created", at.x(), at.y(), at.z(),
                    plugin.messages().world(player, player.getWorld()));
        }
        Player killer = at.killer() == null ? null : Bukkit.getPlayer(at.killer());
        if (killer != null && config().pvp().killerCanOpen()) {
            plugin.messages().send(killer, "grave.killer", player.getName(), at.x(), at.y(), at.z());
        }
    }

    private boolean ignored(ItemStack item) {
        return config().ignoredItems().contains(item.getType().name());
    }

    /** Respects protection plugins when configured; falls back to ignoring them rather than losing the grave. */
    private Optional<Block> findSpot(Player player, Location death) {
        if (config().respectProtection()) {
            Optional<Block> allowed = findSpot(death, b -> canBuild(player, b));
            if (allowed.isPresent()) {
                return allowed;
            }
        }
        return findSpot(death, b -> true);
    }

    /**
     * Asks the protection plugins by firing a block place event that is never carried out. This works with
     * any of them (WorldGuard, GriefPrevention, Lands, ...) without depending on their APIs.
     */
    private static boolean canBuild(Player player, Block b) {
        BlockPlaceEvent check = new BlockPlaceEvent(b, b.getState(), b.getRelative(BlockFace.DOWN),
                new ItemStack(Material.PLAYER_HEAD), player, true, EquipmentSlot.HAND);
        Bukkit.getPluginManager().callEvent(check);
        return !check.isCancelled() && check.canBuild();
    }

    private Optional<Block> findSpot(Location death, Predicate<Block> allowed) {
        World w = death.getWorld();
        int min = w.getMinHeight();
        int max = w.getMaxHeight();
        int x = death.getBlockX();
        int z = death.getBlockZ();
        int y = death.getBlockY();
        if (y < min) {
            int top = w.getHighestBlockYAt(x, z);
            if (top > min || !w.getBlockAt(x, top, z).isEmpty()) {
                y = top + 1;
            } else {
                Location spawn = w.getSpawnLocation();
                x = spawn.getBlockX();
                z = spawn.getBlockZ();
                y = spawn.getBlockY();
            }
        }
        return Placement.find((bx, by, bz) -> {
            Block b = w.getBlockAt(bx, by, bz);
            Placement.Kind k = kind(b);
            return k == Placement.Kind.FREE && !allowed.test(b) ? Placement.Kind.SOLID : k;
        }, x, y, z, min, max, config().searchRadius()).map(s -> w.getBlockAt(s.x(), s.y(), s.z()));
    }

    private Placement.Kind kind(Block b) {
        if (byPos.containsKey(Pos.of(b)) || reserved.contains(Pos.of(b))) {
            return Placement.Kind.SOLID;
        }
        if (b.isLiquid() || b.getType() == Material.SEAGRASS || b.getType() == Material.TALL_SEAGRASS) {
            return Placement.Kind.LIQUID;
        }
        return b.isEmpty() || b.isReplaceable() ? Placement.Kind.FREE : Placement.Kind.SOLID;
    }

    public Material graveBlock() {
        Material m = Material.matchMaterial(config().block());
        return m == null ? Material.PLAYER_HEAD : m;
    }

    private boolean isGraveBlock(Block b) {
        return b.getType() == Material.PLAYER_HEAD || b.getType() == graveBlock();
    }

    private void placeHead(Grave g, Block block) {
        block.setType(graveBlock(), false);
        if (block.getBlockData() instanceof Rotatable r) {
            BlockFace looks = g.looks == null ? BlockFace.SOUTH : g.looks;
            r.setRotation(block.getState() instanceof Skull ? looks.getOppositeFace() : looks);
            block.setBlockData(r, false);
        }
        if (block.getState() instanceof Skull skull) {
            skull.setOwningPlayer(Bukkit.getOfflinePlayer(g.record.owner()));
            skull.update(true, false);
        }
    }

    /** A head looks away from the side its rotation names; signs and banners look towards it. */
    private static void rememberSide(Grave g, Block block) {
        if (g.looks == null && block.getBlockData() instanceof Rotatable r) {
            g.looks = block.getState() instanceof Skull ? r.getRotation().getOppositeFace() : r.getRotation();
        }
    }

    private static BlockFace facing(float yaw) {
        BlockFace[] faces = {BlockFace.SOUTH, BlockFace.SOUTH_SOUTH_WEST, BlockFace.SOUTH_WEST, BlockFace.WEST_SOUTH_WEST,
                BlockFace.WEST, BlockFace.WEST_NORTH_WEST, BlockFace.NORTH_WEST, BlockFace.NORTH_NORTH_WEST,
                BlockFace.NORTH, BlockFace.NORTH_NORTH_EAST, BlockFace.NORTH_EAST, BlockFace.EAST_NORTH_EAST,
                BlockFace.EAST, BlockFace.EAST_SOUTH_EAST, BlockFace.SOUTH_EAST, BlockFace.SOUTH_SOUTH_EAST};
        int i = Math.round(((yaw % 360) + 360) % 360 / 22.5f) % 16;
        // The way the player came from, toward whoever walks up to the grave.
        return faces[(i + 8) % 16];
    }

    private void trimOldGraves(Player owner) {
        int max = config().tierFor(owner::hasPermission).maxPerPlayer();
        if (max <= 0) {
            return;
        }
        List<Grave> own = of(owner.getUniqueId()).stream()
                .filter(g -> Bukkit.getWorld(g.record.world()) != null).toList();
        for (int i = 0; i < own.size() - max; i++) {
            expire(own.get(i));
        }
    }

    /**
     * Everything goes into the player's inventory; armour is put on when the slot is free. What does not fit
     * stays in the grave (or is dropped at the player's feet with keep-leftovers off).
     */
    private boolean collect(Player player, Grave g, boolean recovery) {
        if (pending.containsKey(g.record.id()) || dropping.contains(g.record.id())) return false;
        PlayerInventory inv = player.getInventory();
        ItemStack[] original = Arrays.stream(inv.getContents()).map(i -> i == null ? null : i.clone()).toArray(ItemStack[]::new);
        List<ItemStack> leftovers = new ArrayList<>();
        for (ItemStack item : g.items) {
            EquipmentSlot slot = item.getType().getEquipmentSlot();
            if (wearable(item, slot) && item.getAmount() == 1 && isEmpty(inv.getItem(slot))) {
                inv.setItem(slot, item);
                continue;
            }
            leftovers.addAll(inv.addItem(item.clone()).values());
        }
        int xp = g.record.xp();
        boolean keep = (recovery || config().keepLeftovers()) && !leftovers.isEmpty();
        GraveChange change;
        try {
            GraveRecord remaining = keep ? g.record.holding(leftovers.stream().map(ItemStack::serializeAsBytes).toList(), 0) : null;
            change = new GraveChange(UUID.randomUUID(), player.getUniqueId(), g.record, remaining);
            store.prepare(change);
        } catch (IOException | RuntimeException e) {
            inv.setContents(original);
            plugin.getLogger().severe("Could not reserve grave " + g.record.id() + ": " + e);
            return false;
        }
        pending.put(change.id(), change);
        int left = keep ? leftovers.stream().mapToInt(ItemStack::getAmount).sum() : 0;
        int taken = g.itemCount() - left;
        if (xp > 0) player.giveExp(xp);
        player.getPersistentDataContainer().set(key(change), PersistentDataType.BYTE, (byte) 1);
        player.saveData();
        finish(change, true);
        if (!keep) {
            leftovers.forEach(rest -> player.getWorld().dropItemNaturally(player.getLocation(), rest));
            plugin.messages().send(player, "grave.collected", taken, xp);
        } else {
            plugin.messages().send(player, "grave.partly-collected", taken, xp, left);
        }
        player.playSound(Sound.sound(Key.key("entity.item.pickup"), Sound.Source.PLAYER, 1f, 0.8f));
        return !pending.containsKey(change.id());
    }

    /** Armour that may be put on without asking: no pumpkins or heads, and nothing that cannot be taken off again. */
    private static boolean wearable(ItemStack item, EquipmentSlot slot) {
        String name = item.getType().name();
        // Players have no other slots to wear things in: horse armour and saddles name one too.
        return switch (slot) {
            case HEAD -> name.endsWith("_HELMET");
            case CHEST -> name.endsWith("_CHESTPLATE") || name.equals("ELYTRA");
            case LEGS -> name.endsWith("_LEGGINGS");
            case FEET -> name.endsWith("_BOOTS");
            default -> false;
        } && !item.containsEnchantment(Enchantment.BINDING_CURSE);
    }

    /** Changes a grave's file ({@code null} deletes it). Left as it is, the items would be there twice after a restart. */
    private void write(UUID id, GraveRecord now) {
        boolean first = !unwritten.containsKey(id);
        try {
            if (now == null) {
                store.delete(id);
            } else {
                store.save(now);
            }
            unwritten.remove(id);
        } catch (IOException e) {
            unwritten.put(id, now);
            if (first) {
                plugin.getLogger().severe("Could not change grave file " + id + ": " + e + " (trying again until it works)");
            }
        }
    }

    /** Tries the grave files again that could not be changed. */
    public void writeAgain() {
        for (UUID id : List.copyOf(retry.keySet())) finish(pending.get(id), retry.get(id));
        for (UUID id : List.copyOf(unwritten.keySet())) {
            write(id, unwritten.get(id));
        }
    }

    private static boolean isEmpty(ItemStack i) {
        return i == null || i.getType().isAir();
    }

    private final java.util.Set<UUID> dropping = new java.util.HashSet<>();
    private final Map<UUID, Long> retryDrop = new HashMap<>();

    private void dropAll(Grave g) {
        UUID id = g.record.id();
        World w = Bukkit.getWorld(g.record.world());
        if (w == null || pending.containsKey(id) || retryDrop.getOrDefault(id, 0L) > System.currentTimeMillis()
                || !dropping.add(id)) return;
        try {
            Location at = new Location(w, g.record.x() + 0.5, g.record.y() + 0.5, g.record.z() + 0.5);
            // No player tick can pick these up until this batch either commits or rolls back.
            DropBatch.<org.bukkit.entity.Entity>commit(g.items.size(), g.record.xp(),
                    i -> w.dropItemNaturally(at, g.items.get(i).clone()),
                    xp -> w.spawn(at, ExperienceOrb.class, orb -> orb.setExperience(xp)),
                    entity -> entity.isValid() && !entity.isDead(), org.bukkit.entity.Entity::remove,
                    () -> store.delete(id));
            unwritten.remove(id);
            retryDrop.remove(id);
            forget(g);
        } catch (IOException | RuntimeException e) {
            if (retryDrop.put(id, System.currentTimeMillis() + 5000) == null)
                plugin.getLogger().warning("Grave " + id + " could not drop its contents: " + e);
        } finally {
            dropping.remove(id);
        }
    }

    private void expire(Grave g) {
        if (pending.containsKey(g.record.id()) || dropping.contains(g.record.id())) return;
        World w = Bukkit.getWorld(g.record.world());
        if (config().onExpire() == PluginConfig.ExpireAction.DROP) {
            if (w == null) {
                return; // its world is not loaded: the items wait until they can be dropped there
            }
            w.getChunkAt(g.record.x() >> 4, g.record.z() >> 4).load();
            dropAll(g);
        } else {
            remove(g);
        }
    }

    private void remove(Grave g) {
        write(g.record.id(), null);
        forget(g);
    }

    private void forget(Grave g) {
        retryDrop.remove(g.record.id());
        byPos.remove(g.pos(), g);
        if (plugin.compasses() != null) plugin.compasses().forget(g.record.id());
        if (g.display != null) {
            g.display.remove();
        }
        World w = Bukkit.getWorld(g.record.world());
        if (w != null) {
            Block b = w.getBlockAt(g.record.x(), g.record.y(), g.record.z());
            if (isGraveBlock(b)) {
                b.setType(Material.AIR, false);
            }
        }
    }

    /** Called every second. */
    public void tick() {
        writeAgain();
        for (Grave g : List.copyOf(byPos.values())) {
            if (secondsLeft(g) == 0) {
                expire(g);
                continue;
            }
            World w = Bukkit.getWorld(g.record.world());
            if (w != null && w.isChunkLoaded(g.record.x() >> 4, g.record.z() >> 4)
                    && w.getChunkAt(g.record.x() >> 4, g.record.z() >> 4).isEntitiesLoaded()) {
                restore(g, w); // the End's platform, fire, commands and more can take the block away
            }
            if (g.display != null && g.display.isValid()) {
                g.display.text(displayText(g));
            }
        }
    }

    private void showDisplay(Grave g, World w) {
        if (!config().hologram() || (g.display != null && g.display.isValid())) {
            return;
        }
        Location at = new Location(w, g.record.x() + 0.5, g.record.y() + 1.1, g.record.z() + 0.5);
        g.display = w.spawn(at, TextDisplay.class, d -> {
            d.setPersistent(false);
            d.setBillboard(Display.Billboard.CENTER);
            d.text(displayText(g));
        });
    }

    private Component displayText(Grave g) {
        long left = secondsLeft(g);
        Player owner = Bukkit.getPlayer(g.record.owner());
        var messages = plugin.messages();
        String language = messages.languageOf(owner != null ? owner : Bukkit.getConsoleSender());
        return GraveLabel.render(config().hologramLines(), messages.raw(language, "grave.contents"),
                g.record.ownerName(), g.itemCount(), g.record.xp(), left);
    }

    /** The grave block was changed in the config: graves there already get the new one. */
    public void changeBlocks(Material before) {
        if (before == graveBlock()) {
            return;
        }
        for (Grave g : byPos.values()) {
            World w = Bukkit.getWorld(g.record.world());
            if (w != null) {
                Block b = w.getBlockAt(g.record.x(), g.record.y(), g.record.z());
                if (b.getType() == before) {
                    rememberSide(g, b);
                    placeHead(g, b);
                }
            }
        }
    }

    /**
     * Time the server was stopped does not count for a grave: nobody could fetch it then. Tells the time it was
     * last running from the file {@code running}, which is touched every minute.
     */
    public void addStoppedTime(Path running) {
        long stopped;
        try {
            stopped = System.currentTimeMillis() - Files.getLastModifiedTime(running).toMillis();
        } catch (IOException e) {
            return; // the first start with this version
        }
        if (stopped < 60_000) {
            return;
        }
        for (Grave g : byPos.values()) {
            GraveRecord r = g.record;
            g.record = r.later(stopped);
            write(r.id(), g.record);
        }
    }

    public void touch(Path running) {
        try {
            Files.write(running, new byte[0]);
            Files.setLastModifiedTime(running, FileTime.fromMillis(System.currentTimeMillis()));
        } catch (IOException e) {
            plugin.getLogger().warning("Could not write " + running + ": " + e);
        }
    }

    /** The head may be missing if the world was not saved after the grave was made. */
    private void restore(Grave g, World w) {
        Block b = w.getBlockAt(g.record.x(), g.record.y(), g.record.z());
        if (isGraveBlock(b)) {
            rememberSide(g, b);
        } else if (b.isEmpty() || b.isReplaceable()) {
            placeHead(g, b);
        }
        showDisplay(g, w);
    }

    public void hideAll() {
        byPos.values().forEach(g -> {
            if (g.display != null) {
                g.display.remove();
            }
        });
    }

    public void showAll() {
        for (Grave g : byPos.values()) {
            World w = Bukkit.getWorld(g.record.world());
            if (w != null && w.isChunkLoaded(g.record.x() >> 4, g.record.z() >> 4)) {
                showDisplay(g, w);
            }
        }
    }

    private Grave at(Block b) {
        return b == null ? null : byPos.get(Pos.of(b));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        Grave g = event.getAction() == Action.RIGHT_CLICK_BLOCK ? at(event.getClickedBlock()) : null;
        if (g == null) {
            return;
        }
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        if (mayOpen(player, g)) {
            if (player.isSneaking()) {
                plugin.preview().open(player, g);
            } else {
                collect(player, g, false);
            }
        } else {
            locked(player, g);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBreak(BlockBreakEvent event) {
        Grave g = at(event.getBlock());
        if (g == null) {
            return;
        }
        event.setCancelled(true);
        if (mayOpen(event.getPlayer(), g)) {
            dropAll(g);
        } else {
            locked(event.getPlayer(), g);
        }
    }

    private void locked(Player player, Grave g) {
        long until = secondsUntilPublic(g);
        if (until == Durations.NEVER) {
            plugin.messages().send(player, "grave.locked-forever", g.record.ownerName());
        } else {
            plugin.messages().send(player, "grave.locked", g.record.ownerName(), Durations.format(until));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(b -> at(b) != null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(b -> at(b) != null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (event.getBlocks().stream().anyMatch(b -> at(b) != null)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (event.getBlocks().stream().anyMatch(b -> at(b) != null)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFlow(BlockFromToEvent event) {
        if (at(event.getToBlock()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityChangeBlock(EntityChangeBlockEvent event) {
        if (at(event.getBlock()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        Chunk c = event.getChunk();
        UUID world = c.getWorld().getUID();
        for (Grave g : byPos.values()) {
            if (g.record.world().equals(world) && g.record.x() >> 4 == c.getX() && g.record.z() >> 4 == c.getZ()) {
                restore(g, c.getWorld());
            }
        }
    }
}
