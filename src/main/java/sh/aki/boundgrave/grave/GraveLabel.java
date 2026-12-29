package sh.aki.boundgrave.grave;

import net.kyori.adventure.text.Component;
import sh.aki.boundgrave.config.Durations;
import sh.aki.boundgrave.text.Text;
import java.util.List;
import java.util.Map;

/** Renders the configured display from a single snapshot of counts and time. */
final class GraveLabel {
    private GraveLabel() {}

    static Component render(List<String> lines, String template, String owner, int count, int xp, long left) {
        String items = Integer.toString(count);
        String experience = Integer.toString(xp);
        String contents = template.replace("{0}", items).replace("{1}", experience);
        Map<String, String> values = Map.of("contents", contents, "player", owner, "items", items,
                "xp", experience, "time", left == Durations.NEVER ? "∞" : Durations.format(left));
        Component text = Component.empty();
        for (int i = 0; i < lines.size(); i++) {
            text = text.append(Text.parse(lines.get(i), values));
            if (i < lines.size() - 1) {
                text = text.append(Component.newline());
            }
        }
        return text;
    }
}
