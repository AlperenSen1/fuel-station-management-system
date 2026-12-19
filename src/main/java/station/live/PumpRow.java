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

/** Canlı ekranda bir pompanın satırı. */
public class PumpRow extends JPanel {
    private final Pump pump;
    private final JLabel messageLabel; // ekranın altındaki mesaj satırı

    private final JLabel nameLabel = new JLabel();
    private final JLabel statusLabel = new JLabel();
    private final JLabel plateLabel = new JLabel();
    private final JLabel fuelLabel = new JLabel();
    private final JLabel litersLabel = new JLabel();
    private final JLabel amountLabel = new JLabel();
    private final JProgressBar bar = new JProgressBar(0, 100);
    private final JButton cashButton = new JButton("Nakit");
    private final JButton cardButton = new JButton("Kart");

    public PumpRow(Pump pump, JLabel messageLabel) {
        this.pump = pump;
        this.messageLabel = messageLabel;

        nameLabel.setText("Pompa " + pump.getNumber());
        nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD));
        statusLabel.setOpaque(true); // arka plan rengi görünsün
        statusLabel.setHorizontalAlignment(JLabel.CENTER);
        bar.setStringPainted(true);  // çubuğun üstünde yüzde yazsın

        cashButton.addActionListener(e -> pay("CASH"));
        cardButton.addActionListener(e -> pay("CARD"));
        JPanel buttons = new JPanel(new GridLayout(1, 2, 4, 0));
        buttons.add(cashButton);
        buttons.add(cardButton);

        // Ortadaki 6 sütun eşit genişlikte
        JPanel middle = new JPanel(new GridLayout(1, 6, 8, 0));
        middle.add(statusLabel);
        middle.add(plateLabel);
        middle.add(fuelLabel);
        middle.add(litersLabel);
        middle.add(amountLabel);
        middle.add(bar);

        placeColumns(this, nameLabel, middle, buttons);
    }

    /** Sütun başlıklarının satırı. Satırlarla aynı düzende kurulur ki sütunlar hizalı olsun. */
    public static JPanel createHeader() {
        String[] titles = {"Durum", "Plaka", "Yakıt", "Litre", "Tutar", "İlerleme"};
        JPanel middle = new JPanel(new GridLayout(1, 6, 8, 0));
        for (String title : titles) {
            middle.add(boldLabel(title));
        }
        JPanel header = new JPanel();
        placeColumns(header, boldLabel("Pompa"), middle, boldLabel("Ödeme"));
        return header;
    }

    /**
     * Satırı üçe böler: solda dar pompa adı, ortada 6 eşit sütun, sağda ödeme butonları.
     * GridLayout bütün sütunlara eşit yer verdiği için dar pencerede "Nakit" yazısı
     * kesiliyordu; butonlara sabit, daha geniş bir yer ayırıyoruz.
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

    /** Pompanın güncel bilgilerini satıra yazar. Sadece Swing thread'inden çağrılır. */
    public void refresh() {
        PumpStatus status;
        boolean unpaid;
        String plate;
        String fuel;
        String mode;
        int target;
        int ml;
        int amountKurus;
        // Pompa thread'i araya girip değeri değiştirmesin diye hepsini tek seferde oku.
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

        // Süren dolum veya ödenmemiş satış varsa bilgileri göster.
        // Pompa çevrimdışı ya da arızalı olsa bile ödenmemiş satış görünür.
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
            bar.setVisible(false); // full modda ve dolum yokken çubuk yok
        }

        // Ödeme butonları sadece ödenecek satış varken basılabilir.
        cashButton.setEnabled(unpaid);
        cardButton.setEnabled(unpaid);
    }

    /** Nakit veya Kart butonuna basıldı. */
    private void pay(String payment) {
        int amountKurus = pump.getAmountKurus();
        String name = "Pompa " + pump.getNumber();
        try {
            if (pump.pay(payment)) {
                String type;
                if (payment.equals("CASH")) {
                    type = "nakit";
                } else {
                    type = "kart ile";
                }
                messageLabel.setForeground(Color.BLACK);
                messageLabel.setText(name + ": " + String.format("%.2f TL", amountKurus / 100.0) + " " + type + " ödendi.");
            } else {
                messageLabel.setForeground(Color.RED);
                messageLabel.setText(name + ": ödenecek satış yok, bu satış zaten ödenmiş olabilir.");
            }
        } catch (SQLException e) {
            messageLabel.setForeground(Color.RED);
            messageLabel.setText(name + ": ödeme kaydedilemedi, tekrar deneyin. (" + e.getMessage() + ")");
        }
        refresh();
    }

    /** Hedefli dolumda yüzde (0-100). Full modda veya hedef yoksa -1. */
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
                return "Boşta";
            case FILLING:
                return "Dolum yapıyor";
            case WAITING_PAYMENT:
                return "Ödeme bekliyor";
            case FAULT:
                return "Arızalı";
            default:
                return "Çevrimdışı";
        }
    }

    private static Color statusColor(PumpStatus status) {
        switch (status) {
            case IDLE:
                return new Color(200, 230, 200);  // açık yeşil
            case FILLING:
                return new Color(190, 215, 245);  // açık mavi
            case WAITING_PAYMENT:
                return new Color(255, 225, 150);  // sarı
            case FAULT:
                return new Color(200, 40, 40);    // kırmızı
            default:
                return new Color(220, 220, 220);  // gri
        }
    }

    private static String fuelName(String fuel) {
        switch (fuel) {
            case "GASOLINE95":
                return "Benzin 95";
            case "DIESEL":
                return "Motorin";
            case "LPG":
                return "LPG";
            default:
                return fuel;
        }
    }
}
