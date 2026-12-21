package station.tank;

import java.sql.*;
import javax.swing.*;
import station.common.Db;

// Written by: Alperen Sen
public class TankView {
    // The panel shown in the cashier tab.
    private JPanel panel = new JPanel();
    // A text box that lists the three tanks.
    private JTextArea levelList = new JTextArea(3, 30);
    // JComboBox is a drop-down list: choose which tank the tanker filled.
    private JComboBox<String> fuelBox = new JComboBox<>(new String[] {"GASOLINE95", "DIESEL", "LPG"});
    // Type how many liters arrived.
    private JTextField litersField = new JTextField(8);
    private JButton saveButton = new JButton("Save delivery");
    // Shows the result of the last save.
    private JLabel messageLabel = new JLabel();

    public TankView() {
        levelList.setEditable(false);
        panel.add(levelList);
        panel.add(fuelBox);
        panel.add(new JLabel("Liters:"));
        panel.add(litersField);
        panel.add(saveButton);
        panel.add(messageLabel);
        // Run saveDelivery when the button is clicked.
        saveButton.addActionListener(e -> saveDelivery());
        showLevels();
        // Refresh the list every 2 seconds.
        new Timer(2000, e -> showLevels()).start();
    }


    // Level = delivered fuel minus sold fuel.
    // Sold fuel comes from fuel_sale: the cashier adds a row there when the pump sends DONE.
    private void showLevels() {
        // COALESCE gives 0 when there are no rows, instead of NULL.
        String sql = "SELECT fuel,"
                + " (SELECT COALESCE(SUM(ml), 0) FROM tank_delivery WHERE fuel = tank.fuel)"
                + " - (SELECT COALESCE(SUM(ml), 0) FROM fuel_sale WHERE fuel = tank.fuel)"
                + " FROM tank";
        try (Connection connection = Db.connect()) {
            ResultSet result = connection.createStatement().executeQuery(sql);
            levelList.setText("");
            while (result.next()) {
                // Column 1 is the fuel name, column 2 the level in ml; / 1000.0 gives liters, \n ends the line.
                levelList.append(result.getString(1) + ": " + result.getInt(2) / 1000.0 + " L\n");
            }
        } catch (SQLException e) {
            levelList.setText("Could not read the tanks.");
        }
    }


    // Check the number, check the free space, save, refresh the list.
    private void saveDelivery() {
        String fuel = (String) fuelBox.getSelectedItem();
        String text = litersField.getText();

        // Only a positive whole number is accepted.
        if (!text.matches("[1-9][0-9]{0,5}")) {
            messageLabel.setText("Enter a positive whole number.");
            return;
        }
        int ml = Integer.parseInt(text) * 1000;

        try (Connection connection = Db.connect()) {
            Statement statement = connection.createStatement();

            // Three simple questions: capacity, delivered, sold.
            ResultSet result = statement.executeQuery("SELECT capacity_ml FROM tank WHERE fuel = '" + fuel + "'");
            int capacity = result.getInt(1);
            result = statement.executeQuery("SELECT SUM(ml) FROM tank_delivery WHERE fuel = '" + fuel + "'");
            int delivered = result.getInt(1); // getInt gives 0 when there are no rows
            result = statement.executeQuery("SELECT SUM(ml) FROM fuel_sale WHERE fuel = '" + fuel + "'");
            int sold = result.getInt(1);

            int freeSpace = capacity - (delivered - sold);
            if (ml > freeSpace) {
                messageLabel.setText("The tank cannot hold that much.");
                return;
            }

            // Save the delivery.
            statement.executeUpdate("INSERT INTO tank_delivery (fuel, ml) VALUES ('" + fuel + "', " + ml + ")");

            messageLabel.setText("Saved.");
            showLevels();
        } catch (SQLException e) {
            messageLabel.setText("Could not save.");
        }
    }

    public JPanel getPanel() {
        return panel;
    }
}
