package sh.aki.boundgrave.grave;

import java.io.IOException;
import java.util.ArrayList;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Predicate;

/** A grave remains the authoritative copy until all entities exist and its file can be removed. */
final class DropBatch {
    private DropBatch() {}

    @FunctionalInterface
    interface Delete {
        void run() throws IOException;
    }

    static <E> void commit(int stacks, int xp, IntFunction<E> drop, IntFunction<E> orb,
                           Predicate<E> valid, Consumer<E> remove, Delete delete) throws IOException {
        var created = new ArrayList<E>();
        try {
            for (int i = 0; i < stacks; i++) created.add(drop.apply(i));
            if (xp > 0) created.add(orb.apply(xp));
            for (E entity : created) {
                if (entity == null || !valid.test(entity)) throw new IOException("Spawn cancelled");
            }
            delete.run();
        } catch (IOException | RuntimeException failure) {
            for (E entity : created) {
                if (entity == null) continue;
                try {
                    remove.accept(entity);
                } catch (RuntimeException e) {
                    failure.addSuppressed(e);
                }
            }
            throw failure;
        }
    }
}
