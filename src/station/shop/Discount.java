package station.shop;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.YearMonth;
import station.common.Db;

// Written by: Melih Kabukçu
/**
 * Shop discount: every full 100 L a plate pays for in a month earns 1000 TL.
 * The balance is calculated from fuel_sale and shop_sale; a new month starts from zero.
 */
public final class Discount {
    public static final long STEP_ML = 100_000;      // 100 L
    public static final long STEP_KURUS = 100_000;   // 1000 TL

    private Discount() {
    }

    /** A plate's discount state for one month. */
    public record Balance(String plate, YearMonth month, long paidMl, long unpaidMl, long usedKurus) {

        public long earnedKurus() {
            return earned(paidMl);
        }

        /** Earned minus used, never negative. */
        public long balanceKurus() {
            return Math.max(0, earnedKurus() - usedKurus);
        }

        /** Paid fuel still needed for the next 1000 TL, in ml. */
        public long mlToNextStep() {
            return STEP_ML - paidMl % STEP_ML;
        }
    }

    /** Every full 100 L = 1000 TL; extra liters count towards the next step. */
    public static long earned(long paidMl) {
        return paidMl / STEP_ML * STEP_KURUS;
    }

    /** The plate's state for this month. */
    public static Balance of(String plate) throws SQLException {
        try (Connection c = Db.connect()) {
            return of(c, plate, YearMonth.now());
        }
    }

    /**
     * Reads with the given connection; used inside the checkout transaction.
     * A fuel sale counts for the month it was created (there is no payment date).
     */
    public static Balance of(Connection c, String plate, YearMonth month) throws SQLException {
        String yearMonth = month.toString(); // "2026-12", same format as strftime('%Y-%m')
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
