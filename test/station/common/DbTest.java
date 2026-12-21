package station.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// Written by: Alperen Sen
class DbTest {
    @TempDir
    Path dir;

    @AfterEach
    void reset() {
        System.clearProperty("station.db");
    }

    @Test
    void initCreatesTablesAndSeedsOnlyOnce() throws SQLException {
        System.setProperty("station.db", dir.resolve("test.db").toString());
        Db.init();
        Db.init();

        String paid = "SELECT SUM(ml) FROM fuel_sale WHERE plate='34ABC123' AND payment IS NOT NULL";
        String thisMonth = " AND strftime('%Y-%m',created_at)=strftime('%Y-%m','now','localtime')";
        assertEquals(250_000, number(paid + thisMonth));
        assertEquals(350_000, number(paid));
        assertEquals(1, number("SELECT COUNT(*) FROM fuel_sale WHERE pump=2 AND payment IS NULL"));
        assertEquals(3, number("SELECT COUNT(*) FROM fuel_price"));
        assertEquals(3, number("SELECT COUNT(*) FROM tank_delivery WHERE ml=10000000"));
        assertEquals(5, number("SELECT COUNT(*) FROM product"));
        assertEquals(1, number("SELECT COUNT(*) FROM product WHERE stock < min_stock"));
        assertEquals(1, number("SELECT COUNT(*) FROM shop_sale_item WHERE product_id=3"));
    }

    private static long number(String sql) throws SQLException {
        try (Connection c = Db.connect();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery(sql)) {
            r.next();
            return r.getLong(1);
        }
    }
}
