package sh.aki.boundgrave.grave;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DropBatchTest {
    @Test
    void cancellationExceptionOrFailedDeleteLeavesOriginalAndNoLooseItems() {
        for (String problem : List.of("cancel", "xp", "exception", "disk")) {
            var live = new ArrayList<Integer>();
            assertThrows(Exception.class, () -> DropBatch.<Integer>commit(3, 42, i -> {
                if (i == 1 && problem.equals("exception")) throw new IllegalStateException();
                live.add(i);
                return i;
            }, xp -> { live.add(xp); return xp; },
                    i -> !(i == 1 && problem.equals("cancel") || i == 42 && problem.equals("xp")),
                    live::remove, () -> {
                        if (problem.equals("disk")) throw new IOException();
                        fail("The original grave must survive");
                    }));
            assertTrue(live.isEmpty());
        }
    }

    @Test
    void deletesAfterAllSpawns() throws IOException {
        var order = new ArrayList<Integer>();
        DropBatch.commit(2, 42, i -> i, xp -> xp, order::add, i -> fail(), () -> order.add(-1));
        assertEquals(List.of(0, 1, 42, -1), order);
    }
}
