// Written by: Alperen Sen
package station.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.io.File;
import java.sql.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DbTest {

    // Runs before the test: create a clean test database.
    @BeforeEach
    void prepareCleanDatabase() throws Exception {
        new File("test.db").delete();
        System.setProperty("testFile", "test.db");
        Db.init();
    }

    // The sample data has 5 products.
    @Test
    void sampleProductsAreLoaded() throws Exception {
        try (Connection connection = Db.connect()) {
            Statement statement = connection.createStatement();
            ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM product");
            assertEquals(5, result.getInt(1));
        }
    }
}
