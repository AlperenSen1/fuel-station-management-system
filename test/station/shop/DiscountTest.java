package station.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.YearMonth;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import station.common.Db;

// Written by: Melih Kabukcu
class DiscountTest {
    private static final String LAST_MONTH = "datetime('now','localtime','start of month','-1 day')";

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
    void seedPlateHas2000Tl() throws SQLException {
        Discount.Balance b = Discount.of("34ABC123");
        assertEquals(250_000, b.paidMl());
        assertEquals(200_000, b.earnedKurus());
        assertEquals(0, b.usedKurus());
        assertEquals(200_000, b.balanceKurus());
        assertEquals(50_000, b.mlToNextStep());
    }

    @Test
    void fiftyMoreLitresPaidAdds1000Tl() throws SQLException {
        fuelSale("34ABC123", 50_000, "'CARD'");
        assertEquals(300_000, Discount.of("34ABC123").balanceKurus());
    }

    @Test
    void lastMonthDoesNotCount() throws SQLException {
        // A discount used last month does not reduce this month's balance.
        TestDb.exec("INSERT INTO shop_sale (plate, total_kurus, discount_kurus, created_at)"
                + " VALUES ('34ABC123', 100000, 100000, " + LAST_MONTH + ")");

        assertEquals(250_000, Discount.of("34ABC123").paidMl());
        assertEquals(200_000, Discount.of("34ABC123").balanceKurus());

        try (Connection c = Db.connect()) {
            Discount.Balance last = Discount.of(c, "34ABC123", YearMonth.now().minusMonths(1));
            assertEquals(100_000, last.paidMl());
            assertEquals(100_000, last.usedKurus());
            assertEquals(0, last.balanceKurus());
        }
    }

    @Test
    void unpaidSaleDoesNotCount() throws SQLException {
        fuelSale("34ABC123", 100_000, "NULL");
        Discount.Balance b = Discount.of("34ABC123");
        assertEquals(250_000, b.paidMl());
        assertEquals(100_000, b.unpaidMl());
        assertEquals(200_000, b.balanceKurus());

        Discount.Balance pending = Discount.of("06XYZ06");
        assertEquals(40_000, pending.unpaidMl());
        assertEquals(0, pending.balanceKurus());
    }

    @Test
    void leftoverLitresAccumulateWithinMonth() throws SQLException {
        fuelSale("35AA35", 60_000, "'CASH'");
        assertEquals(0, Discount.of("35AA35").balanceKurus());
        fuelSale("35AA35", 40_000, "'CARD'");
        assertEquals(100_000, Discount.of("35AA35").balanceKurus());
    }

    @Test
    void usedDiscountReducesBalance() throws SQLException {
        TestDb.exec("INSERT INTO shop_sale (plate, total_kurus, discount_kurus)"
                + " VALUES ('34ABC123', 150000, 150000)");
        assertEquals(50_000, Discount.of("34ABC123").balanceKurus());

        fuelSale("34ABC123", 50_000, "'CASH'");
        assertEquals(150_000, Discount.of("34ABC123").balanceKurus());
    }

    @Test
    void onlyWhole100LitresEarn() {
        assertEquals(0, Discount.earned(99_999));
        assertEquals(100_000, Discount.earned(100_000));
        assertEquals(100_000, Discount.earned(199_999));
        assertEquals(200_000, Discount.earned(250_000));
    }

    private static void fuelSale(String plate, long ml, String payment) throws SQLException {
        TestDb.exec("INSERT INTO fuel_sale (pump, plate, fuel, ml, price_kurus, amount_kurus, payment)"
                + " VALUES (1, '" + plate + "', 'DIESEL', " + ml + ", 4600, " + ml * 4600 / 1000 + ", " + payment + ")");
    }
}
