package sh.aki.boundgrave.grave;

/** Minecraft's experience formulas. */
public final class Experience {

    private Experience() {
    }

    /** Points needed to reach {@code level} from zero. */
    public static int forLevel(int level) {
        if (level <= 16) {
            return level * level + 6 * level;
        }
        if (level <= 31) {
            return (int) (2.5 * level * level - 40.5 * level + 360);
        }
        return (int) (4.5 * level * level - 162.5 * level + 2220);
    }

    /** Points from {@code level} to the next one. */
    public static int toNext(int level) {
        if (level <= 15) {
            return 2 * level + 7;
        }
        if (level <= 30) {
            return 5 * level - 38;
        }
        return 9 * level - 158;
    }

    public static int total(int level, float progress) {
        return forLevel(level) + Math.round(progress * toNext(level));
    }
}
