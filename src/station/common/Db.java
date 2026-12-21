package station.common;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.sqlite.SQLiteDataSource;

// Written by: Alperen Sen
public final class Db {
    private static final String SCHEMA_SQL = """
            CREATE TABLE IF NOT EXISTS fuel_price (
              fuel TEXT PRIMARY KEY,
              price_kurus INTEGER NOT NULL CHECK (price_kurus > 0));
            CREATE TABLE IF NOT EXISTS tank (
              fuel TEXT PRIMARY KEY,
              capacity_ml INTEGER NOT NULL,
              limit_ml INTEGER NOT NULL);
            CREATE TABLE IF NOT EXISTS tank_delivery (
              id INTEGER PRIMARY KEY,
              fuel TEXT NOT NULL REFERENCES tank(fuel),
              ml INTEGER NOT NULL CHECK (ml > 0),
              created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')));
            CREATE TABLE IF NOT EXISTS fuel_sale (
              id INTEGER PRIMARY KEY,
              pump INTEGER NOT NULL CHECK (pump BETWEEN 1 AND 6),
              plate TEXT NOT NULL,
              fuel TEXT NOT NULL REFERENCES tank(fuel),
              ml INTEGER NOT NULL CHECK (ml >= 0),
              price_kurus INTEGER NOT NULL,
              amount_kurus INTEGER NOT NULL,
              payment TEXT CHECK (payment IN ('CASH','CARD')),   -- NULL = awaiting payment
              created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')));
            CREATE TABLE IF NOT EXISTS product (
              id INTEGER PRIMARY KEY,
              name TEXT NOT NULL UNIQUE,
              price_kurus INTEGER NOT NULL CHECK (price_kurus > 0),
              stock INTEGER NOT NULL CHECK (stock >= 0),
              min_stock INTEGER NOT NULL CHECK (min_stock >= 0));
            CREATE TABLE IF NOT EXISTS shop_sale (
              id INTEGER PRIMARY KEY,
              plate TEXT,
              total_kurus INTEGER NOT NULL,
              discount_kurus INTEGER NOT NULL DEFAULT 0,
              payment TEXT CHECK (payment IN ('CASH','CARD')),   -- NULL = fully covered by the discount
              created_at TEXT NOT NULL DEFAULT (datetime('now','localtime')));
            CREATE TABLE IF NOT EXISTS shop_sale_item (
              sale_id INTEGER NOT NULL REFERENCES shop_sale(id),
              product_id INTEGER NOT NULL REFERENCES product(id),
              qty INTEGER NOT NULL CHECK (qty > 0),
              price_kurus INTEGER NOT NULL);
            """;

    private static final String SAMPLE_DATA_SQL = """
            INSERT INTO fuel_price (fuel, price_kurus) VALUES
              ('GASOLINE95', 4500), ('DIESEL', 4600), ('LPG', 2500);

            INSERT INTO tank (fuel, capacity_ml, limit_ml) VALUES
              ('GASOLINE95', 20000000, 2000000),
              ('DIESEL',     20000000, 2000000),
              ('LPG',        20000000, 2000000);

            -- Opening delivery is dated before every sale.
            INSERT INTO tank_delivery (fuel, ml, created_at) VALUES
              ('GASOLINE95', 10000000, datetime('now','localtime','start of month','-1 month')),
              ('DIESEL',     10000000, datetime('now','localtime','start of month','-1 month')),
              ('LPG',        10000000, datetime('now','localtime','start of month','-1 month'));

            -- 34ABC123: 250 L paid this month (2000 TL discount), 100 L last month.
            INSERT INTO fuel_sale (pump, plate, fuel, ml, price_kurus, amount_kurus, payment, created_at) VALUES
              (1, '34ABC123', 'DIESEL', 150000, 4600, 690000, 'CASH', datetime('now','localtime')),
              (3, '34ABC123', 'DIESEL', 100000, 4600, 460000, 'CARD', datetime('now','localtime')),
              (1, '34ABC123', 'DIESEL', 100000, 4600, 460000, 'CASH', datetime('now','localtime','start of month','-1 day'));

            -- Pump 2: a sale awaiting payment.
            INSERT INTO fuel_sale (pump, plate, fuel, ml, price_kurus, amount_kurus) VALUES
              (2, '06XYZ06', 'GASOLINE95', 40000, 4500, 180000);

            INSERT INTO product (id, name, price_kurus, stock, min_stock) VALUES
              (1, 'Water 0.5 L',        1000, 100, 20),
              (2, 'Cola 1 L',        4500,  40, 10),
              (3, 'Chocolate',        2500,  60, 15),
              (4, 'Washer Fluid 3 L',   12000,  25,  5),
              (5, 'Motor Oil 1 L', 45000,   3,  5);  -- below the threshold

            -- Shop sale without a discount.
            INSERT INTO shop_sale (id, total_kurus, payment) VALUES (1, 4500, 'CASH');
            INSERT INTO shop_sale_item (sale_id, product_id, qty, price_kurus) VALUES
              (1, 1, 2, 1000), (1, 3, 1, 2500);
            """;

    private Db() {
    }

    /** New connection; the caller closes it. Database path: -DtestFile=... (default station.db). */
    public static Connection connect() {
        Connection conn = null;
        try {
            SQLiteDataSource ds = new SQLiteDataSource();
            // getProperty returns the value of the first name; if it is not set, it returns the second.
            // testFile is null unless a test sets it, so the program connects to station.db.
            ds.setUrl("jdbc:sqlite:" + System.getProperty("testFile", "station.db"));
            conn = ds.getConnection();
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(0);
        }
        return conn;
    }

    /** Creates the tables and loads the sample data into an empty database. */
    public static void init() throws SQLException {
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.executeUpdate(SCHEMA_SQL);
            c.setAutoCommit(false);
            boolean empty;
            try (ResultSet r = s.executeQuery("SELECT 1 FROM fuel_price")) {
                empty = !r.next();
            }
            // shortcut: sample data goes into every new database; split it from base data before real use.
            if (empty) {
                s.executeUpdate(SAMPLE_DATA_SQL);
            }
            c.commit();
        }
    }
}
