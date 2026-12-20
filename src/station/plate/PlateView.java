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

/** Plaka sorgu: bu ayki litre, kullanılan indirim ve kalan market bakiyesi. */
public class PlateView extends JPanel {
    private static final Locale TURKISH = Locale.forLanguageTag("tr-TR");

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

        JButton queryButton = new JButton("Sorgula");
        queryButton.addActionListener(e -> query());
        plateField.addActionListener(e -> query());
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Plaka:"));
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
        addRow(result, 1, "Bu ay ödenmiş yakıt:", paidLabel);
        addRow(result, 2, "Ödeme bekleyen yakıt:", unpaidLabel);
        addRow(result, 3, "Kazanılan indirim:", earnedLabel);
        addRow(result, 4, "Kullanılan indirim:", usedLabel);
        addRow(result, 5, "Kalan bakiye:", balanceLabel);
        addRow(result, 6, "Sonraki 1000 TL için:", nextLabel);

        JLabel rule = new JLabel("Bir ayda ödenmiş her tam 100 L yakıt markette 1000 TL indirim kazandırır."
                + " Artan litre ay içinde birikir; yeni ayda bakiye sıfırdan başlar.");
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
                JOptionPane.showMessageDialog(this, "Plaka girin.");
                return;
            }
            b = Discount.of(plate);
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
            return;
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Veritabanı hatası: " + e.getMessage(), "Hata",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        plateField.setText(b.plate());
        String monthName = b.month().getMonth().getDisplayName(TextStyle.FULL, TURKISH);
        titleLabel.setText(b.plate() + " – " + monthName + " " + b.month().getYear());
        paidLabel.setText(liters(b.paidMl()));
        unpaidLabel.setText(b.unpaidMl() == 0 ? "yok" : liters(b.unpaidMl()) + " (ödenince sayılır)");
        earnedLabel.setText(Money.format(b.earnedKurus()));
        usedLabel.setText(Money.format(b.usedKurus()));
        balanceLabel.setText(Money.format(b.balanceKurus()));
        nextLabel.setText(litersUp(b.mlToNextStep()) + " daha");
    }

    /** Dolan litre: 37412 ml → "37,41 L". Aşağı yuvarlar; 99,999 L asla "100,00 L" görünmez. */
    static String liters(long ml) {
        return centiliters(ml / 10);
    }

    /** Gereken litre: 62588 ml → "62,59 L". Yukarı yuvarlar; 1 ml eksik asla "0,00 L" görünmez. */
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
