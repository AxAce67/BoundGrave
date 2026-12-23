package sh.aki.boundgrave.grave;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlacementTest {

    /** Ground at y=63 and below, air above, plus overrides. */
    private static final class Fake implements Placement.World {
        final Map<String, Placement.Kind> blocks = new HashMap<>();

        Fake set(int x, int y, int z, Placement.Kind k) {
            blocks.put(x + "," + y + "," + z, k);
            return this;
        }

        @Override
        public Placement.Kind at(int x, int y, int z) {
            return blocks.getOrDefault(x + "," + y + "," + z, y <= 63 ? Placement.Kind.SOLID : Placement.Kind.FREE);
        }
    }

    private static Optional<Placement.Spot> find(Fake w, int x, int y, int z) {
        return Placement.find(w, x, y, z, -64, 320, 3);
    }

    @Test
    void deathSpotWhenFree() {
        assertEquals(Optional.of(new Placement.Spot(0, 64, 0)), find(new Fake(), 0, 64, 0));
    }

    @Test
    void upOutOfLiquid() {
        Fake w = new Fake();
        for (int y = 64; y < 70; y++) {
            w.set(0, y, 0, Placement.Kind.LIQUID);
        }
        assertEquals(Optional.of(new Placement.Spot(0, 70, 0)), find(w, 0, 64, 0));
    }

    @Test
    void surfaceOfDeepWater() {
        Fake w = new Fake();
        for (int y = 20; y < 63; y++) {
            w.set(0, y, 0, Placement.Kind.LIQUID);
        }
        w.set(0, 63, 0, Placement.Kind.FREE);
        assertEquals(Optional.of(new Placement.Spot(0, 63, 0)), find(w, 0, 20, 0));
    }

    @Test
    void sidewaysWhenBuriedAndPreferGround() {
        Fake w = new Fake();
        for (int y = 64; y <= 80; y++) {
            w.set(0, y, 0, Placement.Kind.SOLID);
        }
        Placement.Spot s = find(w, 0, 64, 0).orElseThrow();
        assertEquals(64, s.y());
        assertEquals(1, Math.max(Math.abs(s.x()), Math.abs(s.z())));
    }

    @Test
    void nothingFreeInSolidRock() {
        Placement.World rock = (x, y, z) -> Placement.Kind.SOLID;
        assertTrue(Placement.find(rock, 0, 10, 0, -64, 320, 3).isEmpty());
    }

    @Test
    void staysInsideTheWorldHeight() {
        Placement.Spot s = Placement.find((x, y, z) -> Placement.Kind.FREE, 0, 400, 0, -64, 320, 3).orElseThrow();
        assertEquals(319, s.y());
        s = Placement.find((x, y, z) -> Placement.Kind.FREE, 0, -100, 0, -64, 320, 3).orElseThrow();
        assertEquals(-64, s.y());
    }
}
