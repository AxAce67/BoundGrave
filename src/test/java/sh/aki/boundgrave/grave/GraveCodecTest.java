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

    @Test
    void deathJournalRequiresReceiptBeforeMakingGrave(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir)
            throws Exception {
        GraveStore store = new GraveStore(dir, java.util.logging.Logger.getAnonymousLogger());
        GraveRecord g = sample(List.of(new byte[]{4}));
        var death = new GraveChange(UUID.randomUUID(), g.owner(), null, g);
        store.prepare(death);
        assertEquals(0, store.loadAll().size());
        store.finish(store.pending().getFirst(), false);
        assertEquals(0, store.loadAll().size());
        store.prepare(death);
        store.finish(store.pending().getFirst(), true);
        assertEquals(42, store.loadAll().getFirst().xp());
        assertEquals(0, store.pending().size());
    }

    @Test
    void interruptedCollectionReconcilesItemsAndXp(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir)
            throws Exception {
        GraveRecord g = sample(List.of(new byte[]{1}, new byte[]{2}));
        var log = java.util.logging.Logger.getAnonymousLogger();
        for (boolean partial : List.of(true, false)) {
            for (boolean received : List.of(true, false)) {
                var store = new GraveStore(dir, log);
                store.save(g);
                var change = new GraveChange(UUID.randomUUID(), UUID.randomUUID(), g,
                        partial ? g.holding(List.of(new byte[]{2}), 0) : null);
                store.prepare(change);
                assertThrows(java.io.IOException.class, () -> store.prepare(change));
                var restarted = new GraveStore(dir, log);
                assertEquals(0, restarted.loadAll().size());
                var saved = restarted.pending().getFirst();
                assertEquals(change.receipt(), saved.receipt());
                assertEquals(change.player(), saved.player());
                restarted.finish(saved, received);
                var graves = restarted.loadAll();
                if (!received) {
                    assertEquals(42, graves.getFirst().xp());
                    assertEquals(2, graves.getFirst().items().size());
                } else if (partial) {
                    assertEquals(0, graves.getFirst().xp());
                    assertEquals(1, graves.getFirst().items().size());
                } else {
                    assertEquals(0, graves.size());
                }
            }
        }
    }

    @Test
    void failedFinalWriteCannotExposeAnOldGrave(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir)
            throws Exception {
        GraveStore store = new GraveStore(dir, java.util.logging.Logger.getAnonymousLogger());
        GraveRecord g = sample(List.of(new byte[]{1}));
        store.save(g);
        var change = new GraveChange(UUID.randomUUID(), g.owner(), g, g.holding(g.items(), 0));
        store.prepare(change);
        var blocker = java.nio.file.Files.createDirectory(dir.resolve(g.id() + ".grave.tmp"));
        assertThrows(java.io.IOException.class, () -> store.finish(change, true));
        assertEquals(0, store.loadAll().size());
        java.nio.file.Files.delete(blocker);
        store.finish(store.pending().getFirst(), true);
        assertEquals(0, store.loadAll().getFirst().xp());
    }
}
