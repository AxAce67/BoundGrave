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
}
