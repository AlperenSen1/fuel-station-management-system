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

/** Fiyatlar sekmesi: 3 yakıtın fiyatını gösterir ve günceller. */
public class PriceView extends JPanel {
    private static final String[] FUELS = {"GASOLINE95", "DIESEL", "LPG"};
    private static final String[] NAMES = {"Benzin 95", "Motorin", "LPG"};

    private final JLabel[] currentLabels = new JLabel[3];
    private final JTextField[] newFields = new JTextField[3];
    private final JLabel messageLabel = new JLabel(" ");

    public PriceView() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel grid = new JPanel(new GridLayout(4, 4, 12, 8));
        grid.add(boldLabel("Yakıt"));
        grid.add(boldLabel("Güncel fiyat"));
        grid.add(boldLabel("Yeni fiyat (TL/L)"));
        grid.add(new JLabel(""));
        for (int i = 0; i < 3; i++) {
            final int index = i;
            currentLabels[i] = new JLabel("-");
            newFields[i] = new JTextField(8);
            JButton saveButton = new JButton("Güncelle");
            saveButton.addActionListener(e -> save(index));
            newFields[i].addActionListener(e -> save(index)); // Enter'a basınca da kaydetsin

            grid.add(new JLabel(NAMES[i]));
            grid.add(currentLabels[i]);
            grid.add(newFields[i]);
            grid.add(saveButton);
        }

        // Form ekranın tamamına yayılmasın, solda kendi boyutunda dursun.
        JPanel formWrapper = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        formWrapper.add(grid);

        // Mesaj formun hemen altında görünsün.
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.add(formWrapper, BorderLayout.NORTH);
        top.add(messageLabel, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        loadPrices();
    }

    /** Güncel fiyatları veritabanından okuyup ekrana yazar. */
    private void loadPrices() {
        try {
            for (int i = 0; i < 3; i++) {
                int priceKurus = PriceDb.getPrice(FUELS[i]);
                currentLabels[i].setText(String.format("%.2f TL/L", priceKurus / 100.0));
            }
        } catch (SQLException e) {
            showMessage("Fiyatlar okunamadı: " + e.getMessage(), true);
        }
    }

    /** "Güncelle" butonuna basıldı. */
    private void save(int index) {
        String text = newFields[index].getText();
        int priceKurus = parseKurus(text);
        if (priceKurus <= 0) {
            showMessage(NAMES[index] + ": geçersiz fiyat \"" + text + "\". Örnek: 45,50", true);
            return;
        }
        try {
            PriceDb.setPrice(FUELS[index], priceKurus);
        } catch (SQLException e) {
            showMessage(NAMES[index] + " fiyatı kaydedilemedi, tekrar deneyin. (" + e.getMessage() + ")", true);
            return;
        }
        newFields[index].setText("");
        loadPrices();
        showMessage(NAMES[index] + " fiyatı " + String.format("%.2f TL", priceKurus / 100.0)
                + " oldu. Süren dolumlar eski fiyatla biter.", false);
    }

    /**
     * Kullanıcının yazdığı TL tutarını kuruşa çevirir: "45,50" veya "45.5" -> 4550.
     * Geçersizse (boş, harf, negatif, 0, 2'den fazla küsurat, çok büyük) -1 döner.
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
