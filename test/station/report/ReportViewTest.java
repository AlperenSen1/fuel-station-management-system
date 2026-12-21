package station.report;

import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Path;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import station.common.Db;

// Written by: Alperen Sen
class ReportViewTest {
    // A temporary folder, so the real database is not touched.
    @TempDir
    Path folder;

    // The sample data has 250 L of diesel sold today.
    @Test
    void todaysReportShowsSoldDiesel() throws Exception {
        // Use a database file inside the temporary folder.
        System.setProperty("station.db", folder.resolve("test.db").toString());
        // Create the tables and the sample data.
        Db.init();

        // Build the report screen without opening a window.
        JPanel panel = new ReportView().getPanel();
        // Components 0 and 1 are the "Day" label and the day box.
        JButton showButton = (JButton) panel.getComponent(2); // "Show report" button
        JTextArea reportArea = (JTextArea) panel.getComponent(3); // the report text

        // The day box already holds today, so just press the button.
        showButton.doClick();

        // The report must list the diesel sold today.
        assertTrue(reportArea.getText().contains("DIESEL sold: 250.0 L"));
    }
}
