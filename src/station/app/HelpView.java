// Written by: Alperen Sen
package station.app;

import javax.swing.*;

public class HelpView {
    private JPanel panel = new JPanel();

    public HelpView() {
        // A read-only text box with the user manual; 9 rows and 80 columns leave room for the longest line.
        JTextArea helpText = new JTextArea(
                "Pumps: watch the fills and take payment with Cash or Card.\n"
              + "Prices: type a new price and press Update.\n"
              + "Shop: add products to the basket, enter a plate to use the discount.\n"
              + "Plate: search a plate to see its liters and discount balance.\n"
              + "Tanks: enter a tanker delivery and press Save delivery.\n"
              + "Report: choose a day and press Show report.\n\n"
              + "Start a pump: run PumpApp with the pump number (1-6).", 9, 80);
        helpText.setEditable(false);
        panel.add(helpText);
    }

    public JPanel getPanel() {
        return panel;
    }
}
