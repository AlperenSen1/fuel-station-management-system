package station.shop;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import station.common.Db;

// Written by: Melih Kabukçu
/** Adds and edits products and receives stock. Invalid values are rejected. */
public final class ProductStore {
    private ProductStore() {
    }

    public static List<Product> all() throws SQLException {
        String sql = "SELECT id, name, price_kurus, stock, min_stock FROM product ORDER BY id";
        List<Product> products = new ArrayList<>();
        try (Connection c = Db.connect();
             PreparedStatement s = c.prepareStatement(sql);
             ResultSet r = s.executeQuery()) {
            while (r.next()) {
                products.add(new Product(r.getLong(1), r.getString(2), r.getLong(3), r.getInt(4), r.getInt(5)));
            }
        }
        return products;
    }

    /** A new product has no stock; stock comes with a stock entry. Returns the new id. */
    public static long add(String name, long priceKurus, int minStock) throws SQLException {
        String cleanName = check(name, priceKurus, minStock);
        try (Connection c = Db.connect()) {
            checkNameFree(c, cleanName, -1);
            try (PreparedStatement s = c.prepareStatement(
                    "INSERT INTO product (name, price_kurus, stock, min_stock) VALUES (?, ?, 0, ?)")) {
                s.setString(1, cleanName);
                s.setLong(2, priceKurus);
                s.setInt(3, minStock);
                s.executeUpdate();
            }
            try (PreparedStatement s = c.prepareStatement("SELECT last_insert_rowid()");
                 ResultSet r = s.executeQuery()) {
                r.next();
                return r.getLong(1);
            }
        }
    }

    /** Changes name, price and minimum. Past sales keep their own price. */
    public static void update(long id, String name, long priceKurus, int minStock) throws SQLException {
        String cleanName = check(name, priceKurus, minStock);
        try (Connection c = Db.connect()) {
            checkNameFree(c, cleanName, id);
            try (PreparedStatement s = c.prepareStatement(
                    "UPDATE product SET name = ?, price_kurus = ?, min_stock = ? WHERE id = ?")) {
                s.setString(1, cleanName);
                s.setLong(2, priceKurus);
                s.setInt(3, minStock);
                s.setLong(4, id);
                if (s.executeUpdate() == 0) {
                    throw new IllegalArgumentException("Product not found.");
                }
            }
        }
    }

    /** Stock must not exceed the int limit, or it would show as negative. */
    public static void addStock(long id, int qty) throws SQLException {
        if (qty <= 0) {
            throw new IllegalArgumentException("Stock entry must be at least 1.");
        }
        try (Connection c = Db.connect()) {
            long stock;
            try (PreparedStatement s = c.prepareStatement("SELECT stock FROM product WHERE id = ?")) {
                s.setLong(1, id);
                try (ResultSet r = s.executeQuery()) {
                    if (!r.next()) {
                        throw new IllegalArgumentException("Product not found.");
                    }
                    stock = r.getLong(1);
                }
            }
            if (stock + qty > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("Stock can be at most " + Integer.MAX_VALUE + " (now "
                        + stock + ").");
            }
            try (PreparedStatement s = c.prepareStatement("UPDATE product SET stock = stock + ? WHERE id = ?")) {
                s.setInt(1, qty);
                s.setLong(2, id);
                s.executeUpdate();
            }
        }
    }

    private static String check(String name, long priceKurus, int minStock) {
        String cleanName = name == null ? "" : name.strip();
        if (cleanName.isEmpty()) {
            throw new IllegalArgumentException("Product name cannot be empty.");
        }
        if (priceKurus <= 0) {
            throw new IllegalArgumentException("Price must be greater than zero.");
        }
        if (minStock < 0) {
            throw new IllegalArgumentException("Minimum stock cannot be negative.");
        }
        return cleanName;
    }

    private static void checkNameFree(Connection c, String name, long exceptId) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("SELECT 1 FROM product WHERE name = ? AND id <> ?")) {
            s.setString(1, name);
            s.setLong(2, exceptId);
            try (ResultSet r = s.executeQuery()) {
                if (r.next()) {
                    throw new IllegalArgumentException("A product with this name already exists: " + name);
                }
            }
        }
    }
}
