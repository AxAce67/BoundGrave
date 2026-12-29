package sh.aki.boundgrave.grave;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GraveLabelTest {
    @Test
    void multilineLabelKeepsCountsAndNeverExpiry() {
        var label = GraveLabel.render(java.util.List.of("{player}", "{contents} {time}"),
                "{0} items {1} XP", "Alex", 9, 3, -1);
        assertEquals("Alex\n9 items 3 XP ∞",
                net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(label));
    }
}
