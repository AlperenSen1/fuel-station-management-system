package station.shop;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Written by: Melih Kabukcu
/** Converts between kurus and the TL text on screen, without thousands separators: 1234,50 TL. */
public final class Money {
    // At most 9 lira digits (no overflow), comma or dot, at most 2 kurus digits.
    private static final Pattern TL = Pattern.compile("(\\d{1,9})(?:[.,](\\d{1,2}))?");

    private Money() {
    }

    /** "45", "45,5", "45,50", "45.50 TL" -> kurus. IllegalArgumentException if invalid. */
    public static long parse(String text) {
        String s = text == null ? "" : text.strip();
        if (s.toUpperCase(Locale.ROOT).endsWith("TL")) {
            s = s.substring(0, s.length() - 2).strip();
        }
        Matcher m = TL.matcher(s);
        if (!m.matches()) {
            throw new IllegalArgumentException("Invalid amount: \"" + text + "\" (example: 45,50)");
        }
        long lira = Long.parseLong(m.group(1));
        String fraction = m.group(2) == null ? "00" : (m.group(2) + "0").substring(0, 2);
        return lira * 100 + Long.parseLong(fraction);
    }

    /** 4550 -> "45,50" (for edit fields, parse reads it back). */
    public static String plain(long kurus) {
        String sign = kurus < 0 ? "-" : "";
        long abs = Math.abs(kurus);
        return sign + abs / 100 + "," + String.format(Locale.ROOT, "%02d", abs % 100);
    }

    /** 4550 → "45,50 TL". */
    public static String format(long kurus) {
        return plain(kurus) + " TL";
    }
}
