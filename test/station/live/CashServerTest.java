package station.live;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import station.common.Db;
import station.price.PriceDb;

// Written by: Emre Ayberk Koçaslan
class CashServerTest {
    private static final String UNLOCK = "{\"type\":\"UNLOCK\"}";

    @TempDir
    Path dir;

    CashServer server;

    @BeforeEach
    void setUp() throws Exception {
        System.setProperty("station.db", dir.resolve("test.db").toString());
        Db.init();
        server = new CashServer(0); // 0 = pick a free port
        server.start();
    }

    @AfterEach
    void tearDown() throws Exception {
        server.close();
        System.clearProperty("station.db");
    }

    @Test
    void helloUnlocksPumpWithoutUnpaidSale() throws Exception {
        FakePump p1 = new FakePump(server.getPort());
        p1.send("{\"type\":\"HELLO\",\"pump\":1}");

        assertEquals(UNLOCK, p1.read());
        waitForStatus(1, PumpStatus.IDLE);
        p1.close();
    }

    @Test
    void helloKeepsPumpLockedWhenSaleIsUnpaid() throws Exception {
        // Sample data: pump 2 has an unpaid sale, so no UNLOCK may arrive.
        FakePump p2 = new FakePump(server.getPort());
        p2.send("{\"type\":\"HELLO\",\"pump\":2}");
        waitForStatus(2, PumpStatus.WAITING_PAYMENT);
        assertEquals("06XYZ06", server.getPump(2).getPlate()); // the sale is shown on screen

        // The first line must be the price reply, not UNLOCK
        p2.send("{\"type\":\"PRICE_REQUEST\",\"pump\":2,\"fuel\":\"LPG\"}");
        assertEquals("{\"type\":\"PRICE\",\"fuel\":\"LPG\",\"priceKurus\":2500,\"availableMl\":10000000}", p2.read());
        p2.close();
    }

    @Test
    void priceRequestGetsPriceFromDatabase() throws Exception {
        FakePump p1 = helloPump(1);
        p1.send("{\"type\":\"PRICE_REQUEST\",\"pump\":1,\"fuel\":\"DIESEL\"}");

        assertEquals("{\"type\":\"PRICE\",\"fuel\":\"DIESEL\",\"priceKurus\":4600,\"availableMl\":9650000}", p1.read());
        p1.close();
    }

    @Test
    void fillingSavesUnpaidSale() throws Exception {
        FakePump p1 = helloPump(1);
        p1.send("{\"type\":\"START\",\"pump\":1,\"plate\":\"35ABC35\",\"fuel\":\"DIESEL\",\"priceKurus\":4600,\"mode\":\"LITERS\",\"target\":40000}");
        p1.send("{\"type\":\"PROGRESS\",\"pump\":1,\"ml\":500,\"amountKurus\":2300}");
        waitForStatus(1, PumpStatus.FILLING);
        waitForMl(1, 500);

        p1.send("{\"type\":\"DONE\",\"pump\":1,\"ml\":40000,\"amountKurus\":184000}");
        waitForStatus(1, PumpStatus.WAITING_PAYMENT);

        String sql = "SELECT ml, amount_kurus FROM fuel_sale WHERE plate='35ABC35' AND pump=1 AND payment IS NULL";
        assertEquals("40000 184000", row(sql));
        p1.close();
    }

    @Test
    void disconnectWhileFillingSavesLastProgress() throws Exception {
        FakePump p1 = helloPump(1);
        p1.send("{\"type\":\"START\",\"pump\":1,\"plate\":\"35ABC35\",\"fuel\":\"LPG\",\"priceKurus\":2500,\"mode\":\"LITERS\",\"target\":40000}");
        p1.send("{\"type\":\"PROGRESS\",\"pump\":1,\"ml\":1000,\"amountKurus\":2500}");
        waitForMl(1, 1000);

        p1.close();
        waitForStatus(1, PumpStatus.OFFLINE);

        String sql = "SELECT ml, amount_kurus FROM fuel_sale WHERE plate='35ABC35' AND payment IS NULL";
        assertEquals("1000 2500", row(sql));
    }

    @Test
    void badMessagesAreIgnored() throws Exception {
        FakePump p1 = new FakePump(server.getPort());
        p1.send("broken message {");
        p1.send("{\"type\":\"PROGRESS\",\"pump\":1,\"ml\":500,\"amountKurus\":2300}"); // before HELLO
        p1.send("{\"type\":\"HELLO\",\"pump\":9}"); // no such pump
        p1.send("{\"type\":\"HELLO\",\"pump\":1}");

        assertEquals(UNLOCK, p1.read()); // the server still works
        p1.send("{\"type\":\"START\",\"pump\":1,\"plate\":\"35ABC35\",\"fuel\":\"BENZIN\",\"priceKurus\":4500,\"mode\":\"LITERS\",\"target\":1000}");
        p1.send("{\"type\":\"PRICE_REQUEST\",\"pump\":1,\"fuel\":\"GASOLINE95\"}");
        assertEquals("{\"type\":\"PRICE\",\"fuel\":\"GASOLINE95\",\"priceKurus\":4500,\"availableMl\":9960000}", p1.read());
        assertEquals(PumpStatus.IDLE, server.getPump(1).getStatus()); // no fill started with a wrong fuel
        p1.close();
    }

    @Test
    void oneDisconnectDoesNotAffectOtherPumps() throws Exception {
        FakePump p1 = helloPump(1);
        FakePump p3 = helloPump(3);
        p3.send("{\"type\":\"START\",\"pump\":3,\"plate\":\"06DEF06\",\"fuel\":\"GASOLINE95\",\"priceKurus\":4500,\"mode\":\"AMOUNT\",\"target\":10000}");
        waitForStatus(3, PumpStatus.FILLING);

        p1.close();
        waitForStatus(1, PumpStatus.OFFLINE);

        assertEquals(PumpStatus.FILLING, server.getPump(3).getStatus());
        p3.send("{\"type\":\"PROGRESS\",\"pump\":3,\"ml\":200,\"amountKurus\":900}");
        waitForMl(3, 200);
        p3.close();
        waitForStatus(3, PumpStatus.OFFLINE); // let the lost fill be saved before the test closes
    }

    @Test
    void faultAndFixed() throws Exception {
        FakePump p1 = helloPump(1);
        p1.send("{\"type\":\"FAULT\",\"pump\":1}");
        waitForStatus(1, PumpStatus.FAULT);

        p1.send("{\"type\":\"FIXED\",\"pump\":1}");
        waitForStatus(1, PumpStatus.IDLE);
        p1.close();
    }

    @Test
    void paymentUnlocksPump() throws Exception {
        FakePump p1 = helloPump(1);
        finishFilling(p1, 1);

        assertTrue(server.getPump(1).pay("CASH"));
        assertEquals(UNLOCK, p1.read());
        assertEquals(PumpStatus.IDLE, server.getPump(1).getStatus());
        assertEquals("CASH", text("SELECT payment FROM fuel_sale WHERE plate='35ABC35'"));
        p1.close();
    }

    @Test
    void sameSaleCannotBePaidTwice() throws Exception {
        FakePump p1 = helloPump(1);
        finishFilling(p1, 1);

        assertTrue(server.getPump(1).pay("CASH"));
        assertFalse(server.getPump(1).pay("CARD"));
        assertEquals("CASH", text("SELECT payment FROM fuel_sale WHERE plate='35ABC35'"));
        p1.close();
    }

    @Test
    void offlinePumpCanBePaid() throws Exception {
        // Sample data: pump 2 is offline but has an unpaid sale, loaded when the server starts.
        Pump pump2 = server.getPump(2);
        assertEquals(PumpStatus.OFFLINE, pump2.getStatus());
        assertTrue(pump2.hasUnpaidSale());
        assertEquals("06XYZ06", pump2.getPlate());
        assertEquals(180000, pump2.getAmountKurus());

        assertTrue(pump2.pay("CARD"));
        assertEquals(PumpStatus.OFFLINE, pump2.getStatus());
        assertEquals("CARD", text("SELECT payment FROM fuel_sale WHERE plate='06XYZ06'"));

        // When it connects later it has nothing unpaid, so it is unlocked.
        FakePump p2 = helloPump(2);
        p2.close();
    }

    @Test
    void unpaidSaleComesBackAfterRestart() throws Exception {
        FakePump p1 = helloPump(1);
        finishFilling(p1, 1);
        p1.close();
        waitForStatus(1, PumpStatus.OFFLINE);

        // As if the cashier restarted: a new server on the same database
        server.close();
        server = new CashServer(0);
        server.start();

        Pump pump1 = server.getPump(1);
        assertTrue(pump1.hasUnpaidSale());
        assertEquals("35ABC35", pump1.getPlate());
        assertEquals(40000, pump1.getMl());
    }

    @Test
    void priceChangeDuringFillingKeepsOldPrice() throws Exception {
        FakePump p1 = helloPump(1);
        p1.send("{\"type\":\"START\",\"pump\":1,\"plate\":\"35ABC35\",\"fuel\":\"DIESEL\",\"priceKurus\":4600,\"mode\":\"LITERS\",\"target\":40000}");
        waitForStatus(1, PumpStatus.FILLING);

        PriceDb.setPrice("DIESEL", 5000); // price changes during the fill
        p1.send("{\"type\":\"DONE\",\"pump\":1,\"ml\":40000,\"amountKurus\":184000}");
        waitForStatus(1, PumpStatus.WAITING_PAYMENT);

        // The running fill is saved with the old price
        assertEquals("4600", text("SELECT price_kurus FROM fuel_sale WHERE plate='35ABC35'"));

        // A new fill gets the new price
        FakePump p3 = helloPump(3);
        p3.send("{\"type\":\"PRICE_REQUEST\",\"pump\":3,\"fuel\":\"DIESEL\"}");
        assertEquals("{\"type\":\"PRICE\",\"fuel\":\"DIESEL\",\"priceKurus\":5000,\"availableMl\":9610000}", p3.read());
        p1.close();
        p3.close();
    }

    // ---- helpers ----

    /** Fills 40 L and waits until payment is expected. */
    private void finishFilling(FakePump p, int number) throws InterruptedException {
        p.send("{\"type\":\"START\",\"pump\":" + number + ",\"plate\":\"35ABC35\",\"fuel\":\"DIESEL\",\"priceKurus\":4600,\"mode\":\"LITERS\",\"target\":40000}");
        p.send("{\"type\":\"DONE\",\"pump\":" + number + ",\"ml\":40000,\"amountKurus\":184000}");
        waitForStatus(number, PumpStatus.WAITING_PAYMENT);
    }

    /** First column of the first row. */
    private static String text(String sql) throws SQLException {
        try (Connection c = Db.connect();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery(sql)) {
            r.next();
            return r.getString(1);
        }
    }

    /** Connects a pump, sends HELLO and waits for UNLOCK. */
    private FakePump helloPump(int number) throws Exception {
        FakePump p = new FakePump(server.getPort());
        p.send("{\"type\":\"HELLO\",\"pump\":" + number + "}");
        assertEquals(UNLOCK, p.read());
        return p;
    }

    /** The server runs on another thread, so wait up to 2 s for the state. */
    private void waitForStatus(int number, PumpStatus expected) throws InterruptedException {
        for (int i = 0; i < 100 && server.getPump(number).getStatus() != expected; i++) {
            Thread.sleep(20);
        }
        assertEquals(expected, server.getPump(number).getStatus());
    }

    private void waitForMl(int number, int expected) throws InterruptedException {
        for (int i = 0; i < 100 && server.getPump(number).getMl() != expected; i++) {
            Thread.sleep(20);
        }
        assertEquals(expected, server.getPump(number).getMl());
    }

    /** First row as "column1 column2". */
    private static String row(String sql) throws SQLException {
        try (Connection c = Db.connect();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery(sql)) {
            r.next();
            return r.getLong(1) + " " + r.getLong(2);
        }
    }
}
