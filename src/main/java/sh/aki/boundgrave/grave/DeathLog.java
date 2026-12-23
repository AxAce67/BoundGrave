package sh.aki.boundgrave.grave;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * What players had when they died, kept per player in plugins/BoundGrave/deaths/<uuid>/ so admins can
 * look it up and give it back. Uses the same file format as graves.
 */
public final class DeathLog {

    private final Path dir;
    private final Logger log;

    public DeathLog(Path dir, Logger log) {
        this.dir = dir;
        this.log = log;
    }

    public void record(Player player, List<ItemStack> items, int xp, int keep) {
        if (keep <= 0 || items.isEmpty()) {
            return;
        }
        Location at = player.getLocation();
        long now = System.currentTimeMillis();
        GraveRecord r = new GraveRecord(UUID.randomUUID(), player.getUniqueId(), player.getName(),
                at.getWorld().getUID(), at.getBlockX(), at.getBlockY(), at.getBlockZ(), now, xp,
                items.stream().map(ItemStack::serializeAsBytes).toList());
        Path folder = dir.resolve(player.getUniqueId().toString());
        try {
            Files.createDirectories(folder);
            Files.write(folder.resolve(now + ".death"), GraveCodec.encode(r));
            List<Path> files = files(folder);
            for (int i = 0; i < files.size() - keep; i++) {
                Files.deleteIfExists(files.get(i));
            }
        } catch (IOException | IllegalArgumentException e) {
            log.warning("Could not write the death log of " + player.getName() + ": " + e);
        }
    }

    /** Oldest first. Unreadable entries are skipped. */
    public List<GraveRecord> of(UUID player) {
        Path folder = dir.resolve(player.toString());
        List<GraveRecord> result = new ArrayList<>();
        if (!Files.isDirectory(folder)) {
            return result;
        }
        try {
            for (Path f : files(folder)) {
                try {
                    result.add(GraveCodec.decode(Files.readAllBytes(f)));
                } catch (IOException | IllegalArgumentException e) {
                    log.warning("Skipping unreadable death log " + f.getFileName() + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            log.warning("Could not read the death log: " + e);
        }
        return result;
    }

    private static List<Path> files(Path folder) throws IOException {
        try (Stream<Path> s = Files.list(folder)) {
            return s.filter(p -> p.toString().endsWith(".death"))
                    .sorted(Comparator.comparingLong(DeathLog::time)).toList();
        }
    }

    private static long time(Path p) {
        String name = p.getFileName().toString();
        try {
            return Long.parseLong(name.substring(0, name.length() - ".death".length()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
