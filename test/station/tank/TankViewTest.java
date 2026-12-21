package station.tank;

import static org.junit.jupiter.api.Assertions.assertTrue;
import java.nio.file.Path;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import station.common.Db;

// Written by: Alperen Sen
class TankViewTest {
    // A temporary folder, so the real database is not touched.
    @TempDir
    Path folder;

    // 1000 L of diesel raises the level from 9650 L to 10650 L.
    @Test
    void savedDeliveryRaisesTheLevel() throws Exception {
        // Use a database file inside the temporary folder.
        System.setProperty("station.db", folder.resolve("test.db").toString());
        // Create the tables and the sample data.
        Db.init();

        // Build the tank screen without opening a window.
        JPanel panel = new TankView().getPanel();

        // getComponent gives the parts in the order they were added to the panel.
        JTextArea levelList = (JTextArea) panel.getComponent(0); // list of tank levels
        JComboBox<?> fuelBox = (JComboBox<?>) panel.getComponent(1); // fuel drop-down list
        // Component 2 is the "Liters:" label.
        JTextField litersField = (JTextField) panel.getComponent(3); // liters box
        JButton saveButton = (JButton) panel.getComponent(4); // save button

        // Fill the form like a user would.
        fuelBox.setSelectedItem("DIESEL");
        litersField.setText("1000");
        // Press the button.
        saveButton.doClick();

        // The list must now show the new diesel level.
        assertTrue(levelList.getText().contains("DIESEL: 10650.0 L"));
    }
}
