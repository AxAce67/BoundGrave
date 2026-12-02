package sh.aki.boundgrave.config;

import java.util.Locale;

/** Durations in the config: {@code 45s}, {@code 30m}, {@code 2h}, {@code 1d}, or {@code never}. */
public final class Durations {

    public static final long NEVER = -1;

    private Durations() {
    }

    /** Seconds, or {@link #NEVER}. @throws IllegalArgumentException for anything else */
    public static long parse(String raw) {
        String s = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        if (s.equals("never") || s.equals("-1")) {
            return NEVER;
        }
        if (s.isEmpty()) {
            throw new IllegalArgumentException("empty duration");
        }
        char unit = s.charAt(s.length() - 1);
        long factor = switch (unit) {
            case 's' -> 1;
            case 'm' -> 60;
            case 'h' -> 3600;
            case 'd' -> 86400;
            default -> 0;
        };
        String number = factor == 0 ? s : s.substring(0, s.length() - 1);
        if (factor == 0) {
            factor = 60;
        }
        try {
            long v = Long.parseLong(number);
            if (v < 0) {
                throw new IllegalArgumentException("negative duration: " + raw);
            }
            return Math.multiplyExact(v, factor);
        } catch (NumberFormatException | ArithmeticException e) {
            throw new IllegalArgumentException("invalid duration: " + raw);
        }
    }

    /** {@code 1:05:09} or {@code 4:09}. */
    public static String format(long seconds) {
        long h = seconds / 3600;
        long m = seconds % 3600 / 60;
        long s = seconds % 60;
        return h > 0 ? String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s) : String.format(Locale.ROOT, "%d:%02d", m, s);
    }
}
