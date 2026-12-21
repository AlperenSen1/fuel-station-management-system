package station.live;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import station.common.Db;

// Written by: Emre Ayberk Koçaslan
/** Reads and writes fuel sales (fuel_sale table). */
public class SaleDb {

    /** The pump's unpaid sale, or null. */
    public static Sale findUnpaidSale(int pump) throws SQLException {
        String sql = "SELECT id, plate, fuel, ml, price_kurus, amount_kurus FROM fuel_sale"
                + " WHERE pump = ? AND payment IS NULL ORDER BY id LIMIT 1";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, pump);
            ResultSet rs = ps.executeQuery();
            if (!rs.next()) {
                return null;
            }
            Sale sale = new Sale();
            sale.id = rs.getInt("id");
            sale.plate = rs.getString("plate");
            sale.fuel = rs.getString("fuel");
            sale.ml = rs.getInt("ml");
            sale.priceKurus = rs.getInt("price_kurus");
            sale.amountKurus = rs.getInt("amount_kurus");
            return sale;
        }
    }

    /** Saves a new sale as unpaid (payment = NULL) and returns its id. */
    public static int saveSale(int pump, String plate, String fuel, int ml, int priceKurus, int amountKurus)
            throws SQLException {
        String sql = "INSERT INTO fuel_sale (pump, plate, fuel, ml, price_kurus, amount_kurus) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql);
             Statement s = c.createStatement()) {
            ps.setInt(1, pump);
            ps.setString(2, plate);
            ps.setString(3, fuel);
            ps.setInt(4, ml);
            ps.setInt(5, priceKurus);
            ps.setInt(6, amountKurus);
            ps.executeUpdate();

            // Id of the last row added on this connection
            ResultSet rs = s.executeQuery("SELECT last_insert_rowid()");
            rs.next();
            return rs.getInt(1);
        }
    }

    /**
     * Saves the payment of a sale (payment = CASH or CARD).
     * A paid sale is not changed and false is returned,
     * so a sale cannot be paid twice.
     */
    public static boolean pay(int saleId, String payment) throws SQLException {
        String sql = "UPDATE fuel_sale SET payment = ? WHERE id = ? AND payment IS NULL";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, payment);
            ps.setInt(2, saleId);
            int changedRows = ps.executeUpdate();
            return changedRows == 1;
        }
    }
}
