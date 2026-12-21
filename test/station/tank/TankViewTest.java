// Written by: Alperen Sen
package station.tank;

import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.File;
import javax.swing.JTextArea;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import station.common.Db;

class TankViewTest {

    // Runs before every test: start with a clean test database, not the real one.
    @BeforeEach
    void prepareCleanDatabase() throws Exception {
        new File("test.db").delete();
        System.setProperty("testFile", "test.db");
        Db.init();
    }

    @Test
    void screenShowsDieselLevel() {
        // The first part of the panel is the list of tanks.
        TankView view = new TankView();
        JTextArea levelList = (JTextArea) view.getPanel().getComponent(0);

        // Sample data: 10000 L delivered, 350 L sold.
        assertTrue(levelList.getText().contains("DIESEL: 9650.0 L"));
    }
}
