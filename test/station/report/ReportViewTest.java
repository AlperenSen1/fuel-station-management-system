// Written by: Alperen Sen
package station.report;

import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.File;
import javax.swing.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import station.common.Db;

class ReportViewTest {

    // Runs before every test: start with a clean test database, not the real one.
    @BeforeEach
    void prepareCleanDatabase() throws Exception {
        new File("test.db").delete();
        System.setProperty("testFile", "test.db");
        Db.init();
    }

    @Test
    void todaysReportShowsSoldDiesel() {
        ReportView view = new ReportView();
        JButton showButton = (JButton) view.getPanel().getComponent(2);
        JTextArea reportArea = (JTextArea) view.getPanel().getComponent(3);

        // doClick presses the button from code, as if the user clicked it.
        showButton.doClick();

        // Sample data: 250 L of diesel sold today.
        assertTrue(reportArea.getText().contains("DIESEL sold: 250.0 L"));
    }
}
