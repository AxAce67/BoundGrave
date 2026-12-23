package sh.aki.boundgrave.grave;

import java.util.Optional;

/**
 * Where a grave goes: the death spot if it is free, otherwise the nearest free spot above it, otherwise
 * the nearest one around it. Never inside liquid, never replacing a block that is not replaceable.
 */
public final class Placement {

    public enum Kind { FREE, LIQUID, SOLID }

    @FunctionalInterface
    public interface World {
        Kind at(int x, int y, int z);
    }

    public record Spot(int x, int y, int z) {
    }

    private static final int UP = 12;

    private Placement() {
    }

    /** Empty when nothing free is found (for example a death deep in the void or inside solid rock). */
    public static Optional<Spot> find(World w, int x, int y, int z, int minY, int maxY, int radius) {
        int start = Math.max(minY, Math.min(y, maxY - 1));
        for (int dy = 0; dy <= UP && start + dy < maxY; dy++) {
            if (w.at(x, start + dy, z) == Kind.FREE) {
                return Optional.of(new Spot(x, start + dy, z));
            }
        }
        // Deep water: the surface, however far, instead of no grave at all.
        int up = start;
        while (up < maxY && w.at(x, up, z) == Kind.LIQUID) {
            up++;
        }
        if (up > start && up < maxY && w.at(x, up, z) == Kind.FREE) {
            return Optional.of(new Spot(x, up, z));
        }
        for (int r = 1; r <= radius; r++) {
            Spot best = null;
            int bestScore = Integer.MAX_VALUE;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    for (int dy = -1; dy <= 3; dy++) {
                        int yy = start + dy;
                        if (yy < minY || yy >= maxY || w.at(x + dx, yy, z + dz) != Kind.FREE) {
                            continue;
                        }
                        // prefer spots that stand on something, then the ones closest to the death height
                        boolean grounded = yy - 1 >= minY && w.at(x + dx, yy - 1, z + dz) == Kind.SOLID;
                        int score = Math.abs(dy) + (grounded ? 0 : 10);
                        if (score < bestScore) {
                            bestScore = score;
                            best = new Spot(x + dx, yy, z + dz);
                        }
                    }
                }
            }
            if (best != null) {
                return Optional.of(best);
            }
        }
        return Optional.empty();
    }
}
