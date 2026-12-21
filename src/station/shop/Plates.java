package station.shop;

import java.util.Locale;

// Written by: Melih Kabukcu
public final class Plates {
    private Plates() {
    }

    /**
     * Shared rule: a plate has no spaces and is upper case ("34 abc 123" -> "34ABC123").
     * Empty input means "no plate" and returns null. Characters other than letters and digits
     * throw IllegalArgumentException. The Turkish plate format is not checked, so every plate
     * the pump accepts is accepted here too.
     */
    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String plate = raw.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        if (!plate.matches("[A-Z0-9]+")) {
            throw new IllegalArgumentException("A plate may contain only letters and digits: " + raw.strip());
        }
        return plate;
    }
}
