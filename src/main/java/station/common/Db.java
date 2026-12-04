package station.common;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.sqlite.SQLiteConfig;

public final class Db {
    private Db() {
    }

    /** Yeni bağlantı; kapatmak çağıranın işi. Veritabanı yolu: -Dstation.db=... (varsayılan station.db). */
    public static Connection connect() throws SQLException {
        SQLiteConfig config = new SQLiteConfig();
        config.setBusyTimeout(5000);
        config.enforceForeignKeys(true);
        // IMMEDIATE: a deferred read-then-write transaction fails with SQLITE_BUSY without waiting.
        config.setTransactionMode(SQLiteConfig.TransactionMode.IMMEDIATE);
        return config.createConnection("jdbc:sqlite:" + System.getProperty("station.db", "station.db"));
    }

    /** Tabloları oluşturur; veritabanı boşsa örnek veriyi yükler. */
    public static void init() throws SQLException {
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.executeUpdate(script("/schema.sql"));
            c.setAutoCommit(false);
            boolean empty;
            try (ResultSet r = s.executeQuery("SELECT 1 FROM fuel_price")) {
                empty = !r.next();
            }
            // shortcut: sample data goes into every new database; split it from base data before real use.
            if (empty) {
                s.executeUpdate(script("/seed.sql"));
            }
            c.commit();
        }
    }

    private static String script(String name) {
        try (InputStream in = Db.class.getResourceAsStream(name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
