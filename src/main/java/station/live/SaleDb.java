package station.live;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import station.common.Db;

/** Yakıt satışlarını (fuel_sale tablosu) okur ve yazar. */
public class SaleDb {

    /** Bu pompada ödemesi alınmamış satış var mı? */
    public static boolean hasUnpaidSale(int pump) throws SQLException {
        String sql = "SELECT COUNT(*) FROM fuel_sale WHERE pump = ? AND payment IS NULL";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, pump);
            ResultSet rs = ps.executeQuery();
            rs.next();
            return rs.getInt(1) > 0;
        }
    }

    /** Yeni satışı ödeme bekliyor olarak (payment = NULL) kaydeder. */
    public static void saveSale(int pump, String plate, String fuel, int ml, int priceKurus, int amountKurus)
            throws SQLException {
        String sql = "INSERT INTO fuel_sale (pump, plate, fuel, ml, price_kurus, amount_kurus) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = Db.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, pump);
            ps.setString(2, plate);
            ps.setString(3, fuel);
            ps.setInt(4, ml);
            ps.setInt(5, priceKurus);
            ps.setInt(6, amountKurus);
            ps.executeUpdate();
        }
    }
}
