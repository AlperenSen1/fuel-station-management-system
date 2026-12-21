package station.plate;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.time.format.TextStyle;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import station.shop.Discount;
import station.shop.Money;
import station.shop.Plates;

// Written by: Melih Kabukçu
/** Plate query: this month's liters, used discount and remaining shop balance. */
public class PlateView extends JPanel {
    private static final Locale MONTH_LOCALE = Locale.ENGLISH;

    private final JTextField plateField = new JTextField(12);
    private final JLabel titleLabel = new JLabel(" ");
    private final JLabel paidLabel = new JLabel("-");
    private final JLabel unpaidLabel = new JLabel("-");
    private final JLabel earnedLabel = new JLabel("-");
    private final JLabel usedLabel = new JLabel("-");
    private final JLabel balanceLabel = new JLabel("-");
    private final JLabel nextLabel = new JLabel("-");

    public PlateView() {
        super(new BorderLayout());

        JButton queryButton = new JButton("Search");
        queryButton.addActionListener(e -> query());
        plateField.addActionListener(e -> query());
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Plate:"));
        top.add(plateField);
        top.add(queryButton);

        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, titleLabel.getFont().getSize2D() + 2));
        balanceLabel.setFont(balanceLabel.getFont().deriveFont(Font.BOLD, balanceLabel.getFont().getSize2D() + 4));

        JPanel result = new JPanel(new GridBagLayout());
        result.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.LINE_START;
        c.insets = new Insets(0, 0, 10, 0);
        result.add(titleLabel, c);
        addRow(result, 1, "Paid fuel this month:", paidLabel);
        addRow(result, 2, "Fuel awaiting payment:", unpaidLabel);
        addRow(result, 3, "Discount earned:", earnedLabel);
        addRow(result, 4, "Discount used:", usedLabel);
        addRow(result, 5, "Remaining balance:", balanceLabel);
        addRow(result, 6, "For the next 1000 TL:", nextLabel);

        JLabel rule = new JLabel("Every full 100 L of fuel paid in a month earns a 1000 TL shop discount."
                + " Extra liters add up within the month; a new month starts from zero.");
        rule.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT));
        left.add(result);
        JPanel center = new JPanel(new BorderLayout());
        center.add(left, BorderLayout.NORTH);

        add(top, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        add(rule, BorderLayout.SOUTH);
    }

    private void query() {
        Discount.Balance b;
        try {
            String plate = Plates.normalize(plateField.getText());
            if (plate == null) {
                JOptionPane.showMessageDialog(this, "Enter a plate.");
                return;
            }
            b = Discount.of(plate);
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            return;
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Database error: " + e.getMessage(), "Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        plateField.setText(b.plate());
        String monthName = b.month().getMonth().getDisplayName(TextStyle.FULL, MONTH_LOCALE);
        titleLabel.setText(b.plate() + " – " + monthName + " " + b.month().getYear());
        paidLabel.setText(liters(b.paidMl()));
        unpaidLabel.setText(b.unpaidMl() == 0 ? "none" : liters(b.unpaidMl()) + " (counts after payment)");
        earnedLabel.setText(Money.format(b.earnedKurus()));
        usedLabel.setText(Money.format(b.usedKurus()));
        balanceLabel.setText(Money.format(b.balanceKurus()));
        nextLabel.setText(litersUp(b.mlToNextStep()) + " more");
    }

    /** Liters filled: 37412 ml -> "37,41 L". Rounds down, so 99,999 L never shows as "100,00 L". */
    static String liters(long ml) {
        return centiliters(ml / 10);
    }

    /** Liters needed: 62588 ml -> "62,59 L". Rounds up, so 1 ml short never shows as "0,00 L". */
    static String litersUp(long ml) {
        return centiliters((ml + 9) / 10);
    }

    private static String centiliters(long cl) {
        return cl / 100 + "," + String.format(Locale.ROOT, "%02d", cl % 100) + " L";
    }

    private static void addRow(JPanel form, int row, String label, JLabel value) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(3, 0, 3, 12);
        c.anchor = GridBagConstraints.LINE_START;
        form.add(new JLabel(label), c);
        c.gridx = 1;
        form.add(value, c);
    }
}
