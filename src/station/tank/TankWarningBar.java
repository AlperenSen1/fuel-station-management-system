package station.tank;

import java.sql.*;
import javax.swing.*;
import java.awt.Color;
import station.common.Db;

// Written by: Alperen Sen
public class TankWarningBar {
    // The bar shown at the top of the cashier window.
    private JPanel panel = new JPanel();
    private JLabel warningLabel = new JLabel();

    public TankWarningBar() {
        // Foreground is the text color.
        warningLabel.setForeground(Color.RED);
        panel.add(warningLabel);
        showWarning();
        // Check again every 2 seconds.
        new Timer(2000, e -> showWarning()).start();
    }

    public JPanel getPanel() {
        return panel;
    }

    // Lists every tank whose level is below its limit.
    private void showWarning() {
        String warning = "";
        String[] fuels = {"GASOLINE95", "DIESEL", "LPG"};
        try (Connection connection = Db.connect()) {
            Statement statement = connection.createStatement();
            for (String fuel : fuels) {
                ResultSet result = statement.executeQuery("SELECT limit_ml FROM tank WHERE fuel = '" + fuel + "'");
                int limit = result.getInt(1);
                result = statement.executeQuery("SELECT SUM(ml) FROM tank_delivery WHERE fuel = '" + fuel + "'");
                int delivered = result.getInt(1);
                result = statement.executeQuery("SELECT SUM(ml) FROM fuel_sale WHERE fuel = '" + fuel + "'");
                int sold = result.getInt(1);

                if (delivered - sold < limit) {
                    warning = warning + "LOW TANK: " + fuel + "   ";
                }
            }
        } catch (SQLException e) {
            warning = "Could not check the tanks.";
        }
        warningLabel.setText(warning);
    }
}
