package station.price;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import station.common.Db;

/** Yakıt fiyatlarını veritabanından okur. */
public class PriceDb {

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
