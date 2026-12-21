package station.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// Written by: Melih Kabukcu
class ProductStoreTest {
    @TempDir
    Path dir;

    @BeforeEach
    void open() throws SQLException {
        TestDb.open(dir);
    }

    @AfterEach
    void close() {
        TestDb.close();
    }

    @Test
    void listsSeedProductsAndFlagsLowStock() throws SQLException {
        List<Product> products = ProductStore.all();
        assertEquals(5, products.size());
        List<String> low = products.stream().filter(Product::belowMin).map(Product::name).toList();
        assertEquals(List.of("Motor Oil 1 L"), low);
    }

    @Test
    void addsProductWithoutStock() throws SQLException {
        long id = ProductStore.add("  Bagel  ", 1500, 10);
        Product p = find(id);
        assertEquals(new Product(id, "Bagel", 1500, 0, 10), p);
    }

    @Test
    void editsNamePriceAndThreshold() throws SQLException {
        ProductStore.update(2, "Cola 1.5 L", 5500, 12);
        assertEquals(new Product(2, "Cola 1.5 L", 5500, 40, 12), find(2));
    }

    @Test
    void rejectsInvalidProducts() throws SQLException {
        assertThrows(IllegalArgumentException.class, () -> ProductStore.add(" ", 1000, 1));
        assertThrows(IllegalArgumentException.class, () -> ProductStore.add("Bagel", 0, 1));
        assertThrows(IllegalArgumentException.class, () -> ProductStore.add("Bagel", -100, 1));
        assertThrows(IllegalArgumentException.class, () -> ProductStore.add("Bagel", 1000, -1));
        assertThrows(IllegalArgumentException.class, () -> ProductStore.add("Cola 1 L", 1000, 1));
        assertThrows(IllegalArgumentException.class, () -> ProductStore.update(1, "Cola 1 L", 1000, 1));
        assertThrows(IllegalArgumentException.class, () -> ProductStore.update(99, "Nothing", 1000, 1));
        assertEquals(5, ProductStore.all().size());
        assertEquals(new Product(1, "Water 0.5 L", 1000, 100, 20), find(1));
    }

    @Test
    void stockEntryAddsToStock() throws SQLException {
        ProductStore.addStock(5, 10);
        Product oil = find(5);
        assertEquals(13, oil.stock());
        assertFalse(oil.belowMin());
    }

    @Test
    void rejectsZeroOrNegativeStockEntry() throws SQLException {
        assertThrows(IllegalArgumentException.class, () -> ProductStore.addStock(5, 0));
        assertThrows(IllegalArgumentException.class, () -> ProductStore.addStock(5, -3));
        assertThrows(IllegalArgumentException.class, () -> ProductStore.addStock(99, 5));
        assertEquals(3, find(5).stock());
    }

    @Test
    void stockCannotPassIntLimit() throws SQLException {
        // Water has 100; 100 + MAX_VALUE used to be written and showed as negative.
        assertThrows(IllegalArgumentException.class, () -> ProductStore.addStock(1, Integer.MAX_VALUE));
        assertEquals(100, find(1).stock());

        ProductStore.addStock(1, Integer.MAX_VALUE - 100);
        assertEquals(Integer.MAX_VALUE, find(1).stock());
        assertThrows(IllegalArgumentException.class, () -> ProductStore.addStock(1, 1));
        assertEquals(Integer.MAX_VALUE, find(1).stock());
    }

    private static Product find(long id) throws SQLException {
        return ProductStore.all().stream().filter(p -> p.id() == id).findFirst().orElseThrow();
    }
}
