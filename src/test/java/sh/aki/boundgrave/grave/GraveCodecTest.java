package sh.aki.boundgrave.grave;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GraveCodecTest {

    private static GraveRecord sample(List<byte[]> items) {
        return new GraveRecord(UUID.randomUUID(), UUID.randomUUID(), "Steve", UUID.randomUUID(), -120, -63, 4500,
                1_790_000_000_000L, 42, items);
    }

    @Test
    void roundTrip() {
        GraveRecord g = sample(List.of(new byte[]{1, 2, 3}, new byte[500]));
        GraveRecord back = GraveCodec.decode(GraveCodec.encode(g));
        assertEquals(g.id(), back.id());
        assertEquals(g.owner(), back.owner());
        assertEquals("Steve", back.ownerName());
        assertEquals(g.world(), back.world());
        assertEquals(-120, back.x());
        assertEquals(-63, back.y());
        assertEquals(4500, back.z());
        assertEquals(g.createdAt(), back.createdAt());
        assertEquals(42, back.xp());
        assertEquals(2, back.items().size());
        assertArrayEquals(g.items().get(1), back.items().get(1));
        assertEquals(0, GraveCodec.decode(GraveCodec.encode(sample(List.of()))).items().size());
    }

    @Test
    void keepsTierAndKiller() {
        GraveRecord g = sample(List.of(new byte[]{1, 2, 3}));
        assertEquals(1, GraveCodec.encode(g)[0], "older versions can read graves without them");
        UUID killer = UUID.randomUUID();
        GraveRecord with = new GraveRecord(g.id(), g.owner(), g.ownerName(), g.world(), g.x(), g.y(), g.z(), g.createdAt(),
                g.xp(), g.items(), "vip", killer);
        for (GraveRecord r : new GraveRecord[]{with, with.later(5000), with.holding(List.of(), 0)}) {
            GraveRecord back = GraveCodec.decode(GraveCodec.encode(r));
            assertEquals("vip", back.tier());
            assertEquals(killer, back.killer());
            assertEquals(r.createdAt(), back.createdAt());
            assertEquals(r.xp(), back.xp());
        }
        GraveRecord back = GraveCodec.decode(GraveCodec.encode(g));
        assertEquals("", back.tier());
        assertEquals(null, back.killer());
    }

    @Test
    void rejectsDamagedData() {
        byte[] good = GraveCodec.encode(sample(List.of(new byte[]{1, 2, 3})));
        byte[] future = good.clone();
        future[0] = 7;
        for (byte[] bad : new byte[][]{Arrays.copyOf(good, good.length - 1), Arrays.copyOf(good, good.length + 2),
                future, {}, {1}}) {
            assertThrows(IllegalArgumentException.class, () -> GraveCodec.decode(bad));
        }
    }
}
