package station.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.SQLException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// Written by: Melih Kabukçu
class CheckoutTest {
    // Sample products: 1 water 10 TL (100), 2 cola 45 TL (40), 3 chocolate 25 TL (60),
    // 4 washer fluid 120 TL (25), 5 motor oil 450 TL (3). 34ABC123 has a 2000 TL balance.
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
    void saleWithoutPlate() throws SQLException {
        Cart cart = new Cart();
        cart.add(product(1), 2);
        cart.add(product(2), 1);

        Checkout.Receipt r = Checkout.complete(cart, "  ", Payment.CASH, 0);

        assertEquals(6500, r.totalKurus());
        assertEquals(0, r.discountKurus());
        assertEquals(6500, r.paidKurus());
        assertEquals(Payment.CASH, r.payment());
        assertEquals(1, TestDb.number("SELECT COUNT(*) FROM shop_sale WHERE id=" + r.saleId()
                + " AND plate IS NULL AND total_kurus=6500 AND discount_kurus=0 AND payment='CASH'"));
        assertEquals(1, TestDb.number("SELECT COUNT(*) FROM shop_sale_item WHERE sale_id=" + r.saleId()
                + " AND product_id=1 AND qty=2 AND price_kurus=1000"));
        assertEquals(1, TestDb.number("SELECT COUNT(*) FROM shop_sale_item WHERE sale_id=" + r.saleId()
                + " AND product_id=2 AND qty=1 AND price_kurus=4500"));
        assertEquals(98, stock(1));
        assertEquals(39, stock(2));
    }

    @Test
    void discountCoversWholeCart() throws SQLException {
        Cart cart = new Cart();
        cart.add(product(1), 2);
        cart.add(product(2), 1);

        Checkout.Receipt r = Checkout.complete(cart, " 34abc123 ", Payment.CARD, 6500);

        assertEquals("34ABC123", r.plate());
        assertEquals(6500, r.discountKurus());
        assertEquals(0, r.paidKurus());
        assertNull(r.payment());
        assertEquals(1, TestDb.number("SELECT COUNT(*) FROM shop_sale WHERE id=" + r.saleId()
                + " AND plate='34ABC123' AND discount_kurus=6500 AND payment IS NULL"));
        assertEquals(200_000 - 6500, Discount.of("34ABC123").balanceKurus());
    }

    @Test
    void discountCoversPartOfCart() throws SQLException {
        Cart cart = new Cart();
        cart.add(product(5), 3);   // 1350 TL
        cart.add(product(4), 6);   //  720 TL

        Checkout.Receipt r = Checkout.complete(cart, "34ABC123", Payment.CARD, 200_000);

        assertEquals(207_000, r.totalKurus());
        assertEquals(200_000, r.discountKurus());
        assertEquals(7_000, r.paidKurus());
        assertEquals(Payment.CARD, r.payment());
        assertEquals(0, Discount.of("34ABC123").balanceKurus());
        assertEquals(0, stock(5));
        assertEquals(19, stock(4));
    }

    @Test
    void plateWithoutBalanceIsRecordedWithoutDiscount() throws SQLException {
        Cart cart = new Cart();
        cart.add(product(3), 1);

        Checkout.Receipt r = Checkout.complete(cart, "06XYZ06", Payment.CASH, 0);

        assertEquals(0, r.discountKurus());
        assertEquals(1, TestDb.number("SELECT COUNT(*) FROM shop_sale WHERE id=" + r.saleId()
                + " AND plate='06XYZ06' AND discount_kurus=0 AND payment='CASH'"));
    }

    @Test
    void insufficientStockCreatesNoRecords() throws SQLException {
        Cart cart = new Cart();
        cart.add(product(1), 2);
        // The basket was filled from an old list: it showed 10 but the database has 3.
        cart.add(new Product(5, "Motor Oil 1 L", 45000, 10, 5), 4);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Checkout.complete(cart, "34ABC123", Payment.CASH, 182_000));
        assertTrue(e.getMessage().startsWith("Not enough stock of Motor Oil 1 L"), e.getMessage());
        assertNothingChanged();
    }

    @Test
    void missingPaymentCreatesNoRecords() throws SQLException {
        Cart cart = new Cart();
        cart.add(product(1), 2);
        assertThrows(IllegalArgumentException.class, () -> Checkout.complete(cart, "", null, 0));

        // The balance covers part of the basket; the rest still needs a payment type.
        Cart big = new Cart();
        big.add(product(5), 3);
        big.add(product(4), 6);
        assertThrows(IllegalArgumentException.class, () -> Checkout.complete(big, "34ABC123", null, 200_000));
        assertNothingChanged();
    }

    @Test
    void emptyCartOrInvalidPlateCreatesNoRecords() throws SQLException {
        assertThrows(IllegalArgumentException.class, () -> Checkout.complete(new Cart(), "", Payment.CASH, 0));
        Cart cart = new Cart();
        cart.add(product(1), 2);
        assertThrows(IllegalArgumentException.class, () -> Checkout.complete(cart, "34-ABC", Payment.CASH, 0));
        assertNothingChanged();
    }

    @Test
    void balanceGrewSinceShownCreatesNoRecords() throws SQLException {
        // The cashier saw 0 TL discount for 06XYZ06; meanwhile 100 L were paid at the pump.
        TestDb.exec("INSERT INTO fuel_sale (pump, plate, fuel, ml, price_kurus, amount_kurus, payment)"
                + " VALUES (5, '06XYZ06', 'DIESEL', 100000, 4600, 460000, 'CARD')");
        Cart cart = new Cart();
        cart.add(product(3), 1);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Checkout.complete(cart, "06XYZ06", Payment.CASH, 0));
        assertTrue(e.getMessage().startsWith("The discount balance changed"), e.getMessage());
        assertNothingChanged();
        assertEquals(100_000, Discount.of("06XYZ06").balanceKurus());
    }

    @Test
    void balanceShrankSinceShownCreatesNoRecords() throws SQLException {
        Cart cart = new Cart();
        cart.add(product(1), 2);
        // The cashier saw 20 TL; meanwhile the whole balance was used in another sale.
        TestDb.exec("INSERT INTO shop_sale (plate, total_kurus, discount_kurus) VALUES ('34ABC123', 200000, 200000)");

        assertThrows(IllegalArgumentException.class, () -> Checkout.complete(cart, "34ABC123", Payment.CARD, 2000));
        assertEquals(2, TestDb.number("SELECT COUNT(*) FROM shop_sale"));
        assertEquals(2, TestDb.number("SELECT COUNT(*) FROM shop_sale_item"));
        assertEquals(100, stock(1));
    }

    private static void assertNothingChanged() throws SQLException {
        assertEquals(1, TestDb.number("SELECT COUNT(*) FROM shop_sale"));
        assertEquals(2, TestDb.number("SELECT COUNT(*) FROM shop_sale_item"));
        assertEquals(100, stock(1));
        assertEquals(40, stock(2));
        assertEquals(25, stock(4));
        assertEquals(3, stock(5));
        assertEquals(200_000, Discount.of("34ABC123").balanceKurus());
    }

    private static Product product(long id) throws SQLException {
        return ProductStore.all().stream().filter(p -> p.id() == id).findFirst().orElseThrow();
    }

    private static long stock(long id) throws SQLException {
        return TestDb.number("SELECT stock FROM product WHERE id=" + id);
    }
}
