package station.price;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.SQLException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

// Written by: Emre Ayberk Koçaslan
/** Prices tab: shows and updates the 3 fuel prices. */
public class PriceView extends JPanel {
    private static final String[] FUELS = {"GASOLINE95", "DIESEL", "LPG"};
    private static final String[] NAMES = {"Gasoline 95", "Diesel", "LPG"};

    private final JLabel[] currentLabels = new JLabel[3];
    private final JTextField[] newFields = new JTextField[3];
    private final JLabel messageLabel = new JLabel(" ");

    public PriceView() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel grid = new JPanel(new GridLayout(4, 4, 12, 8));
        grid.add(boldLabel("Fuel"));
        grid.add(boldLabel("Current price"));
        grid.add(boldLabel("New price (TL/L)"));
        grid.add(new JLabel(""));
        for (int i = 0; i < 3; i++) {
            final int index = i;
            currentLabels[i] = new JLabel("-");
            newFields[i] = new JTextField(8);
            JButton saveButton = new JButton("Update");
            saveButton.addActionListener(e -> save(index));
            newFields[i].addActionListener(e -> save(index)); // Enter also saves

            grid.add(new JLabel(NAMES[i]));
            grid.add(currentLabels[i]);
            grid.add(newFields[i]);
            grid.add(saveButton);
        }

        // Keep the form at its own size on the left.
        JPanel formWrapper = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        formWrapper.add(grid);

        // Show the message right below the form.
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.add(formWrapper, BorderLayout.NORTH);
        top.add(messageLabel, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        loadPrices();
    }

    /** Reads the current prices and shows them. */
    private void loadPrices() {
        try {
            for (int i = 0; i < 3; i++) {
                int priceKurus = PriceDb.getPrice(FUELS[i]);
                currentLabels[i].setText(String.format("%.2f TL/L", priceKurus / 100.0));
            }
        } catch (SQLException e) {
            showMessage("Could not read the prices: " + e.getMessage(), true);
        }
    }

    /** "Update" button pressed. */
    private void save(int index) {
        String text = newFields[index].getText();
        int priceKurus = parseKurus(text);
        if (priceKurus <= 0) {
            showMessage(NAMES[index] + ": invalid price \"" + text + "\". Example: 45,50", true);
            return;
        }
        try {
            PriceDb.setPrice(FUELS[index], priceKurus);
        } catch (SQLException e) {
            showMessage(NAMES[index] + " price could not be saved, try again. (" + e.getMessage() + ")", true);
            return;
        }
        newFields[index].setText("");
        loadPrices();
        showMessage(NAMES[index] + " price is now " + String.format("%.2f TL", priceKurus / 100.0)
                + ". Running fills finish with the old price.", false);
    }

    /**
     * Converts the typed TL value to kurus: "45,50" or "45.5" -> 4550.
     * Returns -1 if invalid (empty, letters, negative, 0, more than 2 decimals, too large).
     */
    public static int parseKurus(String text) {
        text = text.trim().replace(',', '.');
        if (!text.matches("\\d+(\\.\\d{1,2})?")) {
            return -1;
        }
        double tl = Double.parseDouble(text);
        if (tl <= 0 || tl > 10000) {
            return -1;
        }
        return (int) Math.round(tl * 100);
    }

    private void showMessage(String text, boolean isError) {
        if (isError) {
            messageLabel.setForeground(Color.RED);
        } else {
            messageLabel.setForeground(Color.BLACK);
        }
        messageLabel.setText(text);
    }

    private static JLabel boldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        return label;
    }
}
