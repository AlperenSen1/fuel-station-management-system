package station.shop;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import station.common.Db;

// Written by: Melih Kabukcu
/** A temporary database with the sample data, fresh for every test. */
final class TestDb {
    private TestDb() {
    }

    static void open(Path dir) throws SQLException {
        System.setProperty("station.db", dir.resolve("test.db").toString());
        Db.init();
    }

    static void close() {
        System.clearProperty("station.db");
    }

    static void exec(String sql) throws SQLException {
        try (Connection c = Db.connect(); Statement s = c.createStatement()) {
            s.executeUpdate(sql);
        }
    }

    static long number(String sql) throws SQLException {
        try (Connection c = Db.connect();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery(sql)) {
            r.next();
            return r.getLong(1);
        }
    }
}
