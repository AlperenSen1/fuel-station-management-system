package station.live;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.SQLException;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;

// Written by: Emre Ayberk Koçaslan
/** One pump's row on the live screen. */
public class PumpRow extends JPanel {
    private final Pump pump;
    private final JLabel messageLabel; // message line at the bottom of the screen

    private final JLabel nameLabel = new JLabel();
    private final JLabel statusLabel = new JLabel();
    private final JLabel plateLabel = new JLabel();
    private final JLabel fuelLabel = new JLabel();
    private final JLabel litersLabel = new JLabel();
    private final JLabel amountLabel = new JLabel();
    private final JProgressBar bar = new JProgressBar(0, 100);
    private final JButton cashButton = new JButton("Cash");
    private final JButton cardButton = new JButton("Card");

    public PumpRow(Pump pump, JLabel messageLabel) {
        this.pump = pump;
        this.messageLabel = messageLabel;

        nameLabel.setText("Pump " + pump.getNumber());
        nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD));
        statusLabel.setOpaque(true); // makes the background color visible
        statusLabel.setHorizontalAlignment(JLabel.CENTER);
        bar.setStringPainted(true);  // shows the percentage on the bar

        cashButton.addActionListener(e -> pay("CASH"));
        cardButton.addActionListener(e -> pay("CARD"));
        JPanel buttons = new JPanel(new GridLayout(1, 2, 4, 0));
        buttons.add(cashButton);
        buttons.add(cardButton);

        // The 6 middle columns have equal width
        JPanel middle = new JPanel(new GridLayout(1, 6, 8, 0));
        middle.add(statusLabel);
        middle.add(plateLabel);
        middle.add(fuelLabel);
        middle.add(litersLabel);
        middle.add(amountLabel);
        middle.add(bar);

        placeColumns(this, nameLabel, middle, buttons);
    }

    /** Column title row, laid out like the other rows so the columns line up. */
    public static JPanel createHeader() {
        String[] titles = {"Status", "Plate", "Fuel", "Liters", "Amount", "Progress"};
        JPanel middle = new JPanel(new GridLayout(1, 6, 8, 0));
        for (String title : titles) {
            middle.add(boldLabel(title));
        }
        JPanel header = new JPanel();
        placeColumns(header, boldLabel("Pump"), middle, boldLabel("Payment"));
        return header;
    }

    /**
     * Splits a row in three: pump name on the left, 6 equal columns, payment buttons on the right.
     * The buttons get a fixed, wider area so their text is not cut off
     * in a narrow window.
     */
    private static void placeColumns(JPanel row, JComponent left, JComponent middle, JComponent right) {
        left.setPreferredSize(new Dimension(70, 26));
        right.setPreferredSize(new Dimension(160, 26));
        row.setLayout(new BorderLayout(8, 0));
        row.add(left, BorderLayout.WEST);
        row.add(middle, BorderLayout.CENTER);
        row.add(right, BorderLayout.EAST);
    }

    private static JLabel boldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        return label;
    }

    /** Writes the pump's current values to the row. Called only on the Swing thread. */
    public void refresh() {
        PumpStatus status;
        boolean unpaid;
        String plate;
        String fuel;
        String mode;
        int target;
        int ml;
        int amountKurus;
        // Read everything at once so the pump thread cannot change it in between.
        synchronized (pump) {
            status = pump.getStatus();
            unpaid = pump.hasUnpaidSale();
            plate = pump.getPlate();
            fuel = pump.getFuel();
            mode = pump.getMode();
            target = pump.getTarget();
            ml = pump.getMl();
            amountKurus = pump.getAmountKurus();
        }

        statusLabel.setText(statusText(status));
        statusLabel.setBackground(statusColor(status));
        if (status == PumpStatus.FAULT) {
            statusLabel.setForeground(Color.WHITE);
        } else {
            statusLabel.setForeground(Color.BLACK);
        }

        // Show the running fill or the unpaid sale.
        // An unpaid sale stays visible even if the pump is offline or faulty.
        if (status == PumpStatus.FILLING || unpaid) {
            plateLabel.setText(plate);
            fuelLabel.setText(fuelName(fuel));
            litersLabel.setText(String.format("%.2f L", ml / 1000.0));
            amountLabel.setText(String.format("%.2f TL", amountKurus / 100.0));
        } else {
            plateLabel.setText("-");
            fuelLabel.setText("-");
            litersLabel.setText("-");
            amountLabel.setText("-");
        }

        int percent = percent(mode, target, ml, amountKurus);
        if (status == PumpStatus.FILLING && percent >= 0) {
            bar.setValue(percent);
            bar.setVisible(true);
        } else {
            bar.setVisible(false); // no bar while not filling
        }

        // Payment buttons work only when there is a sale to pay.
        cashButton.setEnabled(unpaid);
        cardButton.setEnabled(unpaid);
    }

    /** Cash or Card button pressed. */
    private void pay(String payment) {
        int amountKurus = pump.getAmountKurus();
        String name = "Pump " + pump.getNumber();
        try {
            if (pump.pay(payment)) {
                String type;
                if (payment.equals("CASH")) {
                    type = "in cash";
                } else {
                    type = "by card";
                }
                messageLabel.setForeground(Color.BLACK);
                messageLabel.setText(name + ": " + String.format("%.2f TL", amountKurus / 100.0) + " paid " + type + ".");
            } else {
                messageLabel.setForeground(Color.RED);
                messageLabel.setText(name + ": nothing to pay, this sale may already be paid.");
            }
        } catch (SQLException e) {
            messageLabel.setForeground(Color.RED);
            messageLabel.setText(name + ": the payment could not be saved, try again. (" + e.getMessage() + ")");
        }
        refresh();
    }

    /** Fill progress (0-100), or -1 without a target. */
    public static int percent(String mode, int target, int ml, int amountKurus) {
        if (target <= 0) {
            return -1;
        }
        int done;
        if (mode.equals("LITERS")) {
            done = ml;
        } else if (mode.equals("AMOUNT")) {
            done = amountKurus;
        } else {
            return -1;
        }
        int result = done * 100 / target;
        if (result > 100) {
            result = 100;
        }
        return result;
    }

    public static String statusText(PumpStatus status) {
        switch (status) {
            case IDLE:
                return "Idle";
            case FILLING:
                return "Filling";
            case WAITING_PAYMENT:
                return "Awaiting payment";
            case FAULT:
                return "Out of service";
            default:
                return "Offline";
        }
    }

    private static Color statusColor(PumpStatus status) {
        switch (status) {
            case IDLE:
                return new Color(200, 230, 200);  // light green
            case FILLING:
                return new Color(190, 215, 245);  // light blue
            case WAITING_PAYMENT:
                return new Color(255, 225, 150);  // yellow
            case FAULT:
                return new Color(200, 40, 40);    // red
            default:
                return new Color(220, 220, 220);  // gray
        }
    }

    private static String fuelName(String fuel) {
        switch (fuel) {
            case "GASOLINE95":
                return "Gasoline 95";
            case "DIESEL":
                return "Diesel";
            case "LPG":
                return "LPG";
            default:
                return fuel;
        }
    }
}
