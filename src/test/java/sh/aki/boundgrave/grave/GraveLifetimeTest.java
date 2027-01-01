package sh.aki.boundgrave.grave;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GraveLifetimeTest {
    @Test
    void onlyWholeSecondsCountAndNeverStaysDisabled() {
        var age = new GraveLifetime(1000, 3999);
        assertEquals(1, age.remaining(3));
        assertEquals(0, age.remaining(1));
        assertEquals(-1, age.remaining(-1));
        assertEquals(0, new GraveLifetime(1000, 4000).remaining(3));
    }

    @Test
    void recoveryAfterRestartRespectsReceiptAndPartialReturn(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir)
            throws Exception {
        var id = java.util.UUID.randomUUID();
        var owner = java.util.UUID.randomUUID();
        var grave = new GraveRecord(id, owner, "alex", java.util.UUID.randomUUID(), 1, 2, 3, 1, 15,
                java.util.List.of(new byte[]{1}, new byte[]{2}));
        var store = new GraveStore(dir, java.util.logging.Logger.getAnonymousLogger());
        store.save(grave);
        var partial = grave.holding(java.util.List.of(new byte[]{2}), 0);
        store.prepare(new GraveChange(java.util.UUID.randomUUID(), owner, grave, partial));
        var restart = new GraveStore(dir, java.util.logging.Logger.getAnonymousLogger());
        restart.finish(restart.pending().getFirst(), true);
        assertEquals(1, restart.loadAll().getFirst().items().size());
        assertEquals(0, restart.loadAll().getFirst().xp());
        var last = new GraveChange(java.util.UUID.randomUUID(), owner, partial, null);
        restart.prepare(last);
        restart.finish(last, false);
        assertEquals(1, restart.loadAll().size());
        restart.prepare(last);
        restart.finish(last, true);
        assertTrue(restart.loadAll().isEmpty());
        assertTrue(restart.pending().isEmpty());
    }
}
