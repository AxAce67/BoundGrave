package sh.aki.boundgrave.grave;

import java.util.List;
import java.util.UUID;

/** A grave as stored on disk. Items are the server's own item bytes. */
public record GraveRecord(UUID id, UUID owner, String ownerName, UUID world, int x, int y, int z, long createdAt,
                          int xp, List<byte[]> items) {
}
