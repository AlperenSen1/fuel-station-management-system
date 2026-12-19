package station.shop;

import java.util.Locale;

public final class Plates {
    private Plates() {
    }

    /**
     * Ortak kural: plaka boşluksuz ve büyük harf ("34 abc 123" → "34ABC123").
     * Boş giriş "plaka yok" demektir ve null döner. Harf ve rakam dışında karakter varsa
     * IllegalArgumentException. Türk plaka biçimi ayrıca denetlenmez; pompanın kabul ettiği
     * her plaka burada da kabul edilsin.
     */
    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String plate = raw.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        if (!plate.matches("[A-Z0-9]+")) {
            throw new IllegalArgumentException("Plaka yalnızca harf ve rakamdan oluşmalı: " + raw.strip());
        }
        return plate;
    }
}
