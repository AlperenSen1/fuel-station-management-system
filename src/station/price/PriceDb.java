package station.price;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import station.common.Db;

/** Yakıt fiyatlarını veritabanından okur ve günceller. */
public class PriceDb {

    /** Yakıtın fiyatını değiştirir (kuruş). Yakıt yoksa hata verir. */
    public static void setPrice(String fuel, int priceKurus) throws SQLException {
        String sql = "UPDATE fuel_price SET price_kurus = ? WHERE fuel = ?";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, priceKurus);
            ps.setString(2, fuel);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Böyle bir yakıt yok: " + fuel);
            }
        }
    }

    /** Yakıtın güncel fiyatı (kuruş). Yakıt yoksa hata verir. */
    public static int getPrice(String fuel) throws SQLException {
        String sql = "SELECT price_kurus FROM fuel_price WHERE fuel = ?";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, fuel);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new SQLException("Böyle bir yakıt yok: " + fuel);
    }
}
