package station.shop;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.YearMonth;
import station.common.Db;

/**
 * Market indirimi: bir plakanın bir ayda ödenmiş her tam 100 L yakıtı 1000 TL indirim kazandırır.
 * Bakiye saklanmaz, fuel_sale ve shop_sale tablolarından hesaplanır. Yeni ayda her şey sıfırdan başlar.
 */
public final class Discount {
    public static final long STEP_ML = 100_000;      // 100 L
    public static final long STEP_KURUS = 100_000;   // 1000 TL

    private Discount() {
    }

    /** Bir plakanın bir aydaki indirim durumu. */
    public record Balance(String plate, YearMonth month, long paidMl, long unpaidMl, long usedKurus) {

        public long earnedKurus() {
            return earned(paidMl);
        }

        /** Kazanılan − kullanılan. Negatif olmaz. */
        public long balanceKurus() {
            return Math.max(0, earnedKurus() - usedKurus);
        }

        /** Bir sonraki 1000 TL için daha kaç ml ödenmiş yakıt gerekiyor. */
        public long mlToNextStep() {
            return STEP_ML - paidMl % STEP_ML;
        }
    }

    /** Her tam 100 L = 1000 TL; artan litre bir sonraki adıma birikir. */
    public static long earned(long paidMl) {
        return paidMl / STEP_ML * STEP_KURUS;
    }

    /** Plakanın bu ayki durumu. */
    public static Balance of(String plate) throws SQLException {
        try (Connection c = Db.connect()) {
            return of(c, plate, YearMonth.now());
        }
    }

    /**
     * Verilen bağlantıyla okur; satış tamamlanırken aynı transaction içinde kullanılır.
     * Yakıt satışı oluşturulduğu aya sayılır (şemada ayrı bir ödeme tarihi yok).
     */
    public static Balance of(Connection c, String plate, YearMonth month) throws SQLException {
        String yearMonth = month.toString(); // "2026-12", strftime('%Y-%m') ile aynı biçim
        long paidMl;
        long unpaidMl;
        try (PreparedStatement s = c.prepareStatement(
                "SELECT COALESCE(SUM(CASE WHEN payment IS NOT NULL THEN ml END), 0),"
                        + " COALESCE(SUM(CASE WHEN payment IS NULL THEN ml END), 0)"
                        + " FROM fuel_sale WHERE plate = ? AND strftime('%Y-%m', created_at) = ?")) {
            s.setString(1, plate);
            s.setString(2, yearMonth);
            try (ResultSet r = s.executeQuery()) {
                r.next();
                paidMl = r.getLong(1);
                unpaidMl = r.getLong(2);
            }
        }
        long usedKurus;
        try (PreparedStatement s = c.prepareStatement(
                "SELECT COALESCE(SUM(discount_kurus), 0) FROM shop_sale"
                        + " WHERE plate = ? AND strftime('%Y-%m', created_at) = ?")) {
            s.setString(1, plate);
            s.setString(2, yearMonth);
            try (ResultSet r = s.executeQuery()) {
                r.next();
                usedKurus = r.getLong(1);
            }
        }
        return new Balance(plate, month, paidMl, unpaidMl, usedKurus);
    }
}
