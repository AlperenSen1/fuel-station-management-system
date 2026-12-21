package station.report;

import java.sql.*;
import java.time.LocalDate;
import javax.swing.*;
import station.common.Db;

// Written by: Alperen Sen
public class ReportView {
    private JPanel panel = new JPanel();
    // The day to report, filled with today; 10 is the box width (2026-12-22 has 10 characters).
    private JTextField dayField = new JTextField(LocalDate.now().toString(), 10);
    private JButton showButton = new JButton("Show report");
    // 20 rows high, 50 characters wide.
    private JTextArea reportArea = new JTextArea(20, 50);

    public ReportView() {
        reportArea.setEditable(false);
        panel.add(new JLabel("Day (YYYY-MM-DD):"));
        panel.add(dayField);
        panel.add(showButton);
        panel.add(reportArea);
        showButton.addActionListener(e -> showReport());
    }

    public JPanel getPanel() {
        return panel;
    }

    // Writes the report of the chosen day: liters, revenue, discount, stock and tanks.
    private void showReport() {
        String day = dayField.getText();
        reportArea.setText("Report for " + day + "\n\n");

        try (Connection connection = Db.connect()) {
            Statement statement = connection.createStatement();

            // Liters sold per fuel: every sale counts.
            String[] fuels = {"GASOLINE95", "DIESEL", "LPG"};
            for (String fuel : fuels) {
                ResultSet result = statement.executeQuery("SELECT SUM(ml) FROM fuel_sale"
                        + " WHERE fuel = '" + fuel + "' AND date(created_at) = '" + day + "'");
                reportArea.append(fuel + " sold: " + result.getInt(1) / 1000.0 + " L\n");
            }

            // Fuel revenue: only paid sales count.
            String[] payments = {"CASH", "CARD"};
            for (String payment : payments) {
                ResultSet result = statement.executeQuery("SELECT SUM(amount_kurus) FROM fuel_sale"
                        + " WHERE payment = '" + payment + "' AND date(created_at) = '" + day + "'");
                reportArea.append("Fuel revenue " + payment + ": " + result.getInt(1) / 100.0 + " TL\n");
            }

            // Shop revenue = total minus discount.
            ResultSet shop = statement.executeQuery("SELECT SUM(total_kurus), SUM(discount_kurus)"
                    + " FROM shop_sale WHERE date(created_at) = '" + day + "'");
            int total = shop.getInt(1);
            int discount = shop.getInt(2);

            reportArea.append("Shop revenue: " + (total - discount) / 100.0 + " TL (discount subtracted)\n");
            reportArea.append("Discount used: " + discount / 100.0 + " TL\n");

            // Products left in the shop (current stock).
            ResultSet product = statement.executeQuery("SELECT name, stock FROM product");
            while (product.next()) {
                reportArea.append(product.getString(1) + " in stock: " + product.getInt(2) + "\n");
            }

            // Tanks: received and sold on that day, left at the end of that day.
            for (String fuel : fuels) {
                ResultSet result = statement.executeQuery("SELECT SUM(ml) FROM tank_delivery"
                        + " WHERE fuel = '" + fuel + "' AND date(created_at) = '" + day + "'");
                int received = result.getInt(1); // delivered on that day only
                result = statement.executeQuery("SELECT SUM(ml) FROM fuel_sale"
                        + " WHERE fuel = '" + fuel + "' AND date(created_at) = '" + day + "'");
                int sold = result.getInt(1); // sold on that day only
                // Everything up to that day, because fuel stays in the tank from earlier days.
                result = statement.executeQuery("SELECT SUM(ml) FROM tank_delivery"
                        + " WHERE fuel = '" + fuel + "' AND date(created_at) <= '" + day + "'");
                int allReceived = result.getInt(1); // delivered from the first day up to that day
                result = statement.executeQuery("SELECT SUM(ml) FROM fuel_sale"
                        + " WHERE fuel = '" + fuel + "' AND date(created_at) <= '" + day + "'");
                int allSold = result.getInt(1); // sold from the first day up to that day

                reportArea.append(fuel + " tank: received " + received / 1000.0 + " L, sold " + sold / 1000.0
                        + " L, left " + (allReceived - allSold) / 1000.0 + " L\n");
            }
        } catch (SQLException e) {
            reportArea.setText("Could not read the report.");
        }
    }
}
