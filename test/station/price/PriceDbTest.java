package station.price;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.sql.SQLException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import station.common.Db;

// Written by: Emre Ayberk Koçaslan
class PriceDbTest {
    @TempDir
    Path dir;

    @BeforeEach
    void setUp() throws Exception {
        System.setProperty("station.db", dir.resolve("test.db").toString());
        Db.init();
    }

    @AfterEach
    void tearDown() {
        System.clearProperty("station.db");
    }

    @Test
    void seedPricesAreRead() throws Exception {
        assertEquals(4500, PriceDb.getPrice("GASOLINE95"));
        assertEquals(4600, PriceDb.getPrice("DIESEL"));
        assertEquals(2500, PriceDb.getPrice("LPG"));
    }

    @Test
    void priceIsUpdated() throws Exception {
        PriceDb.setPrice("DIESEL", 5000);
        assertEquals(5000, PriceDb.getPrice("DIESEL"));
        assertEquals(4500, PriceDb.getPrice("GASOLINE95")); // the others do not change
    }

    @Test
    void unknownFuelGivesError() {
        assertThrows(SQLException.class, () -> PriceDb.getPrice("BENZIN"));
        assertThrows(SQLException.class, () -> PriceDb.setPrice("BENZIN", 5000));
    }
}
