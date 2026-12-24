package sh.aki.boundgrave.grave;

import java.util.List;
import java.util.UUID;

/**
 * A grave as stored on disk. Items are the server's own item bytes.
 *
 * @param tier   the tier from the config its owner had, or "" for none
 * @param killer the player who killed the owner, or null
 */
public record GraveRecord(UUID id, UUID owner, String ownerName, UUID world, int x, int y, int z, long createdAt,
                          int xp, List<byte[]> items, String tier, UUID killer) {

    public GraveRecord(UUID id, UUID owner, String ownerName, UUID world, int x, int y, int z, long createdAt,
                       int xp, List<byte[]> items) {
        this(id, owner, ownerName, world, x, y, z, createdAt, xp, items, "", null);
    }

    GraveRecord holding(List<byte[]> now, int nowXp) {
        return new GraveRecord(id, owner, ownerName, world, x, y, z, createdAt, nowXp, now, tier, killer);
    }

    GraveRecord later(long millis) {
        return new GraveRecord(id, owner, ownerName, world, x, y, z, createdAt + millis, xp, items, tier, killer);
    }
}
